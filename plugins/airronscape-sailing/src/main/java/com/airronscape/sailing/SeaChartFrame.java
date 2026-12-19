package com.airronscape.sailing;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import net.runelite.api.coords.WorldPoint;

/**
 * Dedicated interactive Sea Chart window. Lives entirely outside the game canvas,
 * so it never interferes with the in-game World Map.
 */
public class SeaChartFrame extends JFrame
{
	private static final Color BG_DEEP = new Color(11, 16, 32);
	private static final Color BG_BAR = new Color(18, 26, 48);
	private static final Color BORDER = new Color(40, 58, 98);
	private static final Color TEXT = new Color(237, 242, 255);
	private static final Color MUTED = new Color(150, 168, 205);
	private static final Color BLUE = new Color(77, 163, 255);
	private static final Color AMBER = new Color(232, 139, 58);
	private static final Color SAFE = new Color(57, 217, 138);
	private static final Color CAUTION = new Color(245, 184, 65);
	private static final Color AVOID = new Color(255, 96, 96);

	private static final Color[] TIER_COLORS = {
		new Color(196, 214, 236),
		new Color(120, 200, 255),
		new Color(80, 160, 255),
		new Color(120, 230, 170),
		new Color(245, 210, 90),
		new Color(240, 150, 70),
		new Color(210, 130, 240),
		new Color(255, 105, 140),
	};

	// Chart extents in OSRS world tiles.
	private static final int MIN_X = 900;
	private static final int MAX_X = 3700;
	private static final int MIN_Y = 2000;
	private static final int MAX_Y = 4350;

	private final SailingNavigatorPlugin plugin;
	private final ChartCanvas canvas = new ChartCanvas();
	private final JLabel statusLabel = new JLabel(" ");
	private final Timer refreshTimer;

	public SeaChartFrame(SailingNavigatorPlugin plugin)
	{
		super("Airronscape Sea Chart");
		this.plugin = plugin;
		setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
		setMinimumSize(new Dimension(720, 520));
		setSize(1100, 760);
		setLocationByPlatform(true);

		JPanel root = new JPanel(new BorderLayout());
		root.setBackground(BG_DEEP);
		root.add(buildToolbar(), BorderLayout.NORTH);
		root.add(canvas, BorderLayout.CENTER);

		statusLabel.setForeground(MUTED);
		statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
		statusLabel.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
		JPanel status = new JPanel(new BorderLayout());
		status.setBackground(BG_BAR);
		status.add(statusLabel, BorderLayout.WEST);
		root.add(status, BorderLayout.SOUTH);
		setContentPane(root);

		refreshTimer = new Timer(600, e -> {
			try
			{
				updateStatus();
				canvas.repaint();
			}
			catch (Throwable t)
				{
				SailingNavigatorPlugin.logSeaChart("Sea Chart refresh failed", t);
			}
		});
		addWindowListener(new java.awt.event.WindowAdapter()
		{
			@Override
			public void windowOpened(java.awt.event.WindowEvent e)
			{
				refreshTimer.start();
			}

			@Override
			public void windowClosing(java.awt.event.WindowEvent e)
			{
				refreshTimer.stop();
			}
		});
	}

	public void showChart()
	{
		if (!isVisible())
		{
			setLocationRelativeTo(null);
			setVisible(true);
			refreshTimer.start();
			SwingUtilities.invokeLater(() -> {
				try
				{
					canvas.centerOnBoatOrWorld();
				}
				catch (Throwable t)
				{
					SailingNavigatorPlugin.logSeaChart("Sea Chart centering failed", t);
				}
			});
		}
		if (getState() == java.awt.Frame.ICONIFIED)
		{
			setState(java.awt.Frame.NORMAL);
		}
		// Bring above the RuneLite window even if it is focused or on top.
		setAlwaysOnTop(true);
		toFront();
		requestFocus();
		SwingUtilities.invokeLater(() -> setAlwaysOnTop(false));
		repaint();
	}

	public void disposeChart()
	{
		refreshTimer.stop();
		dispose();
	}

