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
	 * Formula from OSRS Wiki: Base = 0.25 × (Defence + Hitpoints + ⌊Prayer ÷ 2⌋)
	 * Melee = 0.325 × (Attack + Strength)
	 * Ranged = 0.325 × ⌊Ranged × 1.5⌋
	 * Magic = 0.325 × ⌊Magic × 1.5⌋
	 * Final = ⌊Base + max(Melee, Ranged, Magic)⌋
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
		// Use default hitpoints of 10 for new accounts
		return calculateCombatLevel(attack, strength, defence, ranged, prayer, magic, 10);
	}

	/**
	 * Calculate combat level with hitpoints (if available)
	 * Formula from OSRS Wiki: Base = 0.25 × (Defence + Hitpoints + ⌊Prayer ÷ 2⌋)
	 * Melee = 0.325 × (Attack + Strength)
	 * Ranged = 0.325 × ⌊Ranged × 1.5⌋
	 * Magic = 0.325 × ⌊Magic × 1.5⌋
	 * Final = ⌊Base + max(Melee, Ranged, Magic)⌋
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
		// Calculate base combat level: 0.25 × (Defence + Hitpoints + ⌊Prayer ÷ 2⌋)
		double base = 0.25 * (defence + hitpoints + Math.floor(prayer / 2.0));
		
		// Calculate melee combat level: 0.325 × (Attack + Strength)
		double melee = 0.325 * (attack + strength);
		
		// Calculate ranged combat level: 0.325 × ⌊Ranged × 1.5⌋
		double rangedCombat = 0.325 * Math.floor(ranged * 1.5);
		
		// Calculate magic combat level: 0.325 × ⌊Magic × 1.5⌋
		double magicCombat = 0.325 * Math.floor(magic * 1.5);
		
		// Use the highest combat style
		double highestCombat = Math.max(melee, Math.max(rangedCombat, magicCombat));
		
		// Final combat level: ⌊Base + max(Melee, Ranged, Magic)⌋
		return (int) Math.floor(base + highestCombat);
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
