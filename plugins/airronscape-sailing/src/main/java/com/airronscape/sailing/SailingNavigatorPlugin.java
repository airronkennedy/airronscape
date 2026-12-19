package com.airronscape.sailing;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Provides;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Airronscape Sailing Navigator",
	description = "Draw custom Sailing routes on the World Map with a camera-aware directional compass arrow, sea hazard warnings, and salvage guide.",
	tags = {"airronscape", "sailing", "navigation", "map", "salvage", "hazards", "compass"}
)
public class SailingNavigatorPlugin extends Plugin
{
	private static final Type ROUTES_TYPE = new TypeToken<LinkedHashMap<String, List<int[]>>>()
	{
	}.getType();

	@Inject
	private Client client;

	@Inject
	private SailingNavigatorConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private MouseManager mouseManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private Gson gson;

	@Inject
	private SailingMapOverlay mapOverlay;

	@Inject
	private SailingArrowOverlay arrowOverlay;

	private final List<WorldPoint> waypoints = new CopyOnWriteArrayList<>();

	@Getter
	private volatile int activeWaypointIndex = 0;

	@Getter
	private volatile boolean drawMode = false;

	private SailingPanel panel;
	private NavigationButton navButton;
	private SeaChartFrame seaChartFrame;

	// Snapshots updated on the client thread (GameTick) so Swing windows and panels
	// never call Client methods such as getLocalPlayer() from the EDT.
	private volatile WorldPoint cachedOverworldLocation;
	private volatile int cachedSailingLevel = 1;
	private volatile int cachedCombatLevel = 3;

	private static final int CLICK_DRAG_TOLERANCE_PX = 5;

	private static final int[] MAP_UI_WIDGETS = {
		InterfaceID.Worldmap.CLOSE,
		InterfaceID.Worldmap.SEARCH,
		InterfaceID.Worldmap.ZOOM_IN,
		InterfaceID.Worldmap.ZOOM_OUT,
		InterfaceID.Worldmap.OVERVIEW_TOGGLE,
		InterfaceID.Worldmap.KEY_TOGGLE,
		InterfaceID.Worldmap.OVERVIEW_CONTAINER,
		InterfaceID.Worldmap.KEY_CONTAINER,
		InterfaceID.Worldmap.MAPLIST_CONTAINER,
		InterfaceID.Worldmap.MAPLIST_DISPLAY,
		InterfaceID.Worldmap.BOTTOM,
		InterfaceID.Worldmap.TOGGLES,
	};

	private java.awt.Point pressPoint;
	private boolean pressWasDrawGesture;

	private final MouseAdapter worldMapMouseListener = new MouseAdapter()
	{
		@Override
		public MouseEvent mousePressed(MouseEvent e)
		{
			// Never consume here: the World Map needs mousePressed to start drag-panning.
			try
			{
				pressPoint = e.getPoint();
				pressWasDrawGesture = isWorldMapOpen()
					&& (drawMode || (config != null && config.shiftClickDraw() && e.isShiftDown()))
					&& isInsideMapView(e.getPoint());
			}
			catch (Throwable t)
			{
				pressWasDrawGesture = false;
				log.debug("Airronscape sailing mousePressed check failed", t);
			}
			return e;
		}

		@Override
		public MouseEvent mouseDragged(MouseEvent e)
		{
			// Never consume drags so panning always works, even in Draw Mode.
			return e;
		}

		@Override
		public MouseEvent mouseReleased(MouseEvent e)
		{
			try
			{
				if (!pressWasDrawGesture || pressPoint == null)
				{
					return e;
				}
				pressWasDrawGesture = false;

				if (!isWorldMapOpen())
				{
					return e;
				}

				// Only treat it as a waypoint click if the mouse barely moved (not a pan drag).
				int moved = Math.max(Math.abs(e.getX() - pressPoint.x), Math.abs(e.getY() - pressPoint.y));
				if (moved > CLICK_DRAG_TOLERANCE_PX)
				{
					return e;
				}

				if (!isInsideMapView(e.getPoint()))
				{
					return e;
				}

				WorldPoint clicked = mapOverlay.mapPointToWorldPoint(e.getPoint());
				if (clicked == null)
				{
					return e;
				}

				if (SwingUtilities.isLeftMouseButton(e))
				{
					addWaypoint(clicked);
				}
				else if (SwingUtilities.isRightMouseButton(e) && !waypoints.isEmpty())
				{
					undoLastWaypoint();
				}
			}
			catch (Throwable t)
			{
				log.debug("Airronscape sailing mouseReleased check failed", t);
			}
			// Never consume: let the World Map finish its own click/drag handling normally.
			return e;
		}
	};