	private JPanel buildToolbar()
	{
		JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
		bar.setBackground(BG_BAR);

		bar.add(toggle("Ports", true, v -> canvas.showPorts = v));
		bar.add(toggle("Salvage", true, v -> canvas.showSalvage = v));
		bar.add(toggle("Hazards", true, v -> canvas.showHazards = v));

		bar.add(button("Undo", () -> plugin.undoLastWaypoint()));
		bar.add(button("Clear Route", () -> plugin.clearRoute()));
		bar.add(button("Center on Boat", () -> canvas.centerOnBoatOrWorld()));
		bar.add(button("Save Route", () -> {
			if (plugin.getWaypoints().isEmpty())
			{
				JOptionPane.showMessageDialog(this, "Add at least one waypoint before saving.", "Airronscape Sea Chart", JOptionPane.INFORMATION_MESSAGE);
				return;
			}
			String name = JOptionPane.showInputDialog(this, "Route name:", "Save Sailing Route", JOptionPane.PLAIN_MESSAGE);
			if (name != null && !name.trim().isEmpty())
			{
				plugin.saveCurrentRoute(name.trim());
			}
		}));

		JLabel hint = new JLabel("   Left-click: add waypoint   Drag: pan   Wheel: zoom   Right-click: undo");
		hint.setForeground(MUTED);
		hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
		bar.add(hint);
		return bar;
	}

	private interface BoolSetter
	{
		void set(boolean value);
	}

	private JToggleButton toggle(String text, boolean selected, BoolSetter setter)
	{
		JToggleButton b = new JToggleButton(text, selected);
		b.setFocusPainted(false);
		b.setBackground(new Color(22, 33, 60));
		b.setForeground(TEXT);
		b.addActionListener(e -> {
			setter.set(b.isSelected());
			canvas.repaint();
		});
		return b;
	}

	private JButton button(String text, Runnable action)
	{
		JButton b = new JButton(text);
		b.setFocusPainted(false);
		b.setBackground(new Color(22, 33, 60));
		b.setForeground(TEXT);
		b.addActionListener(e -> {
			action.run();
			updateStatus();
			canvas.repaint();
		});
		return b;
	}

	private void updateStatus()
	{
		List<WorldPoint> route = plugin.getWaypoints();
		int sailing = plugin.getSailingLevel();
		int combat = plugin.getCombatLevel();
		StringBuilder sb = new StringBuilder();
		sb.append("Sailing ").append(sailing).append("  |  Combat ").append(combat);
		if (route.isEmpty())
		{
			sb.append("  |  No route. Left-click the chart to add waypoints.");
		}
		else
		{
			sb.append("  |  Route: ").append(route.size()).append(" waypoints, ")
				.append(plugin.getTotalRouteDistance()).append(" tiles, next WP ")
				.append(plugin.getActiveWaypointIndex() + 1);
			List<SailingData.HazardZone> warnings = SailingData.findRouteHazards(route, sailing, combat);
			if (warnings.isEmpty())
			{
				sb.append("  |  Route safety: clear for your levels");
			}
			else
			{
				sb.append("  |  Route safety: ");
				for (int i = 0; i < warnings.size(); i++)
				{
					if (i > 0)
					{
						sb.append("; ");
					}
					SailingData.HazardZone z = warnings.get(i);
					sb.append(z.evaluateRisk(sailing, combat) == SailingData.RiskLevel.AVOID ? "AVOID " : "CAUTION ")
						.append(z.name);
				}
			}
		}
		WorldPoint boat = plugin.getPlayerOverworldLocation();
		if (boat != null)
		{
			sb.append("  |  Boat (").append(boat.getX()).append(", ").append(boat.getY()).append(")");
		}
		statusLabel.setText(sb.toString());
	}

	private final class ChartCanvas extends JPanel
	{
		private double scale = 0.32; // pixels per tile
		private double offsetX = 0;
		private double offsetY = 0;
		private boolean viewInitialized = false;

		private boolean showPorts = true;
		private boolean showSalvage = true;
		private boolean showHazards = true;

		private Point pressPoint;
		private Point lastDrag;
		private boolean dragged;
		private Point hoverPoint;

		ChartCanvas()
		{
			setBackground(BG_DEEP);
			MouseAdapter mouse = new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					pressPoint = e.getPoint();
					lastDrag = e.getPoint();
					dragged = false;
				}

				@Override
				public void mouseDragged(MouseEvent e)
				{
					if (pressPoint == null)
					{
						return;
					}
					if (Math.abs(e.getX() - pressPoint.x) > 4 || Math.abs(e.getY() - pressPoint.y) > 4)
					{
						dragged = true;
					}
					if (dragged && lastDrag != null)
					{
						offsetX += e.getX() - lastDrag.x;
						offsetY += e.getY() - lastDrag.y;
					}
					lastDrag = e.getPoint();
					repaint();
				}

