package com.pureprotection.ui;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;
import com.pureprotection.config.PureProtectionConfig;
import com.pureprotection.protection.LevelMonitor;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.List;

@Singleton
public class PureProtectionOverlay extends Overlay
{
	private final PureProtectionConfig config;
	private final LevelMonitor levelMonitor;
	private final PanelComponent panelComponent;

	@Inject
	private PureProtectionOverlay(Client client, PureProtectionConfig config, LevelMonitor levelMonitor)
	{
		this.config = config;
		this.levelMonitor = levelMonitor;
		this.panelComponent = new PanelComponent();

		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showOverlay())
		{
			return null;
		}

		panelComponent.getChildren().clear();

		// Title
		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Pure Protection")
			.color(Color.CYAN)
			.build());

		// Combat level display
		if (config.showCombatLevel())
		{
			int currentCombat = levelMonitor.getCurrentCombatLevel();
			int targetCombat = levelMonitor.getTargetCombatLevel();
			
			Color combatColor = Color.GREEN;
			if (targetCombat > 0)
			{
				if (currentCombat > targetCombat)
				{
					combatColor = Color.RED;
				}
				else if (currentCombat == targetCombat)
				{
					combatColor = Color.YELLOW;
				}
			}

			String combatText = targetCombat > 0 ? 
				String.format("Combat: %d/%d", currentCombat, targetCombat) :
				String.format("Combat: %d", currentCombat);

			panelComponent.getChildren().add(LineComponent.builder()
				.left(combatText)
				.leftColor(combatColor)
				.build());
		}

		// Skill levels display
		List<Skill> combatSkills = List.of(
			Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, 
			Skill.RANGED, Skill.PRAYER, Skill.MAGIC
		);

		for (Skill skill : combatSkills)
		{
			int current = levelMonitor.getCurrentLevel(skill);
			int target = levelMonitor.getTargetLevel(skill);
			
			// Only show skills with targets set
			if (target > 0)
			{
				Color skillColor = Color.GREEN;
				if (current > target)
				{
					skillColor = Color.RED;
				}
				else if (current == target)
				{
					skillColor = Color.YELLOW;
				}

				String skillText = String.format("%s: %d/%d", 
					skill.getName(), current, target);

				panelComponent.getChildren().add(LineComponent.builder()
					.left(skillText)
					.leftColor(skillColor)
					.build());
			}
		}

		// Protection status
		boolean hasViolations = levelMonitor.isCombatLevelExceeded() ||
			levelMonitor.isLevelExceeded(Skill.ATTACK) ||
			levelMonitor.isLevelExceeded(Skill.STRENGTH) ||
			levelMonitor.isLevelExceeded(Skill.DEFENCE) ||
			levelMonitor.isLevelExceeded(Skill.RANGED) ||
			levelMonitor.isLevelExceeded(Skill.PRAYER) ||
			levelMonitor.isLevelExceeded(Skill.MAGIC);

		String statusText = hasViolations ? "VIOLATIONS DETECTED" : "PROTECTED";
		Color statusColor = hasViolations ? Color.RED : Color.GREEN;

		panelComponent.getChildren().add(LineComponent.builder()
			.left(statusText)
			.leftColor(statusColor)
			.build());

		// Protection mode
		String modeText = "Mode: " + config.protectionMode().toString();
		panelComponent.getChildren().add(LineComponent.builder()
			.left(modeText)
			.leftColor(Color.WHITE)
			.build());

		return panelComponent.render(graphics);
	}
}
