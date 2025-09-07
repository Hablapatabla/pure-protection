package com.pureprotection.protection;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.EnumID;
import net.runelite.api.ParamID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.protection.LevelMonitor;

import java.util.EnumSet;
import java.util.Set;

@Slf4j
@Singleton
public class CombatProtection
{
	private int equippedWeaponTypeVarbit = -1;
	private final Set<Skill> warnedSkills = EnumSet.noneOf(Skill.class);
	// Weapon type, component, hidden
	private final Table<Integer, Integer, Boolean> widgetsToHide = HashBasedTable.create();

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private PureProtectionConfig config;

	@Inject
	private LevelMonitor levelMonitor;

	private boolean initialized = false;

	public void initialize()
	{
		log.info("CombatProtection initialized");
		initialized = true;

		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				equippedWeaponTypeVarbit = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
				// Don't call resetWarnings() here - wait for player levels to load
			}
		});
	}

	public void shutdown()
	{
		log.info("CombatProtection shutdown");
		initialized = false;
		clientThread.invokeLater(() ->
		{
			updateWidgetsToHide(false);
			processWidgets();
		});
		warnedSkills.clear();
	}

	/**
	 * Call this when player levels are loaded to initialize warned skills
	 */
	public void onPlayerLevelsLoaded()
	{
		if (!initialized)
		{
			return;
		}
		
		log.info("Player levels loaded, initializing warned skills");
		clientThread.invoke(() ->
		{
			// Refresh weapon type
			equippedWeaponTypeVarbit = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
			resetWarnings();
			updateWidgetsToHide(true);
			processWidgets();
		});
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired scriptPostFired)
	{
		if (scriptPostFired.getScriptId() == ScriptID.COMBAT_INTERFACE_SETUP)
		{
			processWidgets();
		}
	}

	/**
	 * Hide or unhide widgets depending on widgetsToHide
	 */
	private void processWidgets()
	{
		final var row = widgetsToHide.row(equippedWeaponTypeVarbit);
		for (int componentId : row.keySet())
		{
			boolean hide = widgetsToHide.get(equippedWeaponTypeVarbit, componentId);
			hideWidget(client.getWidget(componentId), hide);
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.COMBAT_WEAPON_CATEGORY)
		{
			final int currentEquippedWeaponTypeVarbit = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);

			boolean weaponSwitch = currentEquippedWeaponTypeVarbit != equippedWeaponTypeVarbit;

			equippedWeaponTypeVarbit = currentEquippedWeaponTypeVarbit;

			updateWidgetsToHide(true);

			// this is required because the widgets need to be hidden prior to interface tick, which is soon after this,
			// and before the client tick event.
			if (weaponSwitch)
			{
				processWidgets();
			}
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged statChanged)
	{
		if (!initialized)
		{
			return;
		}

		// Recompute warned skills as real levels stream in on login
		if (statChanged.getSkill() == Skill.ATTACK
			|| statChanged.getSkill() == Skill.STRENGTH
			|| statChanged.getSkill() == Skill.DEFENCE
			|| statChanged.getSkill() == Skill.RANGED
			|| statChanged.getSkill() == Skill.PRAYER
			|| statChanged.getSkill() == Skill.MAGIC)
		{
			clientThread.invoke(() ->
			{
				resetWarnings();
				updateWidgetsToHide(true);
				processWidgets();
			});
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (event.getGroup().equals("pureprotection"))
		{
			clientThread.invoke(() ->
			{
				resetWarnings();
				updateWidgetsToHide(true);
				processWidgets();
			});
		}
	}

	private void resetWarnings()
	{
		warnedSkills.clear();
		
		// Add skills that are at or over target levels
		if (levelMonitor != null)
		{
			// Get current and target levels from LevelMonitor
			int currentAttack = client.getRealSkillLevel(Skill.ATTACK);
			int targetAttack = levelMonitor.getTargetLevel(Skill.ATTACK);
			if (currentAttack >= targetAttack && targetAttack > 0)
			{
				warnedSkills.add(Skill.ATTACK);
			}

			int currentStrength = client.getRealSkillLevel(Skill.STRENGTH);
			int targetStrength = levelMonitor.getTargetLevel(Skill.STRENGTH);
			if (currentStrength >= targetStrength && targetStrength > 0)
			{
				warnedSkills.add(Skill.STRENGTH);
			}

			int currentDefence = client.getRealSkillLevel(Skill.DEFENCE);
			int targetDefence = levelMonitor.getTargetLevel(Skill.DEFENCE);
			if (currentDefence >= targetDefence && targetDefence > 0)
			{
				warnedSkills.add(Skill.DEFENCE);
			}

			int currentRanged = client.getRealSkillLevel(Skill.RANGED);
			int targetRanged = levelMonitor.getTargetLevel(Skill.RANGED);
			if (currentRanged >= targetRanged && targetRanged > 0)
			{
				warnedSkills.add(Skill.RANGED);
			}

			int currentMagic = client.getRealSkillLevel(Skill.MAGIC);
			int targetMagic = levelMonitor.getTargetLevel(Skill.MAGIC);
			if (currentMagic >= targetMagic && targetMagic > 0)
			{
				warnedSkills.add(Skill.MAGIC);
			}

			int currentPrayer = client.getRealSkillLevel(Skill.PRAYER);
			int targetPrayer = levelMonitor.getTargetLevel(Skill.PRAYER);
			if (currentPrayer >= targetPrayer && targetPrayer > 0)
			{
				warnedSkills.add(Skill.PRAYER);
			}
		}
		
		log.info("Reset warnings: {}", warnedSkills);
	}

	private void updateWidgetsToHide(boolean enabled)
	{
		AttackStyle[] attackStyles = getWeaponTypeStyles(equippedWeaponTypeVarbit);

		// Iterate over attack styles
		for (int i = 0; i < attackStyles.length; i++)
		{
			AttackStyle attackStyle = attackStyles[i];
			if (attackStyle == null)
			{
				continue;
			}

			boolean warnedSkill = false;
			for (Skill skill : attackStyle.getSkills())
			{
				if (warnedSkills.contains(skill))
				{
					warnedSkill = true;
					break;
				}
			}

			// Remove appropriate combat option
			switch (i)
			{
				case 0:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._0, enabled && warnedSkill);
					break;
				case 1:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._1, enabled && warnedSkill);
					break;
				case 2:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._2, enabled && warnedSkill);
					break;
				case 3:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface._3, enabled && warnedSkill);
					break;
				case 4:
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.AUTOCAST_BUTTONS, enabled && warnedSkill);
					break;
				case 5:
					// Magic staves defensive casting mode
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.AUTOCAST_DEFENSIVE, enabled && warnedSkill);
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.DEFENSIVE_CONTAINER_GRAPHIC0, enabled && warnedSkill);
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.DEFENSIVE_CONTAINER_GRAPHIC1, enabled && warnedSkill);
					widgetsToHide.put(equippedWeaponTypeVarbit, InterfaceID.CombatInterface.DEFENSIVE_CONTAINER_TEXT2, enabled && warnedSkill);
					break;
			}
		}
	}

	private AttackStyle[] getWeaponTypeStyles(int weaponType)
	{
		// from script4525
		int weaponStyleEnum = client.getEnum(EnumID.WEAPON_STYLES).getIntValue(weaponType);
		if (weaponStyleEnum == -1)
		{
			// Blue moon spear
			if (weaponType == 22)
			{
				return new AttackStyle[]{
					AttackStyle.ACCURATE, AttackStyle.AGGRESSIVE, null, AttackStyle.DEFENSIVE, AttackStyle.CASTING, AttackStyle.DEFENSIVE_CASTING
				};
			}

			if (weaponType == 30)
			{
				// Partisan
				return new AttackStyle[]{
					AttackStyle.ACCURATE, AttackStyle.AGGRESSIVE, AttackStyle.AGGRESSIVE, AttackStyle.DEFENSIVE
				};
			}
			return new AttackStyle[0];
		}
		int[] weaponStyleStructs = client.getEnum(weaponStyleEnum).getIntVals();

		AttackStyle[] styles = new AttackStyle[weaponStyleStructs.length];
		int i = 0;
		for (int style : weaponStyleStructs)
		{
			StructComposition attackStyleStruct = client.getStructComposition(style);
			String attackStyleName = attackStyleStruct.getStringValue(ParamID.ATTACK_STYLE_NAME);

			AttackStyle attackStyle = AttackStyle.valueOf(attackStyleName.toUpperCase());
			if (attackStyle == AttackStyle.OTHER)
			{
				// "Other" is used for no style
				++i;
				continue;
			}

			// "Defensive" is used for Defensive and also Defensive casting
			if (i == 5 && attackStyle == AttackStyle.DEFENSIVE)
			{
				attackStyle = AttackStyle.DEFENSIVE_CASTING;
			}

			styles[i++] = attackStyle;
		}
		return styles;
	}

	private static void hideWidget(Widget widget, boolean hidden)
	{
		if (widget != null)
		{
			widget.setHidden(hidden);
		}
	}

	/**
	 * Attack style enumeration - copied from Attack Styles plugin
	 */
	public enum AttackStyle
	{
		ACCURATE("Accurate", Skill.ATTACK),
		AGGRESSIVE("Aggressive", Skill.STRENGTH),
		DEFENSIVE("Defensive", Skill.DEFENCE),
		CONTROLLED("Controlled", Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE),
		RANGING("Ranging", Skill.RANGED),
		LONGRANGE("Longrange", Skill.RANGED, Skill.DEFENCE),
		CASTING("Casting", Skill.MAGIC),
		DEFENSIVE_CASTING("Defensive Casting", Skill.MAGIC, Skill.DEFENCE),
		OTHER("Other");

		private final String name;
		private final Skill[] skills;

		AttackStyle(String name, Skill... skills)
		{
			this.name = name;
			this.skills = skills;
		}

		public String getName()
		{
			return name;
		}

		public Skill[] getSkills()
		{
			return skills;
		}
	}
}