				@Override
				public void mouseReleased(MouseEvent e)
				{
					if (pressPoint == null)
					{
						return;
					}
					boolean wasDrag = dragged;
					pressPoint = null;
					if (wasDrag)
					{
						return;
					}
					if (SwingUtilities.isLeftMouseButton(e))
					{
						plugin.addWaypoint(screenToWorld(e.getPoint()));
					}
					else if (SwingUtilities.isRightMouseButton(e))
					{
						plugin.undoLastWaypoint();
					}
					updateStatus();
					repaint();
				}

				@Override
				public void mouseMoved(MouseEvent e)
				{
					hoverPoint = e.getPoint();
					repaint();
				}

				@Override
				public void mouseWheelMoved(MouseWheelEvent e)
				{
					double factor = e.getPreciseWheelRotation() < 0 ? 1.15 : 1 / 1.15;
					double newScale = Math.max(0.08, Math.min(4.0, scale * factor));
					double wx = (e.getX() - offsetX) / scale;
					double wy = (e.getY() - offsetY) / scale;
					scale = newScale;
					offsetX = e.getX() - wx * scale;
					offsetY = e.getY() - wy * scale;
					repaint();
				}
			};
			addMouseListener(mouse);
			addMouseMotionListener(mouse);
			addMouseWheelListener(mouse);
		}

		void centerOnBoatOrWorld()
		{
			WorldPoint boat = plugin.getPlayerOverworldLocation();
			double cx = boat != null ? boat.getX() : (MIN_X + MAX_X) / 2.0;
			double cy = boat != null ? boat.getY() : (MIN_Y + MAX_Y) / 2.0;
			if (boat == null)
			{
				scale = Math.min(getWidth() / (double) (MAX_X - MIN_X), getHeight() / (double) (MAX_Y - MIN_Y)) * 0.95;
				if (scale <= 0)
				{
					scale = 0.3;
				}
			}
			offsetX = getWidth() / 2.0 - (cx - MIN_X) * scale;
			offsetY = getHeight() / 2.0 + (cy - MIN_Y) * scale;
			viewInitialized = true;
			repaint();
		}

		private int sx(double worldX)
		{
			return (int) Math.round(offsetX + (worldX - MIN_X) * scale);
		}

		private int sy(double worldY)
		{
			return (int) Math.round(offsetY - (worldY - MIN_Y) * scale);
		}

		private WorldPoint screenToWorld(Point p)
		{
			int wx = (int) Math.round(MIN_X + (p.x - offsetX) / scale);
			int wy = (int) Math.round(MIN_Y - (p.y - offsetY) / scale);
			return new WorldPoint(wx, wy, 0);
		}

		@Override
		protected void paintComponent(Graphics g0)
		{
			super.paintComponent(g0);
			Graphics2D g = null;
			try
			{
			if (!viewInitialized && getWidth() > 0)
			{
				centerOnBoatOrWorld();
			}
			g = (Graphics2D) g0.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

			drawOcean(g);
			if (showHazards)
			{
				drawHazards(g);
			}
			if (showSalvage)
			{
				drawSalvage(g);
			}
			if (showPorts)
			{
				drawPorts(g);
			}
			drawRoute(g);
			drawBoat(g);
				drawHover(g);
			}
			catch (Throwable t)
			{
				SailingNavigatorPlugin.logSeaChart("Sea Chart paint failed", t);
				if (g == null)
				{
					g = (Graphics2D) g0.create();
				}
				g.setColor(new Color(255, 120, 120));
				g.drawString("Sea Chart drawing error: " + t + " (see .runelite/logs/airronscape-loader.log)", 12, getHeight() - 12);
			}
			finally
			{
				if (g != null)
				{
					g.dispose();
				}
			}
		}

		private void drawOcean(Graphics2D g)
		{
			g.setColor(new Color(9, 24, 48));
			g.fillRect(sx(MIN_X), sy(MAX_Y), (int) ((MAX_X - MIN_X) * scale), (int) ((MAX_Y - MIN_Y) * scale));

			int step = scale < 0.2 ? 400 : (scale < 0.6 ? 200 : 100);
			g.setFont(new Font("SansSerif", Font.PLAIN, 10));
			for (int x = (MIN_X / step) * step; x <= MAX_X; x += step)
			{
				g.setColor(new Color(40, 70, 115, 120));
				g.drawLine(sx(x), sy(MIN_Y), sx(x), sy(MAX_Y));
				g.setColor(new Color(120, 150, 200));
				g.drawString(String.valueOf(x), sx(x) + 3, sy(MIN_Y) - 4);
			}
			for (int y = (MIN_Y / step) * step; y <= MAX_Y; y += step)
			{
				g.setColor(new Color(40, 70, 115, 120));
				g.drawLine(sx(MIN_X), sy(y), sx(MAX_X), sy(y));
				g.setColor(new Color(120, 150, 200));
				g.drawString(String.valueOf(y), sx(MIN_X) + 3, sy(y) - 3);
			}
			g.setColor(BORDER);
			g.drawRect(sx(MIN_X), sy(MAX_Y), (int) ((MAX_X - MIN_X) * scale), (int) ((MAX_Y - MIN_Y) * scale));
		}

		private void drawHazards(Graphics2D g)
		{
			int sailing = plugin.getSailingLevel();
			int combat = plugin.getCombatLevel();
			g.setFont(new Font("SansSerif", Font.BOLD, 11));
			for (SailingData.HazardZone z : SailingData.HAZARD_ZONES)
			{
				SailingData.RiskLevel risk = z.evaluateRisk(sailing, combat);
				Color c = risk == SailingData.RiskLevel.AVOID ? AVOID : (risk == SailingData.RiskLevel.CAUTION ? CAUTION : SAFE);
				int x = sx(z.minX);
				int y = sy(z.maxY);
				int w = (int) ((z.maxX - z.minX) * scale);
				int h = (int) ((z.maxY - z.minY) * scale);
				g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 45));
				g.fillRect(x, y, w, h);
				g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 210));
				g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 4f}, 0f));
				g.drawRect(x, y, w, h);
				g.setStroke(new BasicStroke(1f));
				if (w > 70)
				{
					String tag = risk == SailingData.RiskLevel.AVOID ? "AVOID" : (risk == SailingData.RiskLevel.CAUTION ? "CAUTION" : "READY");
					label(g, z.name + " [" + tag + "]", x + 4, y + 14, c);
				}
			}
		}

		private void drawSalvage(Graphics2D g)
		{
			int sailing = plugin.getSailingLevel();
			List<SailingData.SalvageTier> tiers = SailingData.SALVAGE_TIERS;
			for (SeaChartData.WreckSpot s : SeaChartData.WRECKS)
			{
				SailingData.SalvageTier tier = tiers.get(Math.min(s.tierIndex, tiers.size() - 1));
				Color c = TIER_COLORS[Math.min(s.tierIndex, TIER_COLORS.length - 1)];
				boolean unlocked = sailing >= tier.sailingLevel;
				int x = sx(s.x);
				int y = sy(s.y);
				g.setColor(new Color(5, 10, 22));
				g.fillOval(x - 5, y - 5, 10, 10);
				g.setColor(unlocked ? c : new Color(c.getRed(), c.getGreen(), c.getBlue(), 110));
				g.fillOval(x - 4, y - 4, 8, 8);
			}
			// One label per tier cluster: label the first spot of each tier group region by drawing at each tier's sample location.
			g.setFont(new Font("SansSerif", Font.BOLD, 10));
			if (scale >= 0.25)
			{
				for (int t = 0; t < tiers.size(); t++)
				{
					SailingData.SalvageTier tier = tiers.get(t);
					java.util.Set<String> seen = new java.util.HashSet<>();
					for (SeaChartData.WreckSpot s : SeaChartData.WRECKS)
					{
						if (s.tierIndex != t)
						{
							continue;
						}
						String cell = (s.x / 250) + ":" + (s.y / 250);
						if (seen.add(cell))
						{
							label(g, "Lv " + tier.sailingLevel + " " + tier.salvageName, sx(s.x) + 6, sy(s.y) - 6,
								TIER_COLORS[Math.min(t, TIER_COLORS.length - 1)]);
						}
					}
				}
			}
		}

		private void drawPorts(Graphics2D g)
		{
			g.setFont(new Font("SansSerif", Font.PLAIN, 10));
			for (SeaChartData.Port p : SeaChartData.PORTS)
			{
				int x = sx(p.x);
				int y = sy(p.y);
				g.setColor(new Color(5, 10, 22));
				g.fillRect(x - 5, y - 5, 10, 10);
				g.setColor(new Color(255, 255, 255));
				g.fillRect(x - 3, y - 3, 6, 6);
				if (scale >= 0.22)
				{
					g.setColor(new Color(225, 232, 248));
					g.drawString(p.name, x + 6, y + 4);
				}
			}
		}

		private void drawRoute(Graphics2D g)
		{
			List<WorldPoint> route = plugin.getWaypoints();
			if (route.isEmpty())
			{
				return;
			}
			int active = plugin.getActiveWaypointIndex();
			WorldPoint boat = plugin.getPlayerOverworldLocation();
			if (boat != null && active < route.size())
			{
				WorldPoint t = route.get(active);
				g.setColor(new Color(77, 163, 255, 210));
				g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{6f, 5f}, 0f));
				g.drawLine(sx(boat.getX()), sy(boat.getY()), sx(t.getX()), sy(t.getY()));
			}
			for (int i = 0; i + 1 < route.size(); i++)
			{
				WorldPoint a = route.get(i);
				WorldPoint b = route.get(i + 1);
				g.setColor(new Color(232, 139, 58, 60));
				g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.drawLine(sx(a.getX()), sy(a.getY()), sx(b.getX()), sy(b.getY()));
				g.setColor(i < active ? new Color(110, 130, 165) : AMBER);
				g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.drawLine(sx(a.getX()), sy(a.getY()), sx(b.getX()), sy(b.getY()));
			}
			g.setStroke(new BasicStroke(1f));
			g.setFont(new Font("SansSerif", Font.BOLD, 11));
			for (int i = 0; i < route.size(); i++)
			{
				WorldPoint p = route.get(i);
				int x = sx(p.getX());
				int y = sy(p.getY());
				int r = i == active ? 11 : 9;
				g.setColor(new Color(5, 10, 22));
				g.fillOval(x - r - 2, y - r - 2, (r + 2) * 2, (r + 2) * 2);
				g.setColor(i == active ? BLUE : (i < active ? new Color(95, 112, 145) : AMBER));
				g.fillOval(x - r, y - r, r * 2, r * 2);
				String n = String.valueOf(i + 1);
				FontMetrics fm = g.getFontMetrics();
				g.setColor(new Color(5, 10, 22));
				g.drawString(n, x - fm.stringWidth(n) / 2, y + 4);
			}
		}

		private void drawBoat(Graphics2D g)
		{
			WorldPoint boat = plugin.getPlayerOverworldLocation();
			if (boat == null)
			{
				return;
			}
			int x = sx(boat.getX());
			int y = sy(boat.getY());
			g.setColor(new Color(77, 163, 255, 70));
			g.fillOval(x - 14, y - 14, 28, 28);
			g.setColor(Color.WHITE);
			g.fillOval(x - 6, y - 6, 12, 12);
			g.setColor(BLUE);
			g.setStroke(new BasicStroke(2.5f));
			g.drawOval(x - 9, y - 9, 18, 18);
			g.setStroke(new BasicStroke(1f));
			g.setFont(new Font("SansSerif", Font.BOLD, 11));
			label(g, "You", x + 12, y - 8, Color.WHITE);
		}

		private void drawHover(Graphics2D g)
		{
			if (hoverPoint == null)
			{
				return;
			}
			WorldPoint wp = screenToWorld(hoverPoint);
			String text = "(" + wp.getX() + ", " + wp.getY() + ")";
			g.setFont(new Font("SansSerif", Font.PLAIN, 11));
			FontMetrics fm = g.getFontMetrics();
			int w = fm.stringWidth(text) + 10;
			int x = getWidth() - w - 8;
			int y = getHeight() - 8;
			g.setColor(new Color(5, 10, 22, 210));
			g.fillRoundRect(x, y - 16, w, 18, 4, 4);
			g.setColor(TEXT);
			g.drawString(text, x + 5, y - 3);
		}

		private void label(Graphics2D g, String text, int x, int y, Color color)
		{
			FontMetrics fm = g.getFontMetrics();
			int w = fm.stringWidth(text);
			g.setColor(new Color(5, 10, 22, 190));
			g.fillRoundRect(x - 3, y - fm.getAscent(), w + 6, fm.getHeight() + 1, 4, 4);
			g.setColor(color);
			g.drawString(text, x, y);
		}
	}
}
