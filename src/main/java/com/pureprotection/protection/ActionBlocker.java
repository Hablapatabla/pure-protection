package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ChatMessageType;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.config.PureProtectionConfig.ProtectionMode;

/**
 * Core action blocking system for the Pure Protection plugin
 * Handles blocking or warning about risky actions based on configuration
 */
@Slf4j
@Singleton
public class ActionBlocker
{
	@Inject
	private Client client;

	@Inject
	private PureProtectionConfig config;


	private boolean initialized = false;

	public void initialize()
	{
		log.info("ActionBlocker initialized");
		initialized = true;
	}

	public void shutdown()
	{
		log.info("ActionBlocker shutdown");
		initialized = false;
	}

	/**
	 * Check if an action should be blocked or warned about
	 * 
	 * @param actionType The type of action being performed
	 * @param actionDescription Description of the action
	 * @param riskLevel The risk level of the action (LOW, MEDIUM, HIGH, CRITICAL)
	 * @return true if the action should be blocked, false otherwise
	 */
	public boolean shouldBlockAction(ActionType actionType, String actionDescription, RiskLevel riskLevel)
	{
		if (!initialized || config.protectionMode() == ProtectionMode.DISABLED)
		{
			return false;
		}

		// Check if this type of protection is enabled
		if (!isProtectionEnabled(actionType))
		{
			return false;
		}

		// In strict mode, block all risky actions
		if (config.protectionMode() == ProtectionMode.STRICT)
		{
			blockAction(actionType, actionDescription, riskLevel);
			return true;
		}

		// In warning mode, just warn
		if (config.protectionMode() == ProtectionMode.WARNING)
		{
			warnAction(actionType, actionDescription, riskLevel);
			return false;
		}

		return false;
	}

	/**
	 * Check if a specific protection type is enabled
	 */
	private boolean isProtectionEnabled(ActionType actionType)
	{
		switch (actionType)
		{
			case COMBAT_LEVEL_CHANGE:
			case ATTACK_STYLE_CHANGE:
			case EQUIPMENT_CHANGE:
				return config.enableCombatProtection();
			case QUEST_COMPLETION:
			case QUEST_ACCEPTANCE:
				return config.enableQuestProtection();
			case EQUIPMENT_EQUIP:
			case EQUIPMENT_UNEQUIP:
				return config.enableEquipmentProtection();
			default:
				return true;
		}
	}

	/**
	 * Block an action and show appropriate message
	 */
	private void blockAction(ActionType actionType, String actionDescription, RiskLevel riskLevel)
	{
		String message = String.format("Pure Protection: BLOCKED - %s (Risk: %s)", 
			actionDescription, riskLevel.getDisplayName());
		
		log.warn("Action blocked: {} - {}", actionType, actionDescription);
		
		if (config.showWarnings())
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
		}
	}

	/**
	 * Warn about an action
	 */
	private void warnAction(ActionType actionType, String actionDescription, RiskLevel riskLevel)
	{
		String message = String.format("Pure Protection: WARNING - %s (Risk: %s)", 
			actionDescription, riskLevel.getDisplayName());
		
		log.info("Action warning: {} - {}", actionType, actionDescription);
		
		if (config.showWarnings())
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
		}
	}

	/**
	 * Check if a skill level change would violate targets
	 */
	public boolean wouldViolateTargets(String skillName, int newLevel)
	{
		// This would be implemented to check against target levels
		// For now, return false as a placeholder
		return false;
	}

	/**
	 * Check if a combat level change would violate targets
	 */
	public boolean wouldViolateCombatTarget(int newCombatLevel)
	{
		int targetCombat = config.targetCombatLevel();
		return targetCombat > 0 && newCombatLevel > targetCombat;
	}

	/**
	 * Action types that can be protected against
	 */
	public enum ActionType
	{
		COMBAT_LEVEL_CHANGE("Combat Level Change"),
		ATTACK_STYLE_CHANGE("Attack Style Change"),
		EQUIPMENT_CHANGE("Equipment Change"),
		EQUIPMENT_EQUIP("Equipment Equip"),
		EQUIPMENT_UNEQUIP("Equipment Unequip"),
		QUEST_COMPLETION("Quest Completion"),
		QUEST_ACCEPTANCE("Quest Acceptance"),
		SKILL_TRAINING("Skill Training"),
		XP_GAIN("XP Gain");

		private final String displayName;

		ActionType(String displayName)
		{
			this.displayName = displayName;
		}

		public String getDisplayName()
		{
			return displayName;
		}
	}

	/**
	 * Risk levels for actions
	 */
	public enum RiskLevel
	{
		LOW("Low"),
		MEDIUM("Medium"),
		HIGH("High"),
		CRITICAL("Critical");

		private final String displayName;

		RiskLevel(String displayName)
		{
			this.displayName = displayName;
		}

		public String getDisplayName()
		{
			return displayName;
		}
	}
}
