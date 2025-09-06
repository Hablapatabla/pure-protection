package com.pureprotection.data;

import com.pureprotection.config.PureProtectionConfig.PureBuildPreset;
import com.pureprotection.utils.CombatLevelCalculator;
import net.runelite.api.Client;
import net.runelite.api.Skill;

/**
 * Handles pure build preset configurations
 * Provides target levels for different pure build types
 */
public class PureBuildPresets
{
	/**
	 * Get target levels for a specific pure build preset
	 */
	public static PureBuildLevels getPresetLevels(PureBuildPreset preset, Client client)
	{
		CombatLevelCalculator calculator = new CombatLevelCalculator();
		
		switch (preset)
		{
			case ONE_DEF_PURE:
				// 1 Defence Pure: 60/60/1/60/43/60
				int oneDefCombat = calculator.calculateCombatLevel(60, 60, 1, 60, 43, 60, 60);
				return new PureBuildLevels(
					oneDefCombat, // calculated combat level
					60, // attack
					60, // strength
					1,  // defence
					60, // ranged
					43, // prayer
					60, // magic
					oneDefCombat  // combat level target
				);
			
			case ZERKER:
				// Zerker: 60/60/45/60/43/60
				int zerkerCombat = calculator.calculateCombatLevel(60, 60, 45, 60, 43, 60, 60);
				return new PureBuildLevels(
					zerkerCombat, // calculated combat level
					60, // attack
					60, // strength
					45, // defence
					60, // ranged
					43, // prayer
					60, // magic
					zerkerCombat  // combat level target
				);
			
			case VOID_PURE:
				// Void Pure: 60/60/42/60/43/60
				int voidCombat = calculator.calculateCombatLevel(60, 60, 42, 60, 43, 60, 60);
				return new PureBuildLevels(
					voidCombat, // calculated combat level
					60, // attack
					60, // strength
					42, // defence
					60, // ranged
					43, // prayer
					60, // magic
					voidCombat  // combat level target
				);
			
			case MED_LEVEL:
				// Med Level: 70/70/70/70/70/70
				int medCombat = calculator.calculateCombatLevel(70, 70, 70, 70, 70, 70, 70);
				return new PureBuildLevels(
					medCombat, // calculated combat level
					70, // attack
					70, // strength
					70, // defence
					70, // ranged
					70, // prayer
					70, // magic
					medCombat  // combat level target
				);
			
			case MAIN:
				// Main Account: 99/99/99/99/99/99
				int mainCombat = calculator.calculateCombatLevel(99, 99, 99, 99, 99, 99, 99);
				return new PureBuildLevels(
					mainCombat, // calculated combat level
					99, // attack
					99, // strength
					99, // defence
					99, // ranged
					99, // prayer
					99, // magic
					mainCombat  // combat level target
				);
			
			case RANGE_TANK:
				// Range Tank: 60/60/99/99/70/60
				int rangeTankCombat = calculator.calculateCombatLevel(60, 60, 99, 99, 70, 60, 99);
				return new PureBuildLevels(
					rangeTankCombat, // calculated combat level
					60, // attack
					60, // strength
					99, // defence
					99, // ranged
					70, // prayer
					60, // magic
					rangeTankCombat  // combat level target
				);
			
			case MAGE_TANK:
				// Mage Tank: 60/60/99/60/70/99
				int mageTankCombat = calculator.calculateCombatLevel(60, 60, 99, 60, 70, 99, 99);
				return new PureBuildLevels(
					mageTankCombat, // calculated combat level
					60, // attack
					60, // strength
					99, // defence
					60, // ranged
					70, // prayer
					99, // magic
					mageTankCombat  // combat level target
				);
			
			case CUSTOM:
			default:
				// Use current levels as targets
				return getCurrentLevelsAsTargets(client);
		}
	}

	/**
	 * Get current player levels as target levels (for custom preset)
	 */
	private static PureBuildLevels getCurrentLevelsAsTargets(Client client)
	{
		CombatLevelCalculator calculator = new CombatLevelCalculator();
		
		// Get current skill levels
		int attack = client.getRealSkillLevel(Skill.ATTACK);
		int strength = client.getRealSkillLevel(Skill.STRENGTH);
		int defence = client.getRealSkillLevel(Skill.DEFENCE);
		int ranged = client.getRealSkillLevel(Skill.RANGED);
		int prayer = client.getRealSkillLevel(Skill.PRAYER);
		int magic = client.getRealSkillLevel(Skill.MAGIC);
		int hitpoints = client.getRealSkillLevel(Skill.HITPOINTS);
		
		// Calculate current combat level
		int currentCombat = calculator.calculateCombatLevel(attack, strength, defence, ranged, prayer, magic, hitpoints);
		
		return new PureBuildLevels(
			currentCombat, // current combat level
			attack,
			strength,
			defence,
			ranged,
			prayer,
			magic,
			currentCombat  // use current combat level as target
		);
	}

	/**
	 * Data class to hold pure build level targets
	 */
	public static class PureBuildLevels
	{
		private final int combatLevel;
		private final int attack;
		private final int strength;
		private final int defence;
		private final int ranged;
		private final int prayer;
		private final int magic;

		public PureBuildLevels(int combatLevel, int attack, int strength, int defence, 
							  int ranged, int prayer, int magic, int combatLevelTarget)
		{
			this.combatLevel = combatLevelTarget; // Use the last parameter as combat level target
			this.attack = attack;
			this.strength = strength;
			this.defence = defence;
			this.ranged = ranged;
			this.prayer = prayer;
			this.magic = magic;
		}

		public int getCombatLevel() { return combatLevel; }
		public int getAttack() { return attack; }
		public int getStrength() { return strength; }
		public int getDefence() { return defence; }
		public int getRanged() { return ranged; }
		public int getPrayer() { return prayer; }
		public int getMagic() { return magic; }
	}
}
