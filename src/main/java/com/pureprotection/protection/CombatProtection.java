package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetInfo;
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
		// Note: COMBAT_OPTIONS widget ID may vary, so we'll use a more general approach
		// In a real implementation, you'd need to find the correct widget ID
		if (event.getGroupId() == 164) // Combat options group ID (placeholder)
		{
			monitorAttackStyle();
		}
	}

	private void monitorAttackStyle()
	{
		// For now, we'll use a simplified approach
		// In a real implementation, you'd need to get the correct widget ID
		Widget combatOptions = client.getWidget(164, 0); // Placeholder widget ID
		if (combatOptions == null)
		{
			return;
		}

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
		// For now, we'll use a simplified approach
		// In a real implementation, you'd need to get the correct widget ID
		Widget combatOptions = client.getWidget(164, 0); // Placeholder widget ID
		if (combatOptions == null)
		{
			return -1;
		}

		// Check which attack style is selected
		Widget[] children = combatOptions.getChildren();
		if (children == null)
		{
			return -1;
		}

		for (int i = 0; i < children.length; i++)
		{
			Widget child = children[i];
			if (child != null && child.getSpriteId() != -1)
			{
				// This indicates the selected attack style
				return i;
			}
		}

		return -1;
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
