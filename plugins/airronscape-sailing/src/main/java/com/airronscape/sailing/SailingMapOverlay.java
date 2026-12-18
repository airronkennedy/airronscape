package com.airronscape.sailing;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Point;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.worldmap.WorldMap;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;

public class SailingMapOverlay extends Overlay
{
	private static final Color SAFE_FILL = new Color(57, 217, 138, 36);
	private static final Color SAFE_BORDER = new Color(57, 217, 138, 170);
	private static final Color CAUTION_FILL = new Color(245, 184, 65, 48);
	private static final Color CAUTION_BORDER = new Color(245, 184, 65, 200);
	private static final Color AVOID_FILL = new Color(255, 86, 86, 58);
	private static final Color AVOID_BORDER = new Color(255, 96, 96, 220);

	private final Client client;
	private final SailingNavigatorPlugin plugin;
	private final SailingNavigatorConfig config;

	@Inject
	private SailingMapOverlay(Client client, SailingNavigatorPlugin plugin, SailingNavigatorConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setPriority(OverlayPriority.HIGH);
		setLayer(OverlayLayer.MANUAL);
		drawAfterInterface(InterfaceID.WORLDMAP);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Widget map = client.getWidget(InterfaceID.Worldmap.MAP_CONTAINER);
		WorldMap worldMap = client.getWorldMap();
		if (map == null || map.isHidden() || worldMap == null || worldMap.getWorldMapData() == null)
		{
			return null;
		}

		Rectangle clipBounds = map.getBounds();
		if (clipBounds == null || clipBounds.width <= 0 || clipBounds.height <= 0)
		{
			return null;
		}

		Shape originalClip = graphics.getClip();
		graphics.setClip(clipBounds);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		try
		{
			if (config.showMapHazardZones())
			{
				renderHazardZones(graphics);
			}

			if (config.showSalvageMarkers())
			{
				renderSalvageMarkers(graphics);
			}

			renderRoute(graphics);
			renderBanner(graphics, clipBounds);
		}
		finally
		{
			graphics.setClip(originalClip);
		}

		return null;
	}

	private void renderHazardZones(Graphics2D g)
	{
		int sailing = plugin.getSailingLevel();
		int combat = plugin.getCombatLevel();
		Font oldFont = g.getFont();
		g.setFont(new Font("SansSerif", Font.BOLD, 11));

		for (SailingData.HazardZone zone : SailingData.HAZARD_ZONES)
		{
			Point nw = worldPointToMapPoint(new WorldPoint(zone.minX, zone.maxY, 0));
			Point se = worldPointToMapPoint(new WorldPoint(zone.maxX, zone.minY, 0));
			if (nw == null || se == null)
			{
				continue;
			}

			int rx = Math.min(nw.getX(), se.getX());
			int ry = Math.min(nw.getY(), se.getY());
			int rw = Math.abs(se.getX() - nw.getX());
			int rh = Math.abs(se.getY() - nw.getY());
			if (rw < 8 || rh < 8)
			{
				continue;
			}

			SailingData.RiskLevel risk = zone.evaluateRisk(sailing, combat);
			Color fill = risk == SailingData.RiskLevel.AVOID ? AVOID_FILL
				: (risk == SailingData.RiskLevel.CAUTION ? CAUTION_FILL : SAFE_FILL);
			Color border = risk == SailingData.RiskLevel.AVOID ? AVOID_BORDER
				: (risk == SailingData.RiskLevel.CAUTION ? CAUTION_BORDER : SAFE_BORDER);

			g.setColor(fill);
			g.fillRect(rx, ry, rw, rh);

			Stroke oldStroke = g.getStroke();
			g.setColor(border);
			g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f));
			g.drawRect(rx, ry, rw, rh);
			g.setStroke(oldStroke);

