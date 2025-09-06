package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.StatChanged;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetInfo;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.protection.LevelMonitor;
import com.pureprotection.protection.ActionBlocker;
import com.pureprotection.protection.ActionBlocker.ActionType;
import com.pureprotection.protection.ActionBlocker.RiskLevel;

/**
 * Combat-specific protection system
 * Handles attack style changes, equipment restrictions, and prayer protection
 */
@Slf4j
@Singleton
public class CombatProtection
{
	@Inject
	private Client client;

	@Inject
	private PureProtectionConfig config;

	@Inject
	private LevelMonitor levelMonitor;

	@Inject
	private ActionBlocker actionBlocker;

	private int lastAttackStyle = -1;
	private boolean initialized = false;
	private int equippedWeaponTypeVarbit = -1;

	public void initialize()
	{
		log.info("CombatProtection initialized");
		initialized = true;
	}

	public void shutdown()
	{
		log.info("CombatProtection shutdown");
		initialized = false;
	}

	@Subscribe
	public void onGameTick(GameTick gameTick)
	{
		if (!initialized || !config.enableCombatProtection() || !config.enableAttackStyleProtection())
		{
			return;
		}

		// Monitor attack style changes
		monitorAttackStyle();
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

		// Check for attack style changes
		if (config.enableAttackStyleProtection() && 
			(option.contains("Attack style") || option.contains("Combat style")))
		{
			handleAttackStyleChange(event, option, target);
		}

		// Check for equipment changes
		if (config.enableEquipmentProtection() && 
			(option.contains("Wear") || option.contains("Equip") || option.contains("Wield")))
		{
			handleEquipmentChange(event, option, target);
		}

		// Check for prayer activation
		if (config.enablePrayerProtection() && 
			option.contains("Activate") && target.contains("prayer"))
		{
			handlePrayerActivation(event, option, target);
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		// Monitor combat interface changes
		// Check for combat interface group ID (0x0251_0000 = 38862848)
		if (event.getGroupId() == 0x0251_0000)
		{
			monitorAttackStyle();
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired scriptPostFired)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		if (scriptPostFired.getScriptId() == ScriptID.COMBAT_INTERFACE_SETUP)
		{
			processCombatWidgets();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged statChanged)
	{
		if (!initialized || !config.enableCombatProtection())
		{
			return;
		}

		// Update combat widgets when skill levels change
		if (isCombatSkill(statChanged.getSkill()))
		{
			processCombatWidgets();
		}
	}

	private void monitorAttackStyle()
	{
		// Get current attack style from combat options
		int currentStyle = getCurrentAttackStyle();
		if (currentStyle != -1 && currentStyle != lastAttackStyle)
		{
			lastAttackStyle = currentStyle;
			log.debug("Attack style changed to: {}", currentStyle);
		}
	}

	private int getCurrentAttackStyle()
	{
		// Check each combat style widget to see which one is selected
		// Using InterfaceID constants instead of deprecated WidgetInfo
		int[] styleComponentIds = {
			InterfaceID.CombatInterface._0,
			InterfaceID.CombatInterface._1,
			InterfaceID.CombatInterface._2,
			InterfaceID.CombatInterface._3
		};

		for (int i = 0; i < styleComponentIds.length; i++)
		{
			Widget styleWidget = client.getWidget(styleComponentIds[i]);
			if (styleWidget != null && styleWidget.getSpriteId() != -1)
			{
				// Check if this style is selected by looking at the background or icon
				// The selected style typically has a different sprite ID
				if (isStyleSelected(styleWidget))
				{
					return i;
				}
			}
		}

		return -1;
	}

	private boolean isStyleSelected(Widget styleWidget)
	{
		// Check if the style widget indicates it's selected
		// This is a simplified check - in reality, you'd need to examine
		// the widget's state more carefully
		return styleWidget.getSpriteId() != -1 && styleWidget.getSpriteId() != 0;
	}

	private void handleAttackStyleChange(MenuOptionClicked event, String option, String target)
	{
		// Determine which attack style is being selected
		AttackStyle newStyle = getAttackStyleFromOption(option, target);
		if (newStyle == null)
		{
			return;
		}

		// Check if this style change would violate targets
		if (wouldViolateAttackStyleTarget(newStyle))
		{
			String message = String.format("Changing to %s attack style may affect your pure build", 
				newStyle.getDisplayName());

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.ATTACK_STYLE_CHANGE, 
				message, 
				RiskLevel.MEDIUM
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked attack style change to: {}", newStyle);
			}
		}
	}

	private void handleEquipmentChange(MenuOptionClicked event, String option, String target)
	{
		// Check if equipping this item would affect combat level
		if (wouldAffectCombatLevel(target))
		{
			String message = String.format("Equipping %s may affect your combat level", target);

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.EQUIPMENT_EQUIP, 
				message, 
				RiskLevel.HIGH
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked equipment change: {}", target);
			}
		}
	}

