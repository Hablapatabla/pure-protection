package com.pureprotection.data;

import com.pureprotection.config.PureProtectionConfig.PureBuildPreset;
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
		switch (preset)
		{
			case ONE_DEF_PURE:
				return new PureBuildLevels(
					0,  // combat level (no limit)
					60, // attack
					60, // strength
					1,  // defence
					60, // ranged
					43, // prayer
					60, // magic
					0   // combat level (no limit)
				);
			
			case ZERKER:
				return new PureBuildLevels(
					0,  // combat level (no limit)
					60, // attack
					60, // strength
					45, // defence
					60, // ranged
					43, // prayer
					60, // magic
					0   // combat level (no limit)
				);
			
			case VOID_PURE:
				return new PureBuildLevels(
					0,  // combat level (no limit)
					60, // attack
					60, // strength
					42, // defence
					60, // ranged
					43, // prayer
					60, // magic
					0   // combat level (no limit)
				);
			
			case MED_LEVEL:
				return new PureBuildLevels(
					0,  // combat level (no limit)
					70, // attack
					70, // strength
					70, // defence
					70, // ranged
					70, // prayer
					70, // magic
					0   // combat level (no limit)
				);
			
			case MAIN:
				return new PureBuildLevels(
					0,  // combat level (no limit)
					99, // attack
					99, // strength
					99, // defence
					99, // ranged
					99, // prayer
					99, // magic
					0   // combat level (no limit)
				);
			
			case RANGE_TANK:
				return new PureBuildLevels(
					0,  // combat level (no limit)
					60, // attack
					60, // strength
					99, // defence
					99, // ranged
					70, // prayer
					60, // magic
					0   // combat level (no limit)
				);
			
			case MAGE_TANK:
				return new PureBuildLevels(
					0,  // combat level (no limit)
					60, // attack
					60, // strength
					99, // defence
					60, // ranged
					70, // prayer
					99, // magic
					0   // combat level (no limit)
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
		return new PureBuildLevels(
			0, // combat level (no limit)
			client.getRealSkillLevel(Skill.ATTACK),
			client.getRealSkillLevel(Skill.STRENGTH),
			client.getRealSkillLevel(Skill.DEFENCE),
			client.getRealSkillLevel(Skill.RANGED),
			client.getRealSkillLevel(Skill.PRAYER),
			client.getRealSkillLevel(Skill.MAGIC),
			0  // combat level (no limit)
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
