package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.protection.LevelMonitor;
import com.pureprotection.protection.ActionBlocker;
import com.pureprotection.protection.ActionBlocker.ActionType;
import com.pureprotection.protection.ActionBlocker.RiskLevel;

/**
 * Prayer-specific protection system
 * Monitors prayer activation and prevents unwanted prayer XP gains
 */
@Slf4j
@Singleton
public class PrayerProtection
{
	@Inject
	private Client client;

	@Inject
	private PureProtectionConfig config;

	@Inject
	private LevelMonitor levelMonitor;

	@Inject
	private ActionBlocker actionBlocker;

	private boolean initialized = false;

	public void initialize()
	{
		log.info("PrayerProtection initialized");
		initialized = true;
	}

	public void shutdown()
	{
		log.info("PrayerProtection shutdown");
		initialized = false;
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

		// Check for prayer activation
		if (option.contains("Activate") && target.contains("prayer"))
		{
			handlePrayerActivation(event, option, target);
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		// Monitor prayer-related varbit changes
		// This could be used to detect prayer XP gains or prayer level changes
		monitorPrayerChanges(event);
	}

	private void handlePrayerActivation(MenuOptionClicked event, String option, String target)
	{
		// Extract prayer name from target
		String prayerName = extractPrayerName(target);
		if (prayerName == null)
		{
			return;
		}

		// Check if activating this prayer would gain unwanted XP
		if (wouldGainUnwantedPrayerXP(prayerName))
		{
			String message = String.format("Activating %s may gain unwanted prayer XP", prayerName);

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.SKILL_TRAINING, 
				message, 
				RiskLevel.MEDIUM
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked prayer activation: {}", prayerName);
			}
		}
	}

	private void monitorPrayerChanges(VarbitChanged event)
	{
		// Monitor prayer-related varbits
		// This is a placeholder for future prayer monitoring functionality
		// In a real implementation, you'd monitor specific varbits related to prayer XP
	}

	private String extractPrayerName(String target)
	{
		// Remove common prefixes and suffixes from prayer names
		String name = target;
		
		// Remove "Activate " prefix
		if (name.startsWith("Activate "))
		{
			name = name.substring(9);
		}
		
		// Remove "->" and everything after it
		if (name.contains("->"))
		{
			name = name.substring(0, name.indexOf("->")).trim();
		}
		
		return name.trim();
	}

	private boolean wouldGainUnwantedPrayerXP(String prayerName)
	{
		// Check if this prayer would gain XP when the target prayer level is reached
		int currentPrayer = levelMonitor.getCurrentLevel(net.runelite.api.Skill.PRAYER);
		int targetPrayer = levelMonitor.getTargetLevel(net.runelite.api.Skill.PRAYER);
		
		// If target prayer level is reached, block prayer activation
		if (targetPrayer > 0 && currentPrayer >= targetPrayer)
		{
			return true;
		}

		// Check for specific prayers that might gain XP
		if (isXPGainingPrayer(prayerName))
		{
			return true;
		}

		return false;
	}

	private boolean isXPGainingPrayer(String prayerName)
	{
		String lowerName = prayerName.toLowerCase();

		// Check for prayers that gain XP when used
		// Note: Most prayers don't gain XP, but some special cases might
		// This is a placeholder for future prayer XP monitoring
		
		// For now, we'll focus on prayer level protection
		return false;
	}

	/**
	 * Check if a prayer is currently active
	 */
	public boolean isPrayerActive(String prayerName)
	{
		// This would check if a specific prayer is currently active
		// Implementation would depend on the specific prayer and how to check its state
		return false; // Placeholder
	}

	/**
	 * Get the prayer level requirement for a specific prayer
	 */
	public int getPrayerLevelRequirement(String prayerName)
	{
		// This would return the prayer level required to use a specific prayer
		// Implementation would depend on the prayer database
		
		String lowerName = prayerName.toLowerCase();
		
		// Basic prayer level requirements (simplified)
		if (lowerName.contains("thick skin") || lowerName.contains("burst of strength"))
		{
			return 1;
		}
		else if (lowerName.contains("clarity of thought") || lowerName.contains("sharp eye"))
		{
			return 4;
		}
		else if (lowerName.contains("improved reflexes") || lowerName.contains("hawk eye"))
		{
			return 7;
		}
		else if (lowerName.contains("incredible reflexes") || lowerName.contains("eagle eye"))
		{
			return 10;
		}
		else if (lowerName.contains("protect from melee") || lowerName.contains("protect from missiles"))
		{
			return 15;
		}
		else if (lowerName.contains("protect from magic"))
		{
			return 20;
		}
		else if (lowerName.contains("retribution"))
		{
			return 22;
		}
		else if (lowerName.contains("redemption"))
		{
			return 25;
		}
		else if (lowerName.contains("smite"))
		{
			return 28;
		}
		else if (lowerName.contains("preserve"))
		{
			return 35;
		}
		else if (lowerName.contains("chivalry"))
		{
			return 43;
		}
		else if (lowerName.contains("piety"))
		{
			return 70;
		}
		else if (lowerName.contains("rigour"))
		{
			return 74;
		}
		else if (lowerName.contains("augury"))
		{
			return 77;
		}

		return 1; // Default to level 1
	}

	/**
	 * Check if the player has the required prayer level for a prayer
	 */
	public boolean hasRequiredPrayerLevel(String prayerName)
	{
		int requiredLevel = getPrayerLevelRequirement(prayerName);
		int currentLevel = levelMonitor.getCurrentLevel(net.runelite.api.Skill.PRAYER);
		
		return currentLevel >= requiredLevel;
	}
}