	private boolean isInsideMapView(java.awt.Point point)
	{
		Widget map = client.getWidget(InterfaceID.Worldmap.MAP_CONTAINER);
		if (map == null || map.isHidden())
		{
			return false;
		}
		java.awt.Rectangle bounds = map.getBounds();
		if (bounds == null || !bounds.contains(point))
		{
			return false;
		}

		for (int id : MAP_UI_WIDGETS)
		{
			Widget ui = client.getWidget(id);
			if (ui == null || ui.isHidden())
			{
				continue;
			}
			java.awt.Rectangle r = ui.getBounds();
			if (r != null && r.width > 0 && r.height > 0 && r.contains(point))
			{
				return false;
			}
		}
		return true;
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(mapOverlay);
		overlayManager.add(arrowOverlay);
		mouseManager.registerMouseListener(worldMapMouseListener);

		panel = new SailingPanel(this);
		navButton = NavigationButton.builder()
			.tooltip("Airronscape Sailing Navigator")
			.icon(createCompassIcon())
			.priority(6)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		log.info("Airronscape Sailing Navigator started");
	}

	@Override
	protected void shutDown()
	{
		drawMode = false;
		overlayManager.remove(mapOverlay);
		overlayManager.remove(arrowOverlay);
		mouseManager.unregisterMouseListener(worldMapMouseListener);

		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButton = null;
		}
		panel = null;
		if (seaChartFrame != null)
		{
			SwingUtilities.invokeLater(() -> {
				if (seaChartFrame != null)
				{
					seaChartFrame.disposeChart();
					seaChartFrame = null;
				}
			});
		}
		log.info("Airronscape Sailing Navigator stopped");
	}

	@Provides
	SailingNavigatorConfig provideConfig(ConfigManager cm)
	{
		return cm.getConfig(SailingNavigatorConfig.class);
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		refreshClientSnapshots();

		if (waypoints.isEmpty())
		{
			return;
		}

		WorldPoint target = getActiveWaypoint();
		WorldPoint pos = getPlayerOverworldLocation();
		if (target == null || pos == null)
		{
			return;
		}

		int dist = (int) Math.round(Math.hypot(target.getX() - pos.getX(), target.getY() - pos.getY()));
		if (dist <= config.arrivalRadius() && activeWaypointIndex + 1 < waypoints.size())
		{
			activeWaypointIndex++;
			notifyPanel();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() == Skill.SAILING)
		{
			notifyPanel();
		}
	}

	public List<WorldPoint> getWaypoints()
	{
		return Collections.unmodifiableList(waypoints);
	}

	public WorldPoint getActiveWaypoint()
	{
		if (waypoints.isEmpty())
		{
			return null;
		}
		int idx = Math.max(0, Math.min(activeWaypointIndex, waypoints.size() - 1));
		return waypoints.get(idx);
	}

	public void openSeaChart()
	{
		SwingUtilities.invokeLater(() -> {
			try
			{
				if (seaChartFrame == null || !seaChartFrame.isDisplayable())
				{
					seaChartFrame = new SeaChartFrame(this);
				}
				seaChartFrame.showChart();
				logSeaChart("Sea Chart opened.");
			}
			catch (Throwable t)
			{
				log.warn("Could not open the Airronscape Sea Chart", t);
				logSeaChart("Could not open the Sea Chart: " + t);
				try
				{
					javax.swing.JOptionPane.showMessageDialog(null,
						"The Airronscape Sea Chart could not open: " + t + "\nDetails were written to .runelite/logs/airronscape-loader.log",
						"Airronscape Sailing Navigator", javax.swing.JOptionPane.ERROR_MESSAGE);
				}
				catch (Throwable ignored)
				{
				}
			}
		});
	}

	static void logSeaChart(String message)
	{
		try
		{
			java.io.File logs = new java.io.File(new java.io.File(System.getProperty("user.home", "."), ".runelite"), "logs");
			logs.mkdirs();
			try (java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.FileWriter(new java.io.File(logs, "airronscape-loader.log"), true)))
			{
				pw.println(java.time.Instant.now() + " [SAILING] " + message);
			}
		}
		catch (Throwable ignored)
		{
		}
	}

	static void logSeaChart(String message, Throwable t)
	{
		java.io.StringWriter sw = new java.io.StringWriter();
		t.printStackTrace(new java.io.PrintWriter(sw));
		logSeaChart(message + ": " + sw);
	}

	public void toggleDrawMode()
	{
		drawMode = !drawMode;
		notifyPanel();
	}

	public void addWaypoint(WorldPoint wp)
	{
		waypoints.add(wp);
		if (waypoints.size() == 1)
		{
			activeWaypointIndex = 0;
		}
		notifyPanel();
	}

	public void undoLastWaypoint()
	{
		if (!waypoints.isEmpty())
		{
			waypoints.remove(waypoints.size() - 1);
			if (activeWaypointIndex >= waypoints.size())
			{
				activeWaypointIndex = Math.max(0, waypoints.size() - 1);
			}
			notifyPanel();
		}
	}

	public void clearRoute()
	{
		waypoints.clear();
		activeWaypointIndex = 0;
		notifyPanel();
	}

	public void stepWaypoint(int delta)
	{
		if (waypoints.isEmpty())
		{
			return;
		}
		activeWaypointIndex = Math.max(0, Math.min(waypoints.size() - 1, activeWaypointIndex + delta));
		notifyPanel();
	}

	public void resetWaypointProgress()
	{
		activeWaypointIndex = 0;
		notifyPanel();
	}

	public int getTotalRouteDistance()
	{
		int total = 0;
		for (int i = 0; i + 1 < waypoints.size(); i++)
		{
			WorldPoint a = waypoints.get(i);
			WorldPoint b = waypoints.get(i + 1);
			total += (int) Math.round(Math.hypot(b.getX() - a.getX(), b.getY() - a.getY()));
		}
		return total;
	}

	private void refreshClientSnapshots()
	{
		try
		{
			cachedOverworldLocation = computePlayerOverworldLocation();
		}
		catch (Throwable t)
		{
			log.debug("Could not snapshot player location", t);
		}
		try
		{
			cachedSailingLevel = computeSailingLevel();
			cachedCombatLevel = computeCombatLevel();
		}
		catch (Throwable t)
		{
			log.debug("Could not snapshot levels", t);
		}
	}

	/** Safe to call from any thread: returns the last GameTick snapshot. */
	public WorldPoint getPlayerOverworldLocation()
	{
		return cachedOverworldLocation;
	}

	/** Safe to call from any thread: returns the last GameTick snapshot. */
	public int getSailingLevel()
	{
		return cachedSailingLevel;
	}

	/** Safe to call from any thread: returns the last GameTick snapshot. */
	public int getCombatLevel()
	{
		return cachedCombatLevel;
	}

	private WorldPoint computePlayerOverworldLocation()
	{
		Player local = client.getLocalPlayer();
		if (local == null)
		{
			return null;
		}

		// When aboard a Sailing boat, the player is in a sub-WorldView; resolve the boat's WorldEntity in the top-level world.
		WorldView wv = local.getWorldView();
		if (wv != null && !wv.isTopLevel())
		{
			WorldView top = client.getTopLevelWorldView();
			if (top != null)
			{
				WorldEntity we = top.worldEntities().byIndex(wv.getId());
				if (we != null)
				{
					LocalPoint lp = we.getLocalLocation();
					if (lp != null)
					{
						return WorldPoint.fromLocal(top, lp.getX(), lp.getY(), top.getPlane());
					}
				}
			}
		}

		return local.getWorldLocation();
	}

	private int computeSailingLevel()
	{
		try
		{
			return Math.max(1, client.getRealSkillLevel(Skill.SAILING));
		}
		catch (Exception ex)
		{
			return 1;
		}
	}

	private int computeCombatLevel()
	{
		Player local = client.getLocalPlayer();
		if (local != null && local.getCombatLevel() > 0)
		{
			return local.getCombatLevel();
		}
		return 3;
	}

	public Map<String, List<WorldPoint>> getSavedRoutes()
	{
		String raw = configManager.getConfiguration(SailingNavigatorConfig.GROUP, SailingNavigatorConfig.SAVED_ROUTES_KEY);
		Map<String, List<WorldPoint>> result = new LinkedHashMap<>();
		if (raw == null || raw.trim().isEmpty())
		{
			return result;
		}

		try
		{
			Map<String, List<int[]>> parsed = gson.fromJson(raw, ROUTES_TYPE);
			if (parsed != null)
			{
				for (Map.Entry<String, List<int[]>> entry : parsed.entrySet())
				{
					List<WorldPoint> pts = new ArrayList<>();
					if (entry.getValue() != null)
					{
						for (int[] xy : entry.getValue())
						{
							if (xy != null && xy.length >= 2)
							{
								pts.add(new WorldPoint(xy[0], xy[1], 0));
							}
						}
					}
					result.put(entry.getKey(), pts);
				}
			}
		}
		catch (Exception ex)
		{
			log.warn("Could not parse saved sailing routes", ex);
		}
		return result;
	}

	public void saveCurrentRoute(String name)
	{
		Map<String, List<WorldPoint>> all = getSavedRoutes();
		all.put(name, new ArrayList<>(waypoints));
		persistSavedRoutes(all);
		notifyPanel();
	}

	public void loadSavedRoute(String name)
	{
		Map<String, List<WorldPoint>> all = getSavedRoutes();
		List<WorldPoint> loaded = all.get(name);
		if (loaded != null)
		{
			waypoints.clear();
			waypoints.addAll(loaded);
			activeWaypointIndex = 0;
			notifyPanel();
		}
	}

	public void deleteSavedRoute(String name)
	{
		Map<String, List<WorldPoint>> all = getSavedRoutes();
		if (all.remove(name) != null)
		{
			persistSavedRoutes(all);
			notifyPanel();
		}
	}

	private void persistSavedRoutes(Map<String, List<WorldPoint>> routes)
	{
		Map<String, List<int[]>> compact = new LinkedHashMap<>();
		for (Map.Entry<String, List<WorldPoint>> e : routes.entrySet())
		{
			List<int[]> coords = new ArrayList<>();
			for (WorldPoint wp : e.getValue())
			{
				coords.add(new int[]{wp.getX(), wp.getY()});
			}
			compact.put(e.getKey(), coords);
		}
		configManager.setConfiguration(SailingNavigatorConfig.GROUP, SailingNavigatorConfig.SAVED_ROUTES_KEY, gson.toJson(compact));
	}

	private boolean isWorldMapOpen()
	{
		Widget map = client.getWidget(InterfaceID.Worldmap.MAP_CONTAINER);
		return map != null && !map.isHidden();
	}

	private void notifyPanel()
	{
		if (panel != null)
		{
			panel.refreshAll();
		}
	}

	private static BufferedImage createCompassIcon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		g.setColor(new Color(14, 22, 42));
		g.fillOval(1, 1, 14, 14);
		g.setColor(new Color(77, 163, 255));
		g.setStroke(new BasicStroke(1.3f));
		g.drawOval(1, 1, 14, 14);

		// North needle (amber)
		Polygon north = new Polygon(new int[]{8, 11, 8, 5}, new int[]{2, 8, 7, 8}, 4);
		g.setColor(new Color(232, 139, 58));
		g.fillPolygon(north);

		// South needle (light blue)
		Polygon south = new Polygon(new int[]{8, 11, 8, 5}, new int[]{14, 8, 9, 8}, 4);
		g.setColor(new Color(180, 212, 255));
		g.fillPolygon(south);

		g.dispose();
		return img;
	}
}
