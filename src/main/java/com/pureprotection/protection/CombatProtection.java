package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.StatChanged;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.EnumID;
import net.runelite.api.ParamID;
import net.runelite.api.StructComposition;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.callback.ClientThread;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.protection.ActionBlocker.ActionType;
import com.pureprotection.protection.ActionBlocker.RiskLevel;
import java.util.EnumSet;
import java.util.Set;

/**
 * Combat-specific protection system
 * Handles attack style changes, equipment restrictions, and prayer protection
 * Based on Attack Styles plugin behavior
 */
@Slf4j
@Singleton
public class CombatProtection
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private PureProtectionConfig config;

	@Inject
	private LevelMonitor levelMonitor;

	@Inject
	private ActionBlocker actionBlocker;

	private int lastAttackStyle = -1;
	private boolean initialized = false;
	private int equippedWeaponTypeVarbit = -1;
	private final Set<Skill> warnedSkills = EnumSet.noneOf(Skill.class);
	// Weapon type, component, hidden
	private final Table<Integer, Integer, Boolean> widgetsToHide = HashBasedTable.create();
	private int widgetCheckTicks = 0;

	public void initialize()
	{
		log.info("CombatProtection initialized");
		initialized = true;
		updateWarnedSkills();
		log.info("Warned skills after initialization: {}", warnedSkills);
		
		// Manually trigger widget processing on initialization - must be on client thread
		if (config.enableAttackStyleProtection())
		{
			log.info("Manually triggering widget processing on initialization");
			clientThread.invoke(() -> {
				// Check if combat interface is loaded before processing widgets
				if (isCombatInterfaceLoaded())
				{
					log.info("Combat interface is loaded, processing widgets");
					updateWidgetsToHide(true);
					processWidgets();
				}
				else
				{
					log.info("Combat interface not loaded yet, will process when it loads");
				}
			});
		}
	}

	public void shutdown()
	{
		log.info("CombatProtection shutdown");
		initialized = false;
		// Clear all hidden widgets - must be on client thread
		clientThread.invoke(() -> {
			updateWidgetsToHide(false);
			processWidgets();
		});
		warnedSkills.clear();
	}

	@Subscribe
	public void onGameTick(GameTick gameTick)
	{
		if (!initialized || !config.enableCombatProtection() || !config.enableAttackStyleProtection())
		{
			return;
		}

		// Monitor attack style changes
		monitorAttackStyle();
		
		// Periodically check if combat interface is loaded and process widgets if needed
		widgetCheckTicks++;
		if (widgetCheckTicks >= 10) // Check every 10 ticks (6 seconds)
		{
			widgetCheckTicks = 0;
			if (isCombatInterfaceLoaded() && widgetsToHide.isEmpty())
			{
				log.info("Combat interface detected on periodic check, processing widgets");
				updateWarnedSkills();
				updateWidgetsToHide(true);
				processWidgets();
			}
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		String option = event.getMenuOption();
		String target = event.getMenuTarget();

		// Check for attack style changes
		if (config.enableAttackStyleProtection() && 
			(option.contains("Attack style") || option.contains("Combat style")))
		{
			handleAttackStyleChange(event, option, target);
		}

		// Check for equipment changes
		if (config.enableEquipmentProtection() && 
			(option.contains("Wear") || option.contains("Equip") || option.contains("Wield")))
		{
			handleEquipmentChange(event, option, target);
		}

		// Check for prayer activation
		if (config.enablePrayerProtection() && 
			option.contains("Activate") && target.contains("prayer"))
		{
			handlePrayerActivation(event, option, target);
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		// Debug: log all widget load events to see what's happening
		log.info("Widget loaded: groupId={} (0x{})", event.getGroupId(), Integer.toHexString(event.getGroupId()));

		// Monitor combat interface changes
		// Check for combat interface group ID (0x0251_0000 = 38862848)
		if (event.getGroupId() == 0x0251_0000)
		{
			log.info("Combat interface widget loaded, processing widgets");
			monitorAttackStyle();
			
			// Process widgets when combat interface loads
			if (config.enableAttackStyleProtection())
			{
				updateWarnedSkills();
				updateWidgetsToHide(true);
				processWidgets();
			}
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired scriptPostFired)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		if (scriptPostFired.getScriptId() == ScriptID.COMBAT_INTERFACE_SETUP)
		{
			log.info("Combat interface setup script fired, processing widgets");
			processWidgets();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged statChanged)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		// Update combat widgets when skill levels change
		if (isCombatSkill(statChanged.getSkill()))
		{
			log.info("Stat changed for {}, updating widgets", statChanged.getSkill());
			updateWarnedSkills();
			updateWidgetsToHide(true);
			processWidgets();
		}
	}
	
	/**
	 * Manually trigger widget processing - call this when config changes
	 */
	public void triggerWidgetUpdate()
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}
		
		log.info("Manually triggering widget update");
		updateWarnedSkills();
		clientThread.invoke(() -> {
			updateWidgetsToHide(true);
			processWidgets();
		});
	}

	/**
	 * Update which skills should be warned for based on current vs target levels
	 */
	private void updateWarnedSkills()
	{
		warnedSkills.clear();
		
		// Check each combat skill
		Skill[] combatSkills = {Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.PRAYER, Skill.MAGIC};
		
		for (Skill skill : combatSkills)
		{
			int current = client.getRealSkillLevel(skill);
			int target = getTargetLevel(skill);
			
			log.info("Skill {}: current={}, target={}", skill, current, target);
			
			// If current level is at or above target, warn for this skill
			if (target > 0 && current >= target)
			{
				warnedSkills.add(skill);
				log.info("Added {} to warned skills (current: {}, target: {})", skill, current, target);
			}
		}
		
		log.info("Final warned skills: {}", warnedSkills);
	}

	/**
	 * Get target level for a skill from config
	 */
	private int getTargetLevel(Skill skill)
	{
		switch (skill)
		{
			case ATTACK: return config.targetAttack();
			case STRENGTH: return config.targetStrength();
			case DEFENCE: return config.targetDefence();
			case RANGED: return config.targetRanged();
			case PRAYER: return config.targetPrayer();
			case MAGIC: return config.targetMagic();
			default: return 0;
		}
	}

	/**
	 * Update widgets to hide based on warned skills - copied from Attack Styles plugin
	 */
	private void updateWidgetsToHide(boolean enabled)
	{
		AttackStyle[] attackStyles = getWeaponTypeStyles(equippedWeaponTypeVarbit);
		log.info("Updating widgets to hide for weapon type: {}, enabled: {}, attack styles: {}", equippedWeaponTypeVarbit, enabled, attackStyles.length);

		// Iterate over attack styles
		for (int i = 0; i < attackStyles.length; i++)
		{
			AttackStyle attackStyle = attackStyles[i];
			if (attackStyle == null)
			{
				log.info("Attack style {} is null, skipping", i);
				continue;
			}

			boolean warnedSkill = false;
			for (Skill skill : attackStyle.getSkills())
			{
				if (warnedSkills.contains(skill))
				{
					warnedSkill = true;
					break;
				}
			}

			log.info("Attack style {} ({}) warned: {}", i, attackStyle, warnedSkill);

			// Remove appropriate combat option - copied from Attack Styles plugin
			switch (i)
			{
				case 0:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._0, enabled && warnedSkill);
					break;
				case 1:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._1, enabled && warnedSkill);
					break;
				case 2:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._2, enabled && warnedSkill);
					break;
				case 3:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._3, enabled && warnedSkill);
					break;
				case 4:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.AUTOCAST_BUTTONS, enabled && warnedSkill);
					break;
				case 5:
					// Magic staves defensive casting mode
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.AUTOCAST_DEFENSIVE, enabled && warnedSkill);
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.DEFENSIVE_CONTAINER_GRAPHIC0, enabled && warnedSkill);
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.DEFENSIVE_CONTAINER_GRAPHIC1, enabled && warnedSkill);
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.DEFENSIVE_CONTAINER_TEXT2, enabled && warnedSkill);
					break;
			}
		}
	}

	/**
	 * Process combat widgets to hide/show based on widgetsToHide table - copied from Attack Styles plugin
	 */
	private void processWidgets()
	{
		if (!config.enableAttackStyleProtection())
		{
			log.info("Attack style protection disabled, skipping widget processing");
			return;
		}

		// Get current weapon type
		equippedWeaponTypeVarbit = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
		log.info("Processing widgets for weapon type: {}, widgets to hide: {}", equippedWeaponTypeVarbit, widgetsToHide.row(equippedWeaponTypeVarbit));

		// Hide/show widgets based on table
		for (int componentId : widgetsToHide.row(equippedWeaponTypeVarbit).keySet())
		{
			boolean shouldHide = widgetsToHide.get(equippedWeaponTypeVarbit, componentId);
			log.info("Hiding widget {}: {}", componentId, shouldHide);
			hideWidget(client.getWidget(componentId), shouldHide);
		}
	}

	/**
	 * Hide or show a widget - copied from Attack Styles plugin
	 */
	private static void hideWidget(Widget widget, boolean hidden)
	{
		if (widget != null)
		{
			widget.setHidden(hidden);
		}
	}

	/**
	 * Get weapon type styles - copied from Attack Styles plugin
	 */
	private AttackStyle[] getWeaponTypeStyles(int weaponType)
	{
		// from script4525
		int weaponStyleEnum = client.getEnum(EnumID.WEAPON_STYLES).getIntValue(weaponType);
		if (weaponStyleEnum == -1)
		{
			// Blue moon spear
			if (weaponType == 22)
			{
				return new AttackStyle[]{
					AttackStyle.ACCURATE, AttackStyle.AGGRESSIVE, null, AttackStyle.DEFENSIVE, AttackStyle.CASTING, AttackStyle.DEFENSIVE_CASTING
				};
			}

			if (weaponType == 30)
			{
				// Partisan
				return new AttackStyle[]{
					AttackStyle.ACCURATE, AttackStyle.AGGRESSIVE, AttackStyle.AGGRESSIVE, AttackStyle.DEFENSIVE
				};
			}
			return new AttackStyle[0];
		}
		int[] weaponStyleStructs = client.getEnum(weaponStyleEnum).getIntVals();

		AttackStyle[] styles = new AttackStyle[weaponStyleStructs.length];
		int i = 0;
		for (int style : weaponStyleStructs)
		{
			StructComposition attackStyleStruct = client.getStructComposition(style);
			String attackStyleName = attackStyleStruct.getStringValue(ParamID.ATTACK_STYLE_NAME);

			AttackStyle attackStyle = AttackStyle.valueOf(attackStyleName.toUpperCase());
			if (attackStyle == AttackStyle.OTHER)
			{
				// "Other" is used for no style
				++i;
				continue;
			}

			// "Defensive" is used for Defensive and also Defensive casting
			if (i == 5 && attackStyle == AttackStyle.DEFENSIVE)
			{
				attackStyle = AttackStyle.DEFENSIVE_CASTING;
			}

			styles[i++] = attackStyle;
		}
		return styles;
	}

	private void monitorAttackStyle()
	{
		// Get current attack style from combat options
		int currentStyle = getCurrentAttackStyle();
		if (currentStyle != -1 && currentStyle != lastAttackStyle)
		{
			lastAttackStyle = currentStyle;
			log.debug("Attack style changed to: {}", currentStyle);
		}
	}

	private int getCurrentAttackStyle()
	{
		// Check each combat style widget to see which one is selected
		// Using InterfaceID constants instead of deprecated WidgetInfo
		int[] styleComponentIds = {
			InterfaceID.CombatInterface._0,
			InterfaceID.CombatInterface._1,
			InterfaceID.CombatInterface._2,
			InterfaceID.CombatInterface._3
		};

		for (int i = 0; i < styleComponentIds.length; i++)
		{
			Widget styleWidget = client.getWidget(styleComponentIds[i]);
			if (styleWidget != null && styleWidget.getSpriteId() != -1)
			{
				// Check if this style is selected by looking at the background or icon
				// The selected style typically has a different sprite ID
				if (isStyleSelected(styleWidget))
				{
					return i;
				}
			}
		}

		return -1;
	}

	private boolean isStyleSelected(Widget styleWidget)
	{
		// Check if the style widget indicates it's selected
		// This is a simplified check - in reality, you'd need to examine
		// the widget's state more carefully
		return styleWidget.getSpriteId() != -1 && styleWidget.getSpriteId() != 0;
	}

	private void handleAttackStyleChange(MenuOptionClicked event, String option, String target)
	{
		// Determine which attack style is being selected
		AttackStyle newStyle = getAttackStyleFromOption(option, target);
		if (newStyle == null)
		{
			return;
		}

		// Check if this style change would violate targets
		if (wouldViolateAttackStyleTarget(newStyle))
		{
			String message = String.format("Changing to %s attack style may affect your pure build", 
				newStyle.getDisplayName());

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.ATTACK_STYLE_CHANGE, 
				message, 
				RiskLevel.MEDIUM
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked attack style change to: {}", newStyle);
			}
		}
	}

	private void handleEquipmentChange(MenuOptionClicked event, String option, String target)
	{
		// Check if equipping this item would affect combat level
		if (wouldAffectCombatLevel(target))
		{
			String message = String.format("Equipping %s may affect your combat level", target);

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.EQUIPMENT_EQUIP, 
				message, 
				RiskLevel.HIGH
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked equipment change: {}", target);
			}
		}
	}

	private void handlePrayerActivation(MenuOptionClicked event, String option, String target)
	{
		// Check if activating this prayer would gain unwanted XP
		if (wouldGainUnwantedPrayerXP(target))
		{
			String message = String.format("Activating %s may gain unwanted prayer XP", target);

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.SKILL_TRAINING, 
				message, 
				RiskLevel.MEDIUM
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked prayer activation: {}", target);
			}
		}
	}

	private AttackStyle getAttackStyleFromOption(String option, String target)
	{
		// Parse attack style from menu option
		if (target.contains("Accurate"))
		{
			return AttackStyle.ACCURATE;
		}
		else if (target.contains("Aggressive"))
		{
			return AttackStyle.AGGRESSIVE;
		}
		else if (target.contains("Defensive"))
		{
			return AttackStyle.DEFENSIVE;
		}
		else if (target.contains("Controlled"))
		{
			return AttackStyle.CONTROLLED;
		}
		else if (target.contains("Rapid"))
		{
			return AttackStyle.RAPID;
		}
		else if (target.contains("Longrange"))
		{
			return AttackStyle.LONGRANGE;
		}

		return null;
	}

	private boolean wouldViolateAttackStyleTarget(AttackStyle style)
	{
		// Check if this attack style would gain XP in unwanted skills
		switch (style)
		{
			case ACCURATE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.ATTACK);
			case AGGRESSIVE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.STRENGTH);
			case DEFENSIVE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.DEFENCE);
			case CONTROLLED:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.ATTACK) ||
					   levelMonitor.isLevelExceeded(net.runelite.api.Skill.STRENGTH) ||
					   levelMonitor.isLevelExceeded(net.runelite.api.Skill.DEFENCE);
			case RAPID:
			case LONGRANGE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.RANGED);
			default:
				return false;
		}
	}

	private boolean wouldAffectCombatLevel(String itemName)
	{
		// Check if equipping this item would change combat level
		// This is a simplified check - in a real implementation, you'd need
		// to check the item's stats and calculate the combat level impact
		
		// For now, we'll check for obvious combat-affecting items
		String lowerName = itemName.toLowerCase();
		
		// Check for weapons that might affect combat level
		if (lowerName.contains("sword") || lowerName.contains("scimitar") || 
			lowerName.contains("whip") || lowerName.contains("dagger") ||
			lowerName.contains("bow") || lowerName.contains("crossbow") ||
			lowerName.contains("staff") || lowerName.contains("wand"))
		{
			return true;
		}

		// Check for armor that might affect combat level
		if (lowerName.contains("armor") || lowerName.contains("armour") ||
			lowerName.contains("platebody") || lowerName.contains("chainbody") ||
			lowerName.contains("leather") || lowerName.contains("hide"))
		{
			return true;
		}

		return false;
	}

	private boolean wouldGainUnwantedPrayerXP(String prayerName)
	{
		// Check if this prayer would gain XP when the target prayer level is reached
		int currentPrayer = levelMonitor.getCurrentLevel(net.runelite.api.Skill.PRAYER);
		int targetPrayer = levelMonitor.getTargetLevel(net.runelite.api.Skill.PRAYER);
		
		// If target prayer level is reached, block prayer activation
		return targetPrayer > 0 && currentPrayer >= targetPrayer;
	}

	/**
	 * Check if a skill is a combat skill
	 */
	private boolean isCombatSkill(Skill skill)
	{
		return skill == Skill.ATTACK || skill == Skill.STRENGTH || skill == Skill.DEFENCE ||
			   skill == Skill.RANGED || skill == Skill.PRAYER || skill == Skill.MAGIC ||
			   skill == Skill.HITPOINTS;
	}

	/**
	 * Check if the combat interface is currently loaded
	 */
	private boolean isCombatInterfaceLoaded()
	{
		// Check if any of the combat interface widgets exist
		Widget combatWidget = client.getWidget(InterfaceID.CombatInterface._0);
		return combatWidget != null;
	}

	/**
	 * Attack style enumeration - copied from Attack Styles plugin
	 */
	public enum AttackStyle
	{
		ACCURATE("Accurate", Skill.ATTACK),
		AGGRESSIVE("Aggressive", Skill.STRENGTH),
		DEFENSIVE("Defensive", Skill.DEFENCE),
		CONTROLLED("Controlled", Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE),
		RANGING("Ranging", Skill.RANGED),
		LONGRANGE("Longrange", Skill.RANGED, Skill.DEFENCE),
		CASTING("Casting", Skill.MAGIC),
		DEFENSIVE_CASTING("Defensive Casting", Skill.MAGIC, Skill.DEFENCE),
		RAPID("Rapid", Skill.RANGED),
		OTHER("Other");

		private final String name;
		private final Skill[] skills;

		AttackStyle(String name, Skill... skills)
		{
			this.name = name;
			this.skills = skills;
		}

		public String getDisplayName()
		{
			return name;
		}

		public Skill[] getSkills()
		{
			return skills;
		}
	}
}