			if (rw >= 60 && rh >= 24)
			{
				String tag = risk == SailingData.RiskLevel.AVOID ? "AVOID"
					: (risk == SailingData.RiskLevel.CAUTION ? "CAUTION" : "READY");
				String label = zone.name + " [" + tag + "]";
				FontMetrics fm = g.getFontMetrics();
				int lw = fm.stringWidth(label);
				int lx = rx + (rw - lw) / 2;
				int ly = ry + Math.min(18, rh / 2 + 4);

				g.setColor(new Color(11, 16, 32, 195));
				g.fillRoundRect(lx - 5, ly - 12, lw + 10, 16, 4, 4);
				g.setColor(border);
				g.drawString(label, lx, ly);
			}
		}

		g.setFont(oldFont);
	}

	private void renderSalvageMarkers(Graphics2D g)
	{
		int sailing = plugin.getSailingLevel();
		Font oldFont = g.getFont();
		g.setFont(new Font("SansSerif", Font.BOLD, 10));

		for (SailingData.SalvageTier tier : SailingData.SALVAGE_TIERS)
		{
			Point pt = worldPointToMapPoint(tier.sampleLocation);
			if (pt == null)
			{
				continue;
			}

			boolean unlocked = sailing >= tier.sailingLevel;
			Color fill = unlocked ? new Color(77, 163, 255, 220) : new Color(130, 145, 175, 180);

			int x = pt.getX();
			int y = pt.getY();
			g.setColor(new Color(11, 16, 32, 220));
			g.fillOval(x - 6, y - 6, 12, 12);
			g.setColor(fill);
			g.fillOval(x - 4, y - 4, 8, 8);

			String label = "Lv " + tier.sailingLevel + " " + tier.salvageName;
			FontMetrics fm = g.getFontMetrics();
			int lw = fm.stringWidth(label);
			g.setColor(new Color(11, 16, 32, 185));
			g.fillRoundRect(x + 8, y - 8, lw + 8, 15, 4, 4);
			g.setColor(unlocked ? new Color(220, 236, 255) : new Color(170, 182, 205));
			g.drawString(label, x + 12, y + 3);
		}

		g.setFont(oldFont);
	}

	private void renderRoute(Graphics2D g)
	{
		List<WorldPoint> waypoints = plugin.getWaypoints();
		if (waypoints.isEmpty())
		{
			return;
		}

		Color lineColor = config.routeLineColor();
		int activeIdx = plugin.getActiveWaypointIndex();

		// Draw dashed guide line from player/boat to active waypoint
		WorldPoint playerPos = plugin.getPlayerOverworldLocation();
		if (playerPos != null && activeIdx >= 0 && activeIdx < waypoints.size())
		{
			Point pPt = worldPointToMapPoint(playerPos);
			Point aPt = worldPointToMapPoint(waypoints.get(activeIdx));
			if (pPt != null && aPt != null)
			{
				Stroke oldStroke = g.getStroke();
				g.setColor(new Color(77, 163, 255, 210));
				g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{6f, 5f}, 0f));
				g.drawLine(pPt.getX(), pPt.getY(), aPt.getX(), aPt.getY());
				g.setStroke(oldStroke);
			}
		}

		// Draw connected route segments
		Stroke oldStroke = g.getStroke();
		for (int i = 0; i + 1 < waypoints.size(); i++)
		{
			Point a = worldPointToMapPoint(waypoints.get(i));
			Point b = worldPointToMapPoint(waypoints.get(i + 1));
			if (a == null || b == null)
			{
				continue;
			}

			// Dark outline for contrast over ocean blue
			g.setColor(new Color(11, 16, 32, 210));
			g.setStroke(new BasicStroke(5.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.drawLine(a.getX(), a.getY(), b.getX(), b.getY());

			g.setColor(i < activeIdx ? new Color(110, 130, 165, 190) : lineColor);
			g.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.drawLine(a.getX(), a.getY(), b.getX(), b.getY());
		}
		g.setStroke(oldStroke);

		// Draw numbered waypoint markers
		Font oldFont = g.getFont();
		g.setFont(new Font("SansSerif", Font.BOLD, 11));
		FontMetrics fm = g.getFontMetrics();

		for (int i = 0; i < waypoints.size(); i++)
		{
			Point pt = worldPointToMapPoint(waypoints.get(i));
			if (pt == null)
			{
				continue;
			}

			boolean isActive = (i == activeIdx);
			boolean isDone = (i < activeIdx);
			int r = isActive ? 11 : 9;

			g.setColor(new Color(11, 16, 32, 235));
			g.fillOval(pt.getX() - r - 2, pt.getY() - r - 2, (r + 2) * 2, (r + 2) * 2);

			g.setColor(isActive ? new Color(77, 163, 255) : (isDone ? new Color(95, 112, 145) : lineColor));
			g.fillOval(pt.getX() - r, pt.getY() - r, r * 2, r * 2);

			String num = String.valueOf(i + 1);
			int nw = fm.stringWidth(num);
			g.setColor(new Color(11, 16, 32));
			g.drawString(num, pt.getX() - nw / 2, pt.getY() + 4);
		}
		g.setFont(oldFont);
	}

	private void renderBanner(Graphics2D g, Rectangle bounds)
	{
		boolean drawMode = plugin.isDrawMode();
		List<WorldPoint> waypoints = plugin.getWaypoints();
		if (!drawMode && waypoints.isEmpty())
		{
			return;
		}

		String text;
		if (drawMode)
		{
			text = "AIRRONSCAPE DRAW MODE: Left-Click to add waypoint | Right-Click to undo (" + waypoints.size() + " pts, " + plugin.getTotalRouteDistance() + " tiles)";
		}
		else
		{
			text = "AIRRONSCAPE ROUTE: " + waypoints.size() + " waypoints (" + plugin.getTotalRouteDistance() + " tiles) | Shift+Click to add";
		}

		Font oldFont = g.getFont();
		g.setFont(new Font("SansSerif", Font.BOLD, 12));
		FontMetrics fm = g.getFontMetrics();
		int tw = fm.stringWidth(text);
		int bx = bounds.x + (bounds.width - tw) / 2 - 12;
		int by = bounds.y + 10;

		g.setColor(new Color(11, 16, 32, 225));
		g.fillRoundRect(bx, by, tw + 24, 24, 6, 6);
		g.setColor(drawMode ? new Color(232, 139, 58) : new Color(77, 163, 255));
		g.drawRoundRect(bx, by, tw + 24, 24, 6, 6);
		g.setColor(new Color(237, 242, 255));
		g.drawString(text, bx + 12, by + 16);
		g.setFont(oldFont);
	}

	public Point worldPointToMapPoint(WorldPoint worldPoint)
	{
		WorldMap worldMap = client.getWorldMap();
		Widget map = client.getWidget(InterfaceID.Worldmap.MAP_CONTAINER);
		if (worldMap == null || worldMap.getWorldMapData() == null || map == null)
		{
			return null;
		}
		if (!worldMap.getWorldMapData().surfaceContainsPosition(worldPoint.getX(), worldPoint.getY()))
		{
			return null;
		}

		float pixelsPerTile = worldMap.getWorldMapZoom();
		Rectangle worldMapRect = map.getBounds();

		int widthInTiles = (int) Math.ceil(worldMapRect.getWidth() / pixelsPerTile);
		int heightInTiles = (int) Math.ceil(worldMapRect.getHeight() / pixelsPerTile);

		Point worldMapPosition = worldMap.getWorldMapPosition();

		int yTileMax = worldMapPosition.getY() - heightInTiles / 2;
		int yTileOffset = (yTileMax - worldPoint.getY() - 1) * -1;
		int xTileOffset = worldPoint.getX() + widthInTiles / 2 - worldMapPosition.getX();

		int xGraphDiff = (int) (xTileOffset * pixelsPerTile);
		int yGraphDiff = (int) (yTileOffset * pixelsPerTile);

		yGraphDiff -= (int) (pixelsPerTile - Math.ceil(pixelsPerTile / 2));
		xGraphDiff += (int) (pixelsPerTile - Math.ceil(pixelsPerTile / 2));

		yGraphDiff = worldMapRect.height - yGraphDiff;
		yGraphDiff += (int) worldMapRect.getY();
		xGraphDiff += (int) worldMapRect.getX();

		return new Point(xGraphDiff, yGraphDiff);
	}

	public WorldPoint mapPointToWorldPoint(java.awt.Point screenPoint)
	{
		WorldMap worldMap = client.getWorldMap();
		Widget map = client.getWidget(InterfaceID.Worldmap.MAP_CONTAINER);
		if (worldMap == null || worldMap.getWorldMapData() == null || map == null || map.isHidden())
		{
			return null;
		}

		Rectangle worldMapRect = map.getBounds();
		if (worldMapRect == null || !worldMapRect.contains(screenPoint))
		{
			return null;
		}

		float pixelsPerTile = worldMap.getWorldMapZoom();
		if (pixelsPerTile <= 0f)
		{
			return null;
		}

		int widthInTiles = (int) Math.ceil(worldMapRect.getWidth() / pixelsPerTile);
		int heightInTiles = (int) Math.ceil(worldMapRect.getHeight() / pixelsPerTile);
		Point worldMapPosition = worldMap.getWorldMapPosition();

		double xGraphDiff = screenPoint.x - worldMapRect.getX();
		double yGraphDiff = worldMapRect.height - (screenPoint.y - worldMapRect.getY());

		double centerAdjust = pixelsPerTile - Math.ceil(pixelsPerTile / 2.0);
		double xTileOffset = (xGraphDiff - centerAdjust) / pixelsPerTile;
		double yTileOffset = (yGraphDiff + centerAdjust) / pixelsPerTile;

		int worldX = (int) Math.round(xTileOffset - widthInTiles / 2.0 + worldMapPosition.getX());
		int yTileMax = worldMapPosition.getY() - heightInTiles / 2;
		int worldY = (int) Math.round(yTileMax + yTileOffset - 1);

		if (!worldMap.getWorldMapData().surfaceContainsPosition(worldX, worldY))
		{
			return null;
		}

		return new WorldPoint(worldX, worldY, 0);
	}
}