	private void handlePrayerActivation(MenuOptionClicked event, String option, String target)
	{
		// Check if activating this prayer would gain unwanted XP
		if (wouldGainUnwantedPrayerXP(target))
		{
			String message = String.format("Activating %s may gain unwanted prayer XP", target);

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.SKILL_TRAINING, 
				message, 
				RiskLevel.MEDIUM
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked prayer activation: {}", target);
			}
		}
	}

	private AttackStyle getAttackStyleFromOption(String option, String target)
	{
		// Parse attack style from menu option
		if (target.contains("Accurate"))
		{
			return AttackStyle.ACCURATE;
		}
		else if (target.contains("Aggressive"))
		{
			return AttackStyle.AGGRESSIVE;
		}
		else if (target.contains("Defensive"))
		{
			return AttackStyle.DEFENSIVE;
		}
		else if (target.contains("Controlled"))
		{
			return AttackStyle.CONTROLLED;
		}
		else if (target.contains("Rapid"))
		{
			return AttackStyle.RAPID;
		}
		else if (target.contains("Longrange"))
		{
			return AttackStyle.LONGRANGE;
		}

		return null;
	}

	private boolean wouldViolateAttackStyleTarget(AttackStyle style)
	{
		// Check if this attack style would gain XP in unwanted skills
		switch (style)
		{
			case ACCURATE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.ATTACK);
			case AGGRESSIVE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.STRENGTH);
			case DEFENSIVE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.DEFENCE);
			case CONTROLLED:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.ATTACK) ||
					   levelMonitor.isLevelExceeded(net.runelite.api.Skill.STRENGTH) ||
					   levelMonitor.isLevelExceeded(net.runelite.api.Skill.DEFENCE);
			case RAPID:
			case LONGRANGE:
				return levelMonitor.isLevelExceeded(net.runelite.api.Skill.RANGED);
			default:
				return false;
		}
	}

	private boolean wouldAffectCombatLevel(String itemName)
	{
		// Check if equipping this item would change combat level
		// This is a simplified check - in a real implementation, you'd need
		// to check the item's stats and calculate the combat level impact
		
		// For now, we'll check for obvious combat-affecting items
		String lowerName = itemName.toLowerCase();
		
		// Check for weapons that might affect combat level
		if (lowerName.contains("sword") || lowerName.contains("scimitar") || 
			lowerName.contains("whip") || lowerName.contains("dagger") ||
			lowerName.contains("bow") || lowerName.contains("crossbow") ||
			lowerName.contains("staff") || lowerName.contains("wand"))
		{
			return true;
		}

		// Check for armor that might affect combat level
		if (lowerName.contains("armor") || lowerName.contains("armour") ||
			lowerName.contains("platebody") || lowerName.contains("chainbody") ||
			lowerName.contains("leather") || lowerName.contains("hide"))
		{
			return true;
		}

		return false;
	}

	private boolean wouldGainUnwantedPrayerXP(String prayerName)
	{
		// Check if this prayer would gain XP when the target prayer level is reached
		int currentPrayer = levelMonitor.getCurrentLevel(net.runelite.api.Skill.PRAYER);
		int targetPrayer = levelMonitor.getTargetLevel(net.runelite.api.Skill.PRAYER);
		
		// If target prayer level is reached, block prayer activation
		return targetPrayer > 0 && currentPrayer >= targetPrayer;
	}

	/**
	 * Process combat widgets to hide styles that would gain unwanted XP
	 */
	private void processCombatWidgets()
	{
		if (!config.enableAttackStyleProtection())
		{
			return;
		}

		// Get current weapon type
		equippedWeaponTypeVarbit = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);

		// Hide defensive style if defense is at or above target
		hideDefensiveStyleIfNeeded();
	}

	/**
	 * Hide the defensive combat style if defense level is at or above target
	 */
	private void hideDefensiveStyleIfNeeded()
	{
		int currentDefence = client.getRealSkillLevel(Skill.DEFENCE);
		int targetDefence = config.targetDefence();

		// If current defence is at or above target, hide defensive style
		boolean shouldHideDefensive = currentDefence >= targetDefence;

		// Hide defensive style (usually the 3rd option, index 2)
		hideCombatStyle(2, shouldHideDefensive);
	}

	/**
	 * Hide or show a specific combat style
	 */
	private void hideCombatStyle(int styleIndex, boolean hidden)
	{
		int componentId;
		switch (styleIndex)
		{
			case 0:
				componentId = InterfaceID.CombatInterface._0;
				break;
			case 1:
				componentId = InterfaceID.CombatInterface._1;
				break;
			case 2:
				componentId = InterfaceID.CombatInterface._2;
				break;
			case 3:
				componentId = InterfaceID.CombatInterface._3;
				break;
			default:
				return;
		}

		Widget styleWidget = client.getWidget(componentId);
		if (styleWidget != null)
		{
			styleWidget.setHidden(hidden);
			log.debug("Set combat style {} hidden: {}", styleIndex, hidden);
		}
	}

	/**
	 * Check if a skill is a combat skill
	 */
	private boolean isCombatSkill(Skill skill)
	{
		return skill == Skill.ATTACK || skill == Skill.STRENGTH || skill == Skill.DEFENCE ||
			   skill == Skill.RANGED || skill == Skill.PRAYER || skill == Skill.MAGIC ||
			   skill == Skill.HITPOINTS;
	}

	/**
	 * Attack style enumeration
	 */
	public enum AttackStyle
	{
		ACCURATE("Accurate"),
		AGGRESSIVE("Aggressive"),
		DEFENSIVE("Defensive"),
		CONTROLLED("Controlled"),
		RAPID("Rapid"),
		LONGRANGE("Longrange");

		private final String displayName;

		AttackStyle(String displayName)
		{
			this.displayName = displayName;
		}

		public String getDisplayName()
		{
			return displayName;
		}
	}
}
