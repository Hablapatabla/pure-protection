package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.GameTick;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetInfo;
import net.runelite.api.ScriptID;
import net.runelite.api.gameval.DBTableID;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.input.KeyManager;
import net.runelite.client.input.KeyListener;
import java.awt.event.KeyEvent;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.ui.QuestBlockOverlay;
import com.pureprotection.data.QuestDatabase;

@Slf4j
@Singleton
public class QuestProtection
{
	@Inject private Client client;
	@Inject private ClientThread clientThread;
	@Inject private PureProtectionConfig config;
	@Inject private LevelMonitor levelMonitor;
	@Inject private QuestBlockOverlay blockOverlay;
    @Inject private KeyManager keyManager;
    @Inject private QuestDatabase questDb;

	private boolean initialized = false;
	private String lastDialogueText = null;
	private volatile boolean lastDialogueActive = false;
	private volatile long lastDialogueUpdateMs = 0L;
	private String lastMenuOption = "";
	private String lastMenuTarget = "";
	private String lastDialogueNpcName = "";
	private boolean hidingQuestList = false;
    
	public void initialize()
	{
		initialized = true;
		log.info("QuestProtection initialized");

		// Register key listener to block dialogue progression via space/number keys
		keyManager.registerKeyListener(dialogueKeyListener);
	}

