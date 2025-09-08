package com.pureprotection;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.config.PresetManager;
import com.pureprotection.protection.LevelMonitor;
import com.pureprotection.protection.ActionBlocker;
import com.pureprotection.protection.CombatProtection;
import com.pureprotection.protection.EquipmentProtection;
import com.pureprotection.protection.PrayerProtection;
import com.pureprotection.protection.QuestProtection;
import com.pureprotection.ui.PureProtectionOverlay;
import com.pureprotection.ui.QuestBlockOverlay;

@Slf4j
@PluginDescriptor(
	name = "Pure Protection",
	description = "Comprehensive protection system for OSRS pure accounts",
	tags = {"pure", "protection", "combat", "levels", "quests"}
)
public class PureProtectionPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private PureProtectionConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private PureProtectionOverlay overlay;

	@Inject
	private LevelMonitor levelMonitor;

	@Inject
	private ActionBlocker actionBlocker;

	@Inject
	private CombatProtection combatProtection;

	@Inject
	private EquipmentProtection equipmentProtection;

	@Inject
	private PrayerProtection prayerProtection;

	@Inject
	private QuestProtection questProtection;

	@Inject
	private PresetManager presetManager;

	@Inject
	private EventBus eventBus;

	@Inject
	private QuestBlockOverlay questBlockOverlay;

	@Override
	protected void startUp() throws Exception
	{
		log.info("Pure Protection started!");
		
		// Initialize configuration if needed
		presetManager.initializeIfNeeded();
		
		// Initialize protection systems
		levelMonitor.initialize();
		actionBlocker.initialize();
		combatProtection.initialize();
		equipmentProtection.initialize();
		prayerProtection.initialize();
		questProtection.initialize();

		// Register components that listen to events
		eventBus.register(combatProtection);
		eventBus.register(questProtection);
		
		// Set cross-references between modules
		levelMonitor.setCombatProtection(combatProtection);
		
		// Initialize level monitoring if player is already logged in
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			levelMonitor.onPlayerLogin();
		}
		
		// Add overlay if enabled
		if (config.showOverlay())
		{
			overlayManager.add(overlay);
			overlayManager.add(questBlockOverlay);
		}
	}

	@Override
	protected void shutDown() throws Exception
	{
		log.info("Pure Protection stopped!");
		
		// Cleanup
		levelMonitor.shutdown();
		actionBlocker.shutdown();
		combatProtection.shutdown();
		equipmentProtection.shutdown();
		prayerProtection.shutdown();
		questProtection.shutdown();

		// Unregister event listeners
		eventBus.unregister(combatProtection);
		eventBus.unregister(questProtection);
		
		// Remove overlay
		overlayManager.remove(overlay);
		overlayManager.remove(questBlockOverlay);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged gameStateChanged)
	{
		if (gameStateChanged.getGameState() == GameState.LOGGED_IN)
		{
			// Initialize level monitoring when player logs in
			levelMonitor.onPlayerLogin();
			
			// Show startup message when player logs in (safe to call here)
			if (config.showWarnings())
			{
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", 
					"Pure Protection: Protection system activated", null);
			}
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged statChanged)
	{
		// Monitor skill level changes
		levelMonitor.onStatChanged(statChanged);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged configChanged)
	{
		log.debug("Config changed: group={}, key={}, oldValue={}, newValue={}", 
			configChanged.getGroup(), configChanged.getKey(), 
			configChanged.getOldValue(), configChanged.getNewValue());
		
		if ("pureprotection".equals(configChanged.getGroup()))
		{
			// Keep target model in sync
			levelMonitor.refreshTargetsFromConfig();
			
			// Apply preset changes immediately
			if ("pureBuildPreset".equals(configChanged.getKey()))
			{
				PureProtectionConfig.PureBuildPreset newPreset = config.pureBuildPreset();
				log.info("Pure build preset changed to: {}", newPreset);
				presetManager.applyPreset(newPreset);
			}
		}
	}

	@Provides
	PureProtectionConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(PureProtectionConfig.class);
	}
}
