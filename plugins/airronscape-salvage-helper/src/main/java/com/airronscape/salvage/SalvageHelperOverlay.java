package com.airronscape.salvage;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

public class SalvageHelperOverlay extends WidgetItemOverlay
{
	private final SalvageHelperPlugin plugin;
	private final SalvageHelperConfig config;

	@Inject
	SalvageHelperOverlay(SalvageHelperPlugin plugin, SalvageHelperConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		showOnInventory();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		if (!plugin.isActive())
		{
			return;
		}

		SalvageHelperPlugin.Category category = plugin.classify(itemId);
		if (category == SalvageHelperPlugin.Category.NONE)
		{
			return;
		}

		Color base;
		switch (category)
		{
			case DROP:
				base = config.dropColor();
				break;
			case ALCH:
				base = config.alchColor();
				break;
			case GEMS_SEEDS:
				base = config.gemsSeedsColor();
				break;
			default:
				return;
		}
		if (base == null)
		{
			return;
		}

		int pct = Math.max(10, Math.min(100, config.opacity()));
		int alpha = (int) Math.round(pct * 255.0 / 100.0);
		Color fill = new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha);

		Rectangle bounds = widgetItem.getCanvasBounds();
		if (bounds == null)
		{
			return;
		}

		int x = bounds.x - 1;
		int y = bounds.y - 1;
		int w = bounds.width + 2;
		int h = bounds.height + 2;
		int arc = 8;

		graphics.setColor(fill);
		graphics.fillRoundRect(x, y, w, h, arc, arc);

		if (config.overlayStyle() == SalvageOverlayStyle.FILLED_BORDER)
		{
			int borderAlpha = Math.min(255, alpha + 100);
			graphics.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), borderAlpha));
			graphics.setStroke(new BasicStroke(1.5f));
			graphics.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
		}
	}
}