	public void shutdown()
	{
		initialized = false;
		log.info("QuestProtection shutdown");
		keyManager.unregisterKeyListener(dialogueKeyListener);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!initialized || !"pureprotection".equals(event.getGroup()))
		{
			return;
		}
		// Future: react to per-quest overrides, block toggles
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!initialized || !config.enableQuestProtection())
		{
			return;
		}
		final String option = event.getMenuOption() == null ? "" : event.getMenuOption();
		final String target = event.getMenuTarget() == null ? "" : event.getMenuTarget();
		lastMenuOption = option;
		lastMenuTarget = target;
		log.debug("QuestProtection click: option='{}' target='{}' dlg='{}'", option, target, lastDialogueText);

		// Use immediate gating/risk check using dialogue NPC name and last click target
		boolean risky = isQuestContextRisky(option, target) || isRiskyQuestInteraction();
		log.debug("QuestProtection risky(dlg|click)={}", risky);
		if (risky)
		{
			if (isDialogueAdvance(option, target) || isExplicitQuestAcceptOrComplete(option))
			{
				activateOverlay("Blocked: risky quest would award XP over targets");
				showWarning("Blocked risky quest interaction: would award XP over targets");
				log.debug("QuestProtection: consumed click");
				event.consume();
			}
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (!initialized || !config.enableQuestProtection())
		{
			return;
		}
		// Update last dialogue text from common dialogue widgets
		clientThread.invoke(() -> updateDialogueSnapshot());

		// When quest list initializes, apply hiding if enabled
		if (event.getScriptId() == ScriptID.QUESTLIST_INIT && config.hideRiskyQuestsInJournal())
		{
			clientThread.invoke(this::hideRiskyQuestsInQuestList);
		}
	}

	@Subscribe
	public void onScriptCallbackEvent(ScriptCallbackEvent scriptCallbackEvent)
	{
		if (!initialized)
		{
			return;
		}
		if (!"questFilter".equals(scriptCallbackEvent.getEventName()))
		{
			return;
		}
		if (!config.hideRiskyQuestsInJournal())
		{
			return;
		}
		// Mirror QuestListPlugin: row index on stack top, hide flag is intStack[intStackSize-2]
		final int[] intStack = client.getIntStack();
		final int intStackSize = client.getIntStackSize();
		if (intStack == null || intStackSize < 2)
		{
			return;
		}
		final int row = intStack[intStackSize - 1];
		Object[] nameVals = client.getDBTableField(row, DBTableID.Quest.COL_DISPLAYNAME, 0);
		if (nameVals == null || nameVals.length == 0 || !(nameVals[0] instanceof String))
		{
			return;
		}
		final String questName = ((String) nameVals[0]);
		boolean risky = questDb.matchByText(questName).map(this::isQuestRisky).orElse(false);
		if (risky)
		{
			intStack[intStackSize - 2] = 1; // hide row
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (!initialized || !config.enableQuestProtection())
		{
			return;
		}
		// Safe to call directly on client thread
		updateDialogueSnapshot();
	}

	// Helpers
	private boolean isRiskyQuestInteraction()
	{
		// Check using dialogue only if DB path didn't catch it
		return isQuestContextRisky("", "");
	}

	private boolean isDialogueAdvance(String option, String target)
	{
		final String o = stripTags(option).toLowerCase();
		return o.contains("continue") || o.equals("continue") || o.contains("click here to continue")
			|| o.contains("ok") || o.contains("proceed");
	}

	private boolean isExplicitQuestAcceptOrComplete(String option)
	{
		final String o = option.toLowerCase();
		return o.contains("accept") || o.contains("start") || o.contains("complete") || o.contains("claim reward");
	}

	private boolean skillIsRisky(net.runelite.api.Skill skill)
	{
		int cur = levelMonitor.getCurrentLevel(skill);
		int tgt = levelMonitor.getTargetLevel(skill);
		return tgt > 0 && cur >= tgt;
	}

	private boolean isQuestContextRisky(String option, String target)
	{
		boolean viaDb = findQuestInContext(option, target).map(rec ->
		{
			if (rec.getGatingNpcs() != null && !rec.getGatingNpcs().isEmpty())
			{
				String tgt = (target == null ? lastMenuTarget : target);
				String tgtClean = stripTags(tgt == null ? "" : tgt).toLowerCase();
				boolean npcMatch = rec.getGatingNpcs().stream().anyMatch(n -> tgtClean.contains(n.toLowerCase()))
					|| (lastDialogueNpcName != null && rec.getGatingNpcs().stream().anyMatch(n -> lastDialogueNpcName.contains(n.toLowerCase())));
				if (!npcMatch)
				{
					return false; // Not talking to a gating NPC for this quest
				}
			}
			return isQuestRisky(rec);
		}).orElse(false);
		if (viaDb)
		{
			return true;
		}
		return false;
	}

	private java.util.Optional<com.pureprotection.data.QuestDatabase.Record> findQuestInContext(String option, String target)
	{
		String opt = stripTags(option);
		String tgt = stripTags(target);
		if (opt != null && !opt.isEmpty())
		{
			var m = questDb.matchByText(opt);
			if (m.isPresent()) return m;
		}
		if (tgt != null && !tgt.isEmpty())
		{
			var m = questDb.matchByText(tgt);
			if (m.isPresent()) return m;
		}
		if (lastDialogueText != null && !lastDialogueText.isEmpty())
		{
			return questDb.matchByText(stripTags(lastDialogueText));
		}
		return java.util.Optional.empty();
	}

	private boolean isQuestRisky(com.pureprotection.data.QuestDatabase.Record rec)
	{
		return rec.getRiskSkills() != null && rec.getRiskSkills().stream().anyMatch(this::skillIsRisky);
	}

	private void updateDialogueSnapshot()
	{
		Widget w = client.getWidget(WidgetInfo.DIALOG_NPC_TEXT);
		boolean any = false;
		StringBuilder sb = new StringBuilder();
		if (w != null)
		{
			String t = extractTextDeep(w);
			if (t != null && !t.isEmpty())
			{
				sb.append(t).append(' ');
				any = true;
			}
		}
		// NPC name header widget
		Widget nameW = client.getWidget(WidgetInfo.DIALOG_NPC_NAME);
		if (nameW != null && nameW.getText() != null)
		{
			lastDialogueNpcName = stripTags(nameW.getText()).toLowerCase();
		}
		w = client.getWidget(WidgetInfo.DIALOG_PLAYER_TEXT);
		if (w != null)
		{
			String t = extractTextDeep(w);
			if (t != null && !t.isEmpty())
			{
				sb.append(t).append(' ');
				any = true;
			}
		}
		w = client.getWidget(WidgetInfo.DIALOG_OPTION_OPTIONS);
		if (w != null)
		{
			String t = extractTextDeep(w);
			if (t != null && !t.isEmpty())
			{
				sb.append(t).append(' ');
				any = true;
			}
		}
		String combined = sb.toString().trim();
		if (!combined.isEmpty())
		{
			lastDialogueText = combined;
		}
		lastDialogueActive = any;
		lastDialogueUpdateMs = System.currentTimeMillis();
	}

	private void hideRiskyQuestsInQuestList()
	{
		if (hidingQuestList)
		{
			return;
		}
		hidingQuestList = true;
		try
		{
			// Quest list uses a DB table; iterate rows and hide risky quests without triggering another script
			Widget container = client.getWidget(net.runelite.api.gameval.InterfaceID.Questlist.CONTAINER);
			if (container == null)
			{
				return;
			}
			Widget parent = container.getParent();
			if (parent == null)
			{
				parent = container;
			}
			Widget[] children = parent.getDynamicChildren();
			if (children == null)
			{
				children = parent.getStaticChildren();
			}
			if (children == null)
			{
				return;
			}
			for (Widget row : children)
			{
				String text = extractTextDeep(row);
				if (text == null || text.isEmpty())
				{
					continue;
				}
				var match = questDb.matchByText(stripTags(text));
				if (match.isPresent() && isQuestRisky(match.get()))
				{
					row.setHidden(true);
				}
			}
		}
		finally
		{
			hidingQuestList = false;
		}
	}

	private static String extractTextDeep(Widget w)
	{
		StringBuilder sb = new StringBuilder();
		if (w.getText() != null && !w.getText().isEmpty())
		{
			sb.append(w.getText()).append(' ');
		}
		Widget[] stat = w.getStaticChildren();
		if (stat != null)
		{
			for (Widget c : stat)
			{
				String ct = extractTextDeep(c);
				if (ct != null && !ct.isEmpty()) sb.append(ct).append(' ');
			}
		}
		Widget[] dyn = w.getDynamicChildren();
		if (dyn != null)
		{
			for (Widget c : dyn)
			{
				String ct = extractTextDeep(c);
				if (ct != null && !ct.isEmpty()) sb.append(ct).append(' ');
			}
		}
		String out = sb.toString().trim();
		return out.isEmpty() ? null : out;
	}

	private void activateOverlay(String msg)
	{
		// Show centered overlay for ~2.0s
		blockOverlay.activate(msg, 2000);
	}



	private final KeyListener dialogueKeyListener = new KeyListener()
	{
		@Override public void keyTyped(KeyEvent e) {}

		@Override
		public void keyPressed(KeyEvent e)
		{
			if (!initialized || !config.enableQuestProtection())
			{
				return;
			}
			// Only act when a dialogue snapshot was recently captured
			long now = System.currentTimeMillis();
			if (!lastDialogueActive || (now - lastDialogueUpdateMs) > 10000)
			{
				return;
			}
			// If risky quest context, block space/enter/number keys
			boolean risky = isRiskyQuestInteraction();
			log.debug("QuestProtection key: code={} risky={} dlg='{}'", e.getKeyCode(), risky, lastDialogueText);
			if (risky)
			{
				int code = e.getKeyCode();
				boolean isNumber = code >= KeyEvent.VK_1 && code <= KeyEvent.VK_5;
				if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER || isNumber)
				{
					activateOverlay("Blocked: risky quest would award XP over targets");
					showWarning("Blocked risky quest interaction: would award XP over targets");
					log.debug("QuestProtection: consumed key {}", code);
					e.consume();
				}
			}
		}

		@Override public void keyReleased(KeyEvent e) {}
	};

	private void showWarning(String reason)
	{
		if (!config.showWarnings())
		{
			return;
		}
		clientThread.invoke(() -> client.addChatMessage(net.runelite.api.ChatMessageType.GAMEMESSAGE, "", reason, null));
	}

	private static String stripTags(String s)
	{
		if (s == null) return "";
		return s.replaceAll("<[^>]*>", "");
	}
}
