package com.pureprotection.ui;

import com.google.inject.Singleton;
import lombok.Setter;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.*;

@Singleton
public class QuestBlockOverlay extends Overlay
{
    @Setter
    private boolean active;

    @Setter
    private String message = "Blocked risky quest interaction";

    private long showUntilMillis = 0L;

    public QuestBlockOverlay()
    {
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
        setPriority(Overlay.PRIORITY_HIGHEST);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!active)
        {
            return null;
        }

        if (System.currentTimeMillis() > showUntilMillis)
        {
            active = false;
            return null;
        }

        final Rectangle clip = graphics.getClipBounds();
        final Rectangle bounds = clip != null ? clip : new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());

        final Composite old = graphics.getComposite();
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        graphics.setColor(new Color(180, 0, 0));
        graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        graphics.setComposite(old);

        graphics.setColor(Color.WHITE);
        graphics.setFont(graphics.getFont().deriveFont(Font.BOLD, 28f));
        final FontMetrics fm = graphics.getFontMetrics();
        final int textWidth = fm.stringWidth(message);
        final int textHeight = fm.getAscent();
        final int x = bounds.x + (bounds.width - textWidth) / 2;
        final int y = bounds.y + (bounds.height + textHeight) / 2;
        graphics.drawString(message, x, y);

        return null;
    }

    public void activate(String msg, long durationMs)
    {
        this.message = msg;
        this.active = true;
        this.showUntilMillis = System.currentTimeMillis() + Math.max(0, durationMs);
    }
}


