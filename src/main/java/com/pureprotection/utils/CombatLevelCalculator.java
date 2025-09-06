package com.pureprotection.utils;

import com.google.inject.Singleton;

/**
 * Utility class for calculating combat levels in Old School RuneScape
 * Based on the official OSRS combat level formula
 */
@Singleton
public class CombatLevelCalculator
{
	/**
	 * Calculate combat level based on combat skills
	 * Formula: floor(0.25 * (def + hp + floor(prayer/2)) + 0.325 * (att + str + range + mage))
	 * 
	 * @param attack Attack level
	 * @param strength Strength level
	 * @param defence Defence level
	 * @param ranged Ranged level
	 * @param prayer Prayer level
	 * @param magic Magic level
	 * @return Combat level
	 */
	public int calculateCombatLevel(int attack, int strength, int defence, int ranged, int prayer, int magic)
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

	/**
	 * Calculate combat level with hitpoints (if available)
	 * 
	 * @param attack Attack level
	 * @param strength Strength level
	 * @param defence Defence level
	 * @param ranged Ranged level
	 * @param prayer Prayer level
	 * @param magic Magic level
	 * @param hitpoints Hitpoints level
	 * @return Combat level
	 */
	public int calculateCombatLevel(int attack, int strength, int defence, int ranged, int prayer, int magic, int hitpoints)
	{
		// Calculate melee combat level
		int meleeCombat = attack + strength;
		
		// Calculate magic combat level
		int magicCombat = magic + magic; // Magic is counted twice
		
		// Calculate ranged combat level
		int rangedCombat = ranged + ranged; // Ranged is counted twice
		
		// Use the highest combat style
		int highestCombat = Math.max(meleeCombat, Math.max(magicCombat, rangedCombat));
		
		// Calculate base combat level with hitpoints
		int baseCombat = (int) Math.floor(0.25 * (defence + hitpoints + Math.floor(prayer / 2.0)) + 0.325 * highestCombat);
		
		return baseCombat;
	}

	/**
	 * Check if a skill change would affect combat level
	 * 
	 * @param skill The skill that changed
	 * @return true if the skill affects combat level
	 */
	public boolean isCombatSkill(String skill)
	{
		return "Attack".equals(skill) || "Strength".equals(skill) || "Defence".equals(skill) ||
			   "Ranged".equals(skill) || "Prayer".equals(skill) || "Magic".equals(skill) ||
			   "Hitpoints".equals(skill);
	}

	/**
	 * Get the combat level impact of gaining a level in a specific skill
	 * 
	 * @param skill The skill gaining a level
	 * @param currentAttack Current attack level
	 * @param currentStrength Current strength level
	 * @param currentDefence Current defence level
	 * @param currentRanged Current ranged level
	 * @param currentPrayer Current prayer level
	 * @param currentMagic Current magic level
	 * @param currentHitpoints Current hitpoints level
	 * @return The change in combat level (positive for increase, negative for decrease)
	 */
	public int getCombatLevelImpact(String skill, int currentAttack, int currentStrength, int currentDefence,
									int currentRanged, int currentPrayer, int currentMagic, int currentHitpoints)
	{
		int currentCombat = calculateCombatLevel(currentAttack, currentStrength, currentDefence,
												currentRanged, currentPrayer, currentMagic, currentHitpoints);

		int newCombat;
		switch (skill)
		{
			case "Attack":
				newCombat = calculateCombatLevel(currentAttack + 1, currentStrength, currentDefence,
												currentRanged, currentPrayer, currentMagic, currentHitpoints);
				break;
			case "Strength":
				newCombat = calculateCombatLevel(currentAttack, currentStrength + 1, currentDefence,
												currentRanged, currentPrayer, currentMagic, currentHitpoints);
				break;
			case "Defence":
				newCombat = calculateCombatLevel(currentAttack, currentStrength, currentDefence + 1,
												currentRanged, currentPrayer, currentMagic, currentHitpoints);
				break;
			case "Ranged":
				newCombat = calculateCombatLevel(currentAttack, currentStrength, currentDefence,
												currentRanged + 1, currentPrayer, currentMagic, currentHitpoints);
				break;
			case "Prayer":
				newCombat = calculateCombatLevel(currentAttack, currentStrength, currentDefence,
												currentRanged, currentPrayer + 1, currentMagic, currentHitpoints);
				break;
			case "Magic":
				newCombat = calculateCombatLevel(currentAttack, currentStrength, currentDefence,
												currentRanged, currentPrayer, currentMagic + 1, currentHitpoints);
				break;
			case "Hitpoints":
				newCombat = calculateCombatLevel(currentAttack, currentStrength, currentDefence,
												currentRanged, currentPrayer, currentMagic, currentHitpoints + 1);
				break;
			default:
				return 0; // Non-combat skill
		}

		return newCombat - currentCombat;
	}
}
