package com.pureprotection.protection;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.eventbus.Subscribe;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.protection.LevelMonitor;
import com.pureprotection.protection.ActionBlocker;
import com.pureprotection.protection.ActionBlocker.ActionType;
import com.pureprotection.protection.ActionBlocker.RiskLevel;

/**
 * Equipment-specific protection system
 * Monitors equipment changes and prevents items that would affect combat level
 */
@Slf4j
@Singleton
public class EquipmentProtection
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
		log.info("EquipmentProtection initialized");
		initialized = true;
	}

	public void shutdown()
	{
		log.info("EquipmentProtection shutdown");
		initialized = false;
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (!initialized || !config.enableEquipmentProtection())
		{
			return;
		}

		// Monitor equipment changes (container ID 93 is equipment)
		if (event.getContainerId() == 93)
		{
			monitorEquipmentChanges(event);
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!initialized || !config.enableEquipmentProtection())
		{
			return;
		}

		String option = event.getMenuOption();
		String target = event.getMenuTarget();

		// Check for equipment-related actions
		if (option.contains("Wear") || option.contains("Equip") || option.contains("Wield") ||
			option.contains("Remove") || option.contains("Unequip"))
		{
			handleEquipmentAction(event, option, target);
		}
	}

	private void monitorEquipmentChanges(ItemContainerChanged event)
	{
		Item[] items = event.getItemContainer().getItems();
		if (items == null)
		{
			return;
		}

		// Check each equipment slot for changes
		for (int i = 0; i < items.length; i++)
		{
			Item item = items[i];
			if (item != null && item.getId() != -1)
			{
				// Check if this item would affect combat level
				if (wouldAffectCombatLevel(item))
				{
					String message = String.format("Equipment change detected: Item may affect combat level");

					log.warn("Equipment change warning: {}", message);
					
					if (config.showWarnings())
					{
						client.addChatMessage(net.runelite.api.ChatMessageType.GAMEMESSAGE, "", message, null);
					}
				}
			}
		}
	}

	private void handleEquipmentAction(MenuOptionClicked event, String option, String target)
	{
		// Extract item name from target
		String itemName = extractItemName(target);
		if (itemName == null)
		{
			return;
		}

		// Check if this action would affect combat level
		if (wouldAffectCombatLevel(itemName))
		{
			String action = option.contains("Remove") || option.contains("Unequip") ? "removing" : "equipping";
			String message = String.format("%s %s may affect your combat level", 
				action.substring(0, 1).toUpperCase() + action.substring(1), itemName);

			boolean blocked = actionBlocker.shouldBlockAction(
				ActionType.EQUIPMENT_CHANGE, 
				message, 
				RiskLevel.HIGH
			);

			if (blocked)
			{
				event.consume();
				log.warn("Blocked equipment action: {} {}", option, itemName);
			}
		}
	}

	private String extractItemName(String target)
	{
		// Remove common prefixes and suffixes from item names
		String name = target;
		
		// Remove "Wear " prefix
		if (name.startsWith("Wear "))
		{
			name = name.substring(5);
		}
		
		// Remove "Equip " prefix
		if (name.startsWith("Equip "))
		{
			name = name.substring(6);
		}
		
		// Remove "Wield " prefix
		if (name.startsWith("Wield "))
		{
			name = name.substring(6);
		}
		
		// Remove "Remove " prefix
		if (name.startsWith("Remove "))
		{
			name = name.substring(7);
		}
		
		// Remove "Unequip " prefix
		if (name.startsWith("Unequip "))
		{
			name = name.substring(8);
		}
		
		// Remove "->" and everything after it
		if (name.contains("->"))
		{
			name = name.substring(0, name.indexOf("->")).trim();
		}
		
		return name.trim();
	}

	private boolean wouldAffectCombatLevel(Item item)
	{
		if (item == null || item.getId() == -1)
		{
			return false;
		}

		// For now, we'll use a simplified check based on item ID
		// In a real implementation, you'd need to get the item name from the item definition
		return wouldAffectCombatLevelById(item.getId());
	}

	private boolean wouldAffectCombatLevel(String itemName)
	{
		if (itemName == null || itemName.isEmpty())
		{
			return false;
		}

		String lowerName = itemName.toLowerCase();

		// Check for weapons that affect combat level
		if (isCombatWeapon(lowerName))
		{
			return true;
		}

		// Check for armor that affects combat level
		if (isCombatArmor(lowerName))
		{
			return true;
		}

		// Check for shields that affect combat level
		if (isCombatShield(lowerName))
		{
			return true;
		}

		// Check for amulets/rings that affect combat level
		if (isCombatJewelry(lowerName))
		{
			return true;
		}

		return false;
	}

	private boolean isCombatWeapon(String itemName)
	{
		return itemName.contains("sword") || itemName.contains("scimitar") || 
			   itemName.contains("whip") || itemName.contains("dagger") ||
			   itemName.contains("bow") || itemName.contains("crossbow") ||
			   itemName.contains("staff") || itemName.contains("wand") ||
			   itemName.contains("mace") || itemName.contains("axe") ||
			   itemName.contains("spear") || itemName.contains("halberd") ||
			   itemName.contains("claws") || itemName.contains("knife") ||
			   itemName.contains("dart") || itemName.contains("javelin") ||
			   itemName.contains("throwing") || itemName.contains("chinchompa");
	}

	private boolean isCombatArmor(String itemName)
	{
		return itemName.contains("armor") || itemName.contains("armour") ||
			   itemName.contains("platebody") || itemName.contains("chainbody") ||
			   itemName.contains("leather") || itemName.contains("hide") ||
			   itemName.contains("robe") || itemName.contains("vestment") ||
			   itemName.contains("hauberk") || itemName.contains("brassard") ||
			   itemName.contains("cuirass") || itemName.contains("body");
	}

	private boolean isCombatShield(String itemName)
	{
		return itemName.contains("shield") || itemName.contains("defender") ||
			   itemName.contains("book") || itemName.contains("buckler") ||
			   itemName.contains("kiteshield") || itemName.contains("sq shield");
	}

	private boolean isCombatJewelry(String itemName)
	{
		return itemName.contains("amulet") || itemName.contains("necklace") ||
			   itemName.contains("ring") || itemName.contains("bracelet") ||
			   itemName.contains("gloves") || itemName.contains("gauntlets") ||
			   itemName.contains("boots") || itemName.contains("sandals") ||
			   itemName.contains("cape") || itemName.contains("cloak");
	}

	private boolean wouldAffectCombatLevelById(int itemId)
	{
		// This is a simplified check based on item ID ranges
		// In a real implementation, you'd need to check the item's actual stats
		
		// Check for common weapon IDs (simplified ranges)
		if ((itemId >= 1205 && itemId <= 1215) || // Bronze swords
			(itemId >= 1289 && itemId <= 1299) || // Iron swords
			(itemId >= 1291 && itemId <= 1301) || // Steel swords
			(itemId >= 1303 && itemId <= 1313) || // Black swords
			(itemId >= 1315 && itemId <= 1325) || // Mithril swords
			(itemId >= 1327 && itemId <= 1337) || // Adamant swords
			(itemId >= 1339 && itemId <= 1349))   // Rune swords
		{
			return true;
		}

		// Check for common armor IDs (simplified ranges)
		if ((itemId >= 1101 && itemId <= 1115) || // Bronze armor
			(itemId >= 1115 && itemId <= 1129) || // Iron armor
			(itemId >= 1129 && itemId <= 1143) || // Steel armor
			(itemId >= 1143 && itemId <= 1157) || // Black armor
			(itemId >= 1157 && itemId <= 1171) || // Mithril armor
			(itemId >= 1171 && itemId <= 1185) || // Adamant armor
			(itemId >= 1185 && itemId <= 1199))   // Rune armor
		{
			return true;
		}

		return false;
	}

	/**
	 * Get the combat level impact of equipping an item
	 * This is a simplified calculation - in a real implementation,
	 * you'd need to check the item's actual stats
	 */
	public int getCombatLevelImpact(String itemName)
	{
		if (!wouldAffectCombatLevel(itemName))
		{
			return 0;
		}

		// This is a placeholder - in reality, you'd need to:
		// 1. Get the item's stats (attack, strength, defence, ranged, magic bonuses)
		// 2. Calculate the new combat level with these stats
		// 3. Compare with current combat level
		
		return 1; // Placeholder: assume +1 combat level impact
	}
}
