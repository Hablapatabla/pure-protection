package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.events.StatChanged;
import net.runelite.client.eventbus.Subscribe;
import com.pureprotection.config.PureProtectionConfig;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Singleton
public class LevelMonitor
{
	@Inject
	private Client client;

	@Inject
	private PureProtectionConfig config;

	private CombatProtection combatProtection;


	private final Map<Skill, Integer> currentLevels = new HashMap<>();
	private final Map<Skill, Integer> targetLevels = new HashMap<>();
	private int currentCombatLevel = 0;
	private int targetCombatLevel = 0;
	private boolean initialized = false;

	public void initialize()
	{
		log.info("LevelMonitor initialized");
		updateTargetLevels();
	}

	public void setCombatProtection(CombatProtection combatProtection)
	{
		this.combatProtection = combatProtection;
	}

	public void shutdown()
	{
		log.info("LevelMonitor shutdown");
		currentLevels.clear();
		targetLevels.clear();
		initialized = false;
	}

	/**
	 * Refresh target levels from config. Call this on config changes.
	 */
	public void refreshTargetsFromConfig()
	{
		updateTargetLevels();
		log.info("Target levels refreshed from config");
	}

	public void onPlayerLogin()
	{
		if (!initialized)
		{
			updateCurrentLevels();
			if (hasRealCombatLevels())
			{
				initialized = true;
				log.info("Player levels loaded - Combat: {}, Attack: {}, Strength: {}, Defence: {}, Ranged: {}, Prayer: {}, Magic: {}",
					currentCombatLevel,
					currentLevels.getOrDefault(Skill.ATTACK, 0),
					currentLevels.getOrDefault(Skill.STRENGTH, 0),
					currentLevels.getOrDefault(Skill.DEFENCE, 0),
					currentLevels.getOrDefault(Skill.RANGED, 0),
					currentLevels.getOrDefault(Skill.PRAYER, 0),
					currentLevels.getOrDefault(Skill.MAGIC, 0)
				);
				if (combatProtection != null)
				{
					log.info("Triggering widget processing after player levels loaded");
					combatProtection.onPlayerLevelsLoaded();
				}
			}
			else
			{
				log.info("Deferring initialization: combat skills not loaded yet (all zero)");
			}
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged statChanged)
	{
		Skill skill = statChanged.getSkill();
		int newLevel = statChanged.getLevel();
		int oldLevel = currentLevels.getOrDefault(skill, 0);

		// Update current level
		currentLevels.put(skill, newLevel);

		// Check if this affects combat level
		if (isCombatSkill(skill))
		{
			int newCombatLevel = calculateCombatLevel(
				currentLevels.getOrDefault(Skill.ATTACK, 1),
				currentLevels.getOrDefault(Skill.STRENGTH, 1),
				currentLevels.getOrDefault(Skill.DEFENCE, 1),
				currentLevels.getOrDefault(Skill.RANGED, 1),
				currentLevels.getOrDefault(Skill.PRAYER, 1),
				currentLevels.getOrDefault(Skill.MAGIC, 1)
			);

			if (newCombatLevel != currentCombatLevel)
			{
				log.info("Combat level changed from {} to {}", currentCombatLevel, newCombatLevel);
				currentCombatLevel = newCombatLevel;
			}
		}

		// If we were waiting for real levels, finish initialization once any combat level becomes non-zero
		if (!initialized && isCombatSkill(skill) && hasRealCombatLevels())
		{
			initialized = true;
			log.info("Player levels loaded via StatChanged - Combat: {}, Attack: {}, Strength: {}, Defence: {}, Ranged: {}, Prayer: {}, Magic: {}",
				currentCombatLevel,
				currentLevels.getOrDefault(Skill.ATTACK, 0),
				currentLevels.getOrDefault(Skill.STRENGTH, 0),
				currentLevels.getOrDefault(Skill.DEFENCE, 0),
				currentLevels.getOrDefault(Skill.RANGED, 0),
				currentLevels.getOrDefault(Skill.PRAYER, 0),
				currentLevels.getOrDefault(Skill.MAGIC, 0)
			);
			if (combatProtection != null)
			{
				combatProtection.onPlayerLevelsLoaded();
			}
		}

		// Check for level violations
		checkLevelViolation(skill, newLevel, oldLevel);
	}

	private boolean hasRealCombatLevels()
	{
		return currentLevels.getOrDefault(Skill.ATTACK, 0) > 0
			|| currentLevels.getOrDefault(Skill.STRENGTH, 0) > 0
			|| currentLevels.getOrDefault(Skill.DEFENCE, 0) > 0
			|| currentLevels.getOrDefault(Skill.RANGED, 0) > 0
			|| currentLevels.getOrDefault(Skill.PRAYER, 0) > 0
			|| currentLevels.getOrDefault(Skill.MAGIC, 0) > 0;
	}

	private void updateCurrentLevels()
	{
		for (Skill skill : Skill.values())
		{
			if (skill != Skill.OVERALL)
			{
				currentLevels.put(skill, client.getRealSkillLevel(skill));
			}
		}

		// Calculate current combat level
		currentCombatLevel = calculateCombatLevel(
			currentLevels.getOrDefault(Skill.ATTACK, 1),
			currentLevels.getOrDefault(Skill.STRENGTH, 1),
			currentLevels.getOrDefault(Skill.DEFENCE, 1),
			currentLevels.getOrDefault(Skill.RANGED, 1),
			currentLevels.getOrDefault(Skill.PRAYER, 1),
			currentLevels.getOrDefault(Skill.MAGIC, 1)
		);
	}

	private void updateTargetLevels()
	{
		targetLevels.put(Skill.ATTACK, config.targetAttack());
		targetLevels.put(Skill.STRENGTH, config.targetStrength());
		targetLevels.put(Skill.DEFENCE, config.targetDefence());
		targetLevels.put(Skill.RANGED, config.targetRanged());
		targetLevels.put(Skill.PRAYER, config.targetPrayer());
		targetLevels.put(Skill.MAGIC, config.targetMagic());
		targetCombatLevel = config.targetCombatLevel();
	}

	private void checkLevelViolation(Skill skill, int newLevel, int oldLevel)
	{
		int targetLevel = targetLevels.getOrDefault(skill, 0);
		
		// Skip if no target level set (0 means no limit)
		if (targetLevel == 0)
		{
			return;
		}

		// Check if level exceeded target
		if (newLevel > targetLevel)
		{
			String message = String.format("Pure Protection: %s level exceeded target! Current: %d, Target: %d",
				skill.getName(), newLevel, targetLevel);
			
			log.warn(message);
			
			if (config.showWarnings())
			{
				client.addChatMessage(net.runelite.api.ChatMessageType.GAMEMESSAGE, "", message, null);
			}
		}

		// Check combat level violation
		if (isCombatSkill(skill) && targetCombatLevel > 0 && currentCombatLevel > targetCombatLevel)
		{
			String message = String.format("Pure Protection: Combat level exceeded target! Current: %d, Target: %d",
				currentCombatLevel, targetCombatLevel);
			
			log.warn(message);
			
			if (config.showWarnings())
			{
				client.addChatMessage(net.runelite.api.ChatMessageType.GAMEMESSAGE, "", message, null);
			}
		}
	}

	private boolean isCombatSkill(Skill skill)
	{
		return skill == Skill.ATTACK || skill == Skill.STRENGTH || skill == Skill.DEFENCE ||
			   skill == Skill.RANGED || skill == Skill.PRAYER || skill == Skill.MAGIC;
	}

	// Getters for overlay and other components
	public int getCurrentLevel(Skill skill)
	{
		return currentLevels.getOrDefault(skill, 0);
	}

	public int getTargetLevel(Skill skill)
	{
		return targetLevels.getOrDefault(skill, 0);
	}

	public int getCurrentCombatLevel()
	{
		return currentCombatLevel;
	}

	public int getTargetCombatLevel()
	{
		return targetCombatLevel;
	}

	public boolean isLevelExceeded(Skill skill)
	{
		int current = getCurrentLevel(skill);
		int target = getTargetLevel(skill);
		return target > 0 && current > target;
	}

	public boolean isCombatLevelExceeded()
	{
		return targetCombatLevel > 0 && currentCombatLevel > targetCombatLevel;
	}

	public int getRemainingLevels(Skill skill)
	{
		int current = getCurrentLevel(skill);
		int target = getTargetLevel(skill);
		return target > 0 ? Math.max(0, target - current) : 0;
	}

	/**
	 * Calculate combat level based on combat skills
	 * Formula: floor(0.25 * (def + hp + floor(prayer/2)) + 0.325 * (att + str + range + mage))
	 */
	private int calculateCombatLevel(int attack, int strength, int defence, int ranged, int prayer, int magic)
	{
		// Calculate melee combat level
		int meleeCombat = attack + strength;
		
		// Calculate magic combat level
		int magicCombat = magic + magic; // Magic is counted twice
		
		// Calculate ranged combat level
		int rangedCombat = ranged + ranged; // Ranged is counted twice
		
		// Use the highest combat style
		int highestCombat = Math.max(meleeCombat, Math.max(magicCombat, rangedCombat));
		
		// Calculate base combat level
		int baseCombat = (int) Math.floor(0.25 * (defence + 10 + Math.floor(prayer / 2.0)) + 0.325 * highestCombat);
		
		return baseCombat;
	}
}
