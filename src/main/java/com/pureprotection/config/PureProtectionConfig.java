package com.pureprotection.config;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup("pureprotection")
public interface PureProtectionConfig extends Config
{
	@ConfigSection(
		name = "Pure Build Preset",
		description = "Select a pure build type or use custom settings",
		position = 0
	)
	String presetSection = "preset";

	@ConfigSection(
		name = "Protection Settings",
		description = "Core protection configuration",
		position = 1
	)
	String protectionSection = "protection";

	@ConfigSection(
		name = "Target Levels",
		description = "Configure target levels for each skill",
		position = 2
	)
	String levelsSection = "levels";

	@ConfigSection(
		name = "UI Settings",
		description = "User interface configuration",
		position = 3
	)
	String uiSection = "ui";

	@ConfigItem(
		keyName = "pureBuildPreset",
		name = "Pure Build Type",
		description = "Select a pure build type to automatically configure target levels",
		section = presetSection,
		position = 0
	)
	default PureBuildPreset pureBuildPreset()
	{
		return PureBuildPreset.CUSTOM;
	}

	@ConfigItem(
		keyName = "protectionMode",
		name = "Protection Mode",
		description = "How to handle risky actions",
		section = protectionSection,
		position = 0
	)
	default ProtectionMode protectionMode()
	{
		return ProtectionMode.WARNING;
	}

	@ConfigItem(
		keyName = "enableCombatProtection",
		name = "Enable Combat Protection",
		description = "Protect against combat level changes",
		section = protectionSection,
		position = 1
	)
	default boolean enableCombatProtection()
	{
		return true;
	}

	@ConfigItem(
		keyName = "enableQuestProtection",
		name = "Enable Quest Protection",
		description = "Protect against quest completion that affects levels",
		section = protectionSection,
		position = 2
	)
	default boolean enableQuestProtection()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideRiskyQuestsInJournal",
		name = "Hide risky quests in Quest List",
		description = "Completely hide quests that would award XP over targets from the quest journal",
		section = uiSection,
		position = 3
	)
	default boolean hideRiskyQuestsInJournal()
	{
		return false;
	}

	@ConfigItem(
		keyName = "enableEquipmentProtection",
		name = "Enable Equipment Protection",
		description = "Protect against equipment changes that affect combat level",
		section = protectionSection,
		position = 3
	)
	default boolean enableEquipmentProtection()
	{
		return true;
	}

	@ConfigItem(
		keyName = "enableAttackStyleProtection",
		name = "Enable Attack Style Protection",
		description = "Protect against attack style changes that would gain unwanted XP",
		section = protectionSection,
		position = 4
	)
	default boolean enableAttackStyleProtection()
	{
		return true;
	}

	@ConfigItem(
		keyName = "enablePrayerProtection",
		name = "Enable Prayer Protection",
		description = "Protect against prayer activation that would gain unwanted XP",
		section = protectionSection,
		position = 5
	)
	default boolean enablePrayerProtection()
	{
		return true;
	}

	@ConfigItem(
		keyName = "targetCombatLevel",
		name = "Target Combat Level",
		description = "Desired combat level (0 = no limit)",
		section = levelsSection,
		position = 0
	)
	@Range(min = 0, max = 126)
	default int targetCombatLevel()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "targetAttack",
		name = "Target Attack Level",
		description = "Desired attack level (0 = no limit)",
		section = levelsSection,
		position = 1
	)
	@Range(min = 0, max = 99)
	default int targetAttack()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "targetStrength",
		name = "Target Strength Level",
		description = "Desired strength level (0 = no limit)",
		section = levelsSection,
		position = 2
	)
	@Range(min = 0, max = 99)
	default int targetStrength()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "targetDefence",
		name = "Target Defence Level",
		description = "Desired defence level (0 = no limit)",
		section = levelsSection,
		position = 3
	)
	@Range(min = 0, max = 99)
	default int targetDefence()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "targetRanged",
		name = "Target Ranged Level",
		description = "Desired ranged level (0 = no limit)",
		section = levelsSection,
		position = 4
	)
	@Range(min = 0, max = 99)
	default int targetRanged()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "targetPrayer",
		name = "Target Prayer Level",
		description = "Desired prayer level (0 = no limit)",
		section = levelsSection,
		position = 5
	)
	@Range(min = 0, max = 99)
	default int targetPrayer()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "targetMagic",
		name = "Target Magic Level",
		description = "Desired magic level (0 = no limit)",
		section = levelsSection,
		position = 6
	)
	@Range(min = 0, max = 99)
	default int targetMagic()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "showOverlay",
		name = "Show Protection Overlay",
		description = "Display protection status overlay",
		section = uiSection,
		position = 0
	)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showWarnings",
		name = "Show Warning Messages",
		description = "Display warning messages in chat",
		section = uiSection,
		position = 1
	)
	default boolean showWarnings()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showCombatLevel",
		name = "Show Combat Level",
		description = "Display current and target combat level",
		section = uiSection,
		position = 2
	)
	default boolean showCombatLevel()
	{
		return true;
	}

	enum ProtectionMode
	{
		STRICT("Strict"),
		WARNING("Warning"),
		DISABLED("Disabled");

		private final String description;

		ProtectionMode(String description)
		{
			this.description = description;
		}

		@Override
		public String toString()
		{
			return description;
		}
	}

	enum PureBuildPreset
	{
		CUSTOM("Custom"),
		ONE_DEF_PURE("1 Defence Pure"),
		ZERKER("Zerker"),
		VOID_PURE("Void Pure"),
		MED_LEVEL("Med Level"),
		MAIN("Main Account"),
		RANGE_TANK("Range Tank"),
		MAGE_TANK("Mage Tank");

		private final String displayName;

		PureBuildPreset(String displayName)
		{
			this.displayName = displayName;
		}

		@Override
		public String toString()
		{
			return displayName;
		}
	}
}
