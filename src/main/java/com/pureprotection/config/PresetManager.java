package com.pureprotection.config;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.callback.ClientThread;
import com.pureprotection.data.PureBuildPresets;
import com.pureprotection.data.PureBuildPresets.PureBuildLevels;
import com.pureprotection.config.PureProtectionConfig.PureBuildPreset;
import com.pureprotection.config.PureProtectionConfig;

/**
 * Manages pure build preset configuration
 * Handles applying preset levels to the configuration
 */
@Slf4j
@Singleton
public class PresetManager
{
	@Inject
	private Client client;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ClientThread clientThread;

	@Inject
	private PureProtectionConfig config;

	/**
	 * Apply a pure build preset to the configuration
	 */
	public void applyPreset(PureBuildPreset preset)
	{
		log.info("Applying pure build preset: {}", preset);
		
		PureBuildLevels levels = PureBuildPresets.getPresetLevels(preset, client);
		
		// Apply the preset levels to the configuration
		// Use client thread to ensure proper execution context
		clientThread.invoke(() -> {
			configManager.setConfiguration("pureprotection", "targetCombatLevel", levels.getCombatLevel());
			configManager.setConfiguration("pureprotection", "targetAttack", levels.getAttack());
			configManager.setConfiguration("pureprotection", "targetStrength", levels.getStrength());
			configManager.setConfiguration("pureprotection", "targetDefence", levels.getDefence());
			configManager.setConfiguration("pureprotection", "targetRanged", levels.getRanged());
			configManager.setConfiguration("pureprotection", "targetPrayer", levels.getPrayer());
			configManager.setConfiguration("pureprotection", "targetMagic", levels.getMagic());
			
			log.info("Applied preset levels - Combat: {}, Attack: {}, Strength: {}, Defence: {}, Ranged: {}, Prayer: {}, Magic: {}",
				levels.getCombatLevel(), levels.getAttack(), levels.getStrength(), levels.getDefence(),
				levels.getRanged(), levels.getPrayer(), levels.getMagic());
		});
	}

	/**
	 * Check if the current configuration matches a preset
	 */
	public PureBuildPreset detectCurrentPreset()
	{
		PureProtectionConfig config = configManager.getConfig(PureProtectionConfig.class);
		
		// Check each preset to see if current config matches
		for (PureBuildPreset preset : PureBuildPreset.values())
		{
			if (preset == PureBuildPreset.CUSTOM)
			{
				continue; // Skip custom preset
			}
			
			PureBuildLevels presetLevels = PureBuildPresets.getPresetLevels(preset, client);
			
			if (matchesPreset(config, presetLevels))
			{
				return preset;
			}
		}
		
		return PureBuildPreset.CUSTOM;
	}

	/**
	 * Check if current configuration matches a preset
	 */
	private boolean matchesPreset(PureProtectionConfig config, PureBuildLevels presetLevels)
	{
		return config.targetCombatLevel() == presetLevels.getCombatLevel() &&
			   config.targetAttack() == presetLevels.getAttack() &&
			   config.targetStrength() == presetLevels.getStrength() &&
			   config.targetDefence() == presetLevels.getDefence() &&
			   config.targetRanged() == presetLevels.getRanged() &&
			   config.targetPrayer() == presetLevels.getPrayer() &&
			   config.targetMagic() == presetLevels.getMagic();
	}

	/**
	 * Initialize configuration with current levels if all targets are 0
	 */
	public void initializeIfNeeded()
	{
		PureProtectionConfig config = configManager.getConfig(PureProtectionConfig.class);
		
		// Check if all target levels are 0 (uninitialized)
		if (config.targetCombatLevel() == 0 && config.targetAttack() == 0 && 
			config.targetStrength() == 0 && config.targetDefence() == 0 &&
			config.targetRanged() == 0 && config.targetPrayer() == 0 && 
			config.targetMagic() == 0)
		{
			log.info("Configuration uninitialized, applying custom preset with current levels");
			// Set the preset to CUSTOM in the config
			configManager.setConfiguration("pureprotection", "pureBuildPreset", PureBuildPreset.CUSTOM.name());
			// Apply the custom preset
			applyPreset(PureBuildPreset.CUSTOM);
		}
	}
}
