package com.airronscape.sailing;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;

public class SailingPanel extends PluginPanel
{
	private static final Color BG_DEEP = new Color(16, 21, 34);
	private static final Color BG_CARD = new Color(24, 32, 52);
	private static final Color BORDER_SUBTLE = new Color(46, 62, 98);
	private static final Color TEXT_PRIMARY = new Color(236, 241, 252);
	private static final Color TEXT_MUTED = new Color(152, 168, 202);
	private static final Color ACCENT_BLUE = new Color(77, 163, 255);
	private static final Color ACCENT_AMBER = new Color(232, 139, 58);
	private static final Color COLOR_SAFE = new Color(57, 217, 138);
	private static final Color COLOR_CAUTION = new Color(245, 184, 65);
	private static final Color COLOR_AVOID = new Color(255, 96, 96);

	private final SailingNavigatorPlugin plugin;

	private final JLabel levelBadge = new JLabel("Sailing: --  |  Combat: --");
	private final JButton drawModeBtn = new JButton("Draw Mode: OFF");
	private final JLabel routeSummaryLabel = new JLabel("No route drawn. Open World Map to draw.");
	private final JPanel waypointsListPanel = new JPanel();
	private final JPanel routeWarningsPanel = new JPanel();
	private final JComboBox<String> savedRoutesCombo = new JComboBox<>();

	private final JTextField salvageFilterField = new JTextField();
	private final JPanel salvageListPanel = new JPanel();

	private final JTextField hazardFilterField = new JTextField();
	private final JPanel hazardListPanel = new JPanel();

	public SailingPanel(SailingNavigatorPlugin plugin)
	{
		super(false);
		this.plugin = plugin;

		setLayout(new BorderLayout());
		setBackground(BG_DEEP);

		// Top header
		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
		header.setBackground(BG_DEEP);
		header.setBorder(new EmptyBorder(10, 10, 8, 10));

		JLabel title = new JLabel("AIRRONSCAPE SAILING");
		title.setFont(new Font("SansSerif", Font.BOLD, 14));
		title.setForeground(ACCENT_BLUE);
		title.setAlignmentX(Component.LEFT_ALIGNMENT);

		levelBadge.setFont(new Font("SansSerif", Font.PLAIN, 11));
		levelBadge.setForeground(TEXT_MUTED);
		levelBadge.setAlignmentX(Component.LEFT_ALIGNMENT);

		JButton seaChartBtn = new JButton("Open Sea Chart");
		seaChartBtn.setBackground(ACCENT_AMBER);
		seaChartBtn.setForeground(new Color(11, 16, 32));
		seaChartBtn.setFocusPainted(false);
		seaChartBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
		seaChartBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
		seaChartBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
		seaChartBtn.addActionListener(e -> plugin.openSeaChart());

		header.add(seaChartBtn);
		header.add(Box.createVerticalStrut(8));
		header.add(title);
		header.add(Box.createVerticalStrut(3));
		header.add(levelBadge);
		add(header, BorderLayout.NORTH);

		JTabbedPane tabs = new JTabbedPane();
		tabs.setBackground(BG_DEEP);
		tabs.setForeground(TEXT_PRIMARY);
		tabs.addTab("Route", buildRouteTab());
		tabs.addTab("Salvage", buildSalvageTab());
		tabs.addTab("Hazards", buildHazardsTab());
		add(tabs, BorderLayout.CENTER);

		refreshAll();
	}

	private JPanel buildRouteTab()
	{
		JPanel root = new JPanel();
		root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
		root.setBackground(BG_DEEP);
		root.setBorder(new EmptyBorder(8, 8, 8, 8));

		// Draw Mode button
		styleButton(drawModeBtn, ACCENT_BLUE, new Color(11, 16, 32));
		drawModeBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
		drawModeBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
		drawModeBtn.addActionListener(e -> plugin.toggleDrawMode());
		root.add(drawModeBtn);
		root.add(Box.createVerticalStrut(6));

		// Undo / Clear row
		JPanel editRow = new JPanel(new GridLayout(1, 2, 6, 0));
		editRow.setBackground(BG_DEEP);
		editRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		editRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

		JButton undoBtn = new JButton("Undo Last");
		styleButton(undoBtn, BG_CARD, TEXT_PRIMARY);
		undoBtn.addActionListener(e -> plugin.undoLastWaypoint());

		JButton clearBtn = new JButton("Clear Route");
		styleButton(clearBtn, BG_CARD, TEXT_PRIMARY);
		clearBtn.addActionListener(e -> plugin.clearRoute());

		editRow.add(undoBtn);
		editRow.add(clearBtn);
		root.add(editRow);
		root.add(Box.createVerticalStrut(6));

		// Prev / Next / Reset WP row
		JPanel navRow = new JPanel(new GridLayout(1, 3, 4, 0));
		navRow.setBackground(BG_DEEP);
		navRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		navRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

		JButton prevBtn = new JButton("Prev WP");
		styleButton(prevBtn, BG_CARD, TEXT_PRIMARY);
		prevBtn.addActionListener(e -> plugin.stepWaypoint(-1));

		JButton nextBtn = new JButton("Next WP");
		styleButton(nextBtn, BG_CARD, TEXT_PRIMARY);
		nextBtn.addActionListener(e -> plugin.stepWaypoint(1));

		JButton resetBtn = new JButton("Reset");
		styleButton(resetBtn, BG_CARD, TEXT_PRIMARY);
		resetBtn.addActionListener(e -> plugin.resetWaypointProgress());

		navRow.add(prevBtn);
		navRow.add(nextBtn);
		navRow.add(resetBtn);
		root.add(navRow);
		root.add(Box.createVerticalStrut(8));

		// Save / Load saved routes
		JPanel saveCard = createCardPanel();
		saveCard.setLayout(new BoxLayout(saveCard, BoxLayout.Y_AXIS));
		JLabel saveTitle = new JLabel("SAVED ROUTES");
		saveTitle.setFont(new Font("SansSerif", Font.BOLD, 10));
		saveTitle.setForeground(TEXT_MUTED);
		saveTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
		saveCard.add(saveTitle);
		saveCard.add(Box.createVerticalStrut(4));

		savedRoutesCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
		savedRoutesCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		saveCard.add(savedRoutesCombo);
		saveCard.add(Box.createVerticalStrut(5));

		JPanel saveBtns = new JPanel(new GridLayout(1, 3, 4, 0));
		saveBtns.setBackground(BG_CARD);
		saveBtns.setAlignmentX(Component.LEFT_ALIGNMENT);
		saveBtns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

		JButton saveBtn = new JButton("Save");
		styleButton(saveBtn, ACCENT_AMBER, new Color(11, 16, 32));
		saveBtn.addActionListener(e -> {
			if (plugin.getWaypoints().isEmpty())
			{
				JOptionPane.showMessageDialog(this, "Draw at least one waypoint before saving.", "Airronscape Sailing", JOptionPane.INFORMATION_MESSAGE);
				return;
			}
			String name = JOptionPane.showInputDialog(this, "Route name:", "Save Sailing Route", JOptionPane.PLAIN_MESSAGE);
			if (name != null && !name.trim().isEmpty())
			{
				plugin.saveCurrentRoute(name.trim());
			}
		});

		JButton loadBtn = new JButton("Load");
		styleButton(loadBtn, BG_DEEP, TEXT_PRIMARY);
		loadBtn.addActionListener(e -> {
			Object sel = savedRoutesCombo.getSelectedItem();
			if (sel != null)
			{
				plugin.loadSavedRoute(sel.toString());
			}
		});

		JButton delBtn = new JButton("Delete");
		styleButton(delBtn, BG_DEEP, COLOR_AVOID);
		delBtn.addActionListener(e -> {
			Object sel = savedRoutesCombo.getSelectedItem();
			if (sel != null)
			{
				plugin.deleteSavedRoute(sel.toString());
			}
		});

		saveBtns.add(saveBtn);
		saveBtns.add(loadBtn);
		saveBtns.add(delBtn);
		saveCard.add(saveBtns);
		root.add(saveCard);
		root.add(Box.createVerticalStrut(8));

		// Summary
		routeSummaryLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
		routeSummaryLabel.setForeground(TEXT_PRIMARY);
		routeSummaryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		root.add(routeSummaryLabel);
		root.add(Box.createVerticalStrut(6));

		// Route safety warnings
		routeWarningsPanel.setLayout(new BoxLayout(routeWarningsPanel, BoxLayout.Y_AXIS));
		routeWarningsPanel.setBackground(BG_DEEP);
		routeWarningsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		root.add(routeWarningsPanel);
		root.add(Box.createVerticalStrut(6));

		// Waypoints list
		waypointsListPanel.setLayout(new BoxLayout(waypointsListPanel, BoxLayout.Y_AXIS));
		waypointsListPanel.setBackground(BG_DEEP);
		waypointsListPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		root.add(waypointsListPanel);

		JScrollPane scroll = new JScrollPane(root);
		scroll.setBorder(null);
		scroll.getVerticalScrollBar().setUnitIncrement(14);
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(BG_DEEP);
		wrapper.add(scroll, BorderLayout.CENTER);
		return wrapper;
	}

	private JPanel buildSalvageTab()
	{
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(BG_DEEP);

		JPanel top = new JPanel(new BorderLayout(4, 4));
		top.setBackground(BG_DEEP);
		top.setBorder(new EmptyBorder(8, 8, 6, 8));

		JLabel lbl = new JLabel("Filter salvage / loot / region:");
		lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
		lbl.setForeground(TEXT_MUTED);
		top.add(lbl, BorderLayout.NORTH);

		salvageFilterField.setBackground(BG_CARD);
		salvageFilterField.setForeground(TEXT_PRIMARY);
		salvageFilterField.setCaretColor(TEXT_PRIMARY);
		salvageFilterField.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(BORDER_SUBTLE),
			new EmptyBorder(4, 6, 4, 6)));
		salvageFilterField.getDocument().addDocumentListener(simpleDocListener(this::rebuildSalvageList));
		top.add(salvageFilterField, BorderLayout.CENTER);
		wrapper.add(top, BorderLayout.NORTH);

		salvageListPanel.setLayout(new BoxLayout(salvageListPanel, BoxLayout.Y_AXIS));
		salvageListPanel.setBackground(BG_DEEP);
		salvageListPanel.setBorder(new EmptyBorder(4, 8, 10, 8));

		JScrollPane scroll = new JScrollPane(salvageListPanel);
		scroll.setBorder(null);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		wrapper.add(scroll, BorderLayout.CENTER);
		return wrapper;
	}

	private JPanel buildHazardsTab()
	{
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(BG_DEEP);

		JPanel top = new JPanel(new BorderLayout(4, 4));
		top.setBackground(BG_DEEP);
		top.setBorder(new EmptyBorder(8, 8, 6, 8));

		JLabel lbl = new JLabel("Filter hazard / ocean / monster:");
		lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
		lbl.setForeground(TEXT_MUTED);
		top.add(lbl, BorderLayout.NORTH);

		hazardFilterField.setBackground(BG_CARD);
		hazardFilterField.setForeground(TEXT_PRIMARY);
		hazardFilterField.setCaretColor(TEXT_PRIMARY);
		hazardFilterField.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(BORDER_SUBTLE),
			new EmptyBorder(4, 6, 4, 6)));
		hazardFilterField.getDocument().addDocumentListener(simpleDocListener(this::rebuildHazardsList));
		top.add(hazardFilterField, BorderLayout.CENTER);
		wrapper.add(top, BorderLayout.NORTH);

		hazardListPanel.setLayout(new BoxLayout(hazardListPanel, BoxLayout.Y_AXIS));
		hazardListPanel.setBackground(BG_DEEP);
		hazardListPanel.setBorder(new EmptyBorder(4, 8, 10, 8));

		JScrollPane scroll = new JScrollPane(hazardListPanel);
		scroll.setBorder(null);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		wrapper.add(scroll, BorderLayout.CENTER);
		return wrapper;
	}

	public void refreshAll()
	{
		SwingUtilities.invokeLater(() -> {
			int sailing = plugin.getSailingLevel();
			int combat = plugin.getCombatLevel();
			levelBadge.setText("Sailing: " + sailing + "  |  Combat: " + combat);

			boolean draw = plugin.isDrawMode();
			drawModeBtn.setText(draw ? "Draw Mode: ON (Click World Map)" : "Draw Mode: OFF (Enable to Draw)");
			drawModeBtn.setBackground(draw ? ACCENT_AMBER : ACCENT_BLUE);

			refreshSavedRoutesCombo();
			rebuildRouteView();
			rebuildSalvageList();
			rebuildHazardsList();
		});
	}

	private void refreshSavedRoutesCombo()
	{
		Object current = savedRoutesCombo.getSelectedItem();
		savedRoutesCombo.removeAllItems();
		Map<String, List<WorldPoint>> saved = plugin.getSavedRoutes();
		for (String name : saved.keySet())
		{
			savedRoutesCombo.addItem(name);
		}
		if (current != null && saved.containsKey(current.toString()))
		{
			savedRoutesCombo.setSelectedItem(current);
		}
	}

	private void rebuildRouteView()
	{
		List<WorldPoint> wps = plugin.getWaypoints();
		int activeIdx = plugin.getActiveWaypointIndex();
		int sailing = plugin.getSailingLevel();
		int combat = plugin.getCombatLevel();

		if (wps.isEmpty())
		{
			routeSummaryLabel.setText("<html>No active route. Open the World Map, enable Draw Mode (or Shift+Click), and click to plot waypoints.</html>");
		}
		else
		{
			int totalDist = plugin.getTotalRouteDistance();
			routeSummaryLabel.setText("<html><b>Active Route:</b> " + wps.size() + " waypoints (" + totalDist + " tiles) | Next: WP " + (activeIdx + 1) + "</html>");
		}

		// Route safety warnings
		routeWarningsPanel.removeAll();
		List<SailingData.HazardZone> warnings = SailingData.findRouteHazards(wps, sailing, combat);
		if (!wps.isEmpty())
		{
			if (warnings.isEmpty())
			{
				JPanel okCard = createCardPanel();
				okCard.setBorder(BorderFactory.createCompoundBorder(
					BorderFactory.createLineBorder(COLOR_SAFE),
					new EmptyBorder(6, 8, 6, 8)));
				JLabel okLbl = new JLabel("<html><b>Route Safety Check:</b> Clear for your current levels.</html>");
				okLbl.setForeground(COLOR_SAFE);
				okLbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
				okCard.add(okLbl);
				routeWarningsPanel.add(okCard);
			}
			else
			{
				for (SailingData.HazardZone z : warnings)
				{
					SailingData.RiskLevel risk = z.evaluateRisk(sailing, combat);
					Color c = risk == SailingData.RiskLevel.AVOID ? COLOR_AVOID : COLOR_CAUTION;
					String tag = risk == SailingData.RiskLevel.AVOID ? "AVOID" : "CAUTION";
					JPanel warnCard = createCardPanel();
					warnCard.setBorder(BorderFactory.createCompoundBorder(
						BorderFactory.createLineBorder(c),
						new EmptyBorder(6, 8, 6, 8)));
					JLabel lbl = new JLabel("<html><b style='color:" + toHex(c) + ";'>" + tag + ": " + z.name + "</b><br>"
						+ "Hazard: " + z.hazardType + " (Req Sailing " + z.reqSailing + ")<br>"
						+ "Monsters: " + z.monsters + "<br>"
						+ "Gear: " + z.requiredEquipment + "</html>");
					lbl.setForeground(TEXT_PRIMARY);
					lbl.setFont(new Font("SansSerif", Font.PLAIN, 10));
					warnCard.add(lbl);
					routeWarningsPanel.add(warnCard);
					routeWarningsPanel.add(Box.createVerticalStrut(4));
				}
			}
		}

		// Waypoint list
		waypointsListPanel.removeAll();
		for (int i = 0; i < wps.size(); i++)
		{
			WorldPoint wp = wps.get(i);
			JPanel row = createCardPanel();
			row.setLayout(new BorderLayout());
			String status = (i == activeIdx) ? "NEXT" : (i < activeIdx ? "DONE" : "QUEUED");
			Color sc = (i == activeIdx) ? ACCENT_BLUE : (i < activeIdx ? COLOR_SAFE : TEXT_MUTED);

			JLabel left = new JLabel("WP " + (i + 1) + "  (" + wp.getX() + ", " + wp.getY() + ")");
			left.setForeground(TEXT_PRIMARY);
			left.setFont(new Font("SansSerif", i == activeIdx ? Font.BOLD : Font.PLAIN, 11));

			JLabel right = new JLabel(status);
			right.setForeground(sc);
			right.setFont(new Font("SansSerif", Font.BOLD, 10));

			row.add(left, BorderLayout.WEST);
			row.add(right, BorderLayout.EAST);
			waypointsListPanel.add(row);
			waypointsListPanel.add(Box.createVerticalStrut(4));
		}

		routeWarningsPanel.revalidate();
		routeWarningsPanel.repaint();
		waypointsListPanel.revalidate();
		waypointsListPanel.repaint();
	}

	private void rebuildSalvageList()
	{
		String q = salvageFilterField.getText().trim().toLowerCase();
		int sailing = plugin.getSailingLevel();
		salvageListPanel.removeAll();

		JLabel sec1 = new JLabel("SHIPWRECK SALVAGE TIERS (8 TYPES)");
		sec1.setFont(new Font("SansSerif", Font.BOLD, 10));
		sec1.setForeground(ACCENT_BLUE);
		sec1.setAlignmentX(Component.LEFT_ALIGNMENT);
		salvageListPanel.add(sec1);
		salvageListPanel.add(Box.createVerticalStrut(5));

		for (SailingData.SalvageTier t : SailingData.SALVAGE_TIERS)
		{
			String blob = (t.shipwreckName + " " + t.salvageName + " " + t.regions + " " + t.notableLoot + " " + t.usefulItems + " " + t.sailingLevel).toLowerCase();
			if (!q.isEmpty() && !blob.contains(q))
			{
				continue;
			}

			boolean unlocked = sailing >= t.sailingLevel;
			Color badgeColor = unlocked ? COLOR_SAFE : COLOR_AVOID;
			String status = unlocked ? "UNLOCKED" : "LOCKED (Need Lv " + t.sailingLevel + ")";

			JPanel card = createCardPanel();
			card.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(unlocked ? BORDER_SUBTLE : new Color(95, 42, 48)),
				new EmptyBorder(6, 8, 6, 8)));

			JLabel body = new JLabel("<html>"
				+ "<b style='color:#edf2ff;'>Lv " + t.sailingLevel + " - " + t.shipwreckName + "</b> "
				+ "<span style='color:" + toHex(badgeColor) + ";'>[" + status + "]</span><br>"
				+ "<span style='color:#9eb2da;'>Salvage:</span> " + t.salvageName
				+ " | XP: " + t.salvageXp + " salvage / " + t.sortXp + " sort | " + t.duration + "<br>"
				+ "<span style='color:#9eb2da;'>Regions:</span> " + t.regions + "<br>"
				+ "<span style='color:#9eb2da;'>Notable Loot:</span> " + t.notableLoot + "<br>"
				+ "<span style='color:#9eb2da;'>Tips:</span> " + t.usefulItems
				+ "</html>");
			body.setForeground(TEXT_PRIMARY);
			body.setFont(new Font("SansSerif", Font.PLAIN, 10));
			card.add(body);
			salvageListPanel.add(card);
			salvageListPanel.add(Box.createVerticalStrut(6));
		}

		// Salvaging hooks quick table
		JLabel sec2 = new JLabel("SALVAGING HOOK TIERS");
		sec2.setFont(new Font("SansSerif", Font.BOLD, 10));
		sec2.setForeground(ACCENT_AMBER);
		sec2.setAlignmentX(Component.LEFT_ALIGNMENT);
		salvageListPanel.add(Box.createVerticalStrut(4));
		salvageListPanel.add(sec2);
		salvageListPanel.add(Box.createVerticalStrut(5));

		for (SailingData.SalvagingHookTier h : SailingData.SALVAGING_HOOKS)
		{
			String blob = (h.name + " " + h.materials + " " + h.sailingLevel).toLowerCase();
			if (!q.isEmpty() && !blob.contains(q))
			{
				continue;
			}

			boolean unlocked = sailing >= h.sailingLevel;
			JPanel card = createCardPanel();
			JLabel body = new JLabel("<html>"
				+ "<b style='color:" + (unlocked ? "#39d98a" : "#edf2ff") + ";'>" + h.name + "</b>"
				+ " (Sailing " + h.sailingLevel + ", Con " + h.constructionLevel + ")<br>"
				+ "<span style='color:#9eb2da;'>" + h.materials + "</span>"
				+ "</html>");
			body.setForeground(TEXT_PRIMARY);
			body.setFont(new Font("SansSerif", Font.PLAIN, 10));
			card.add(body);
			salvageListPanel.add(card);
			salvageListPanel.add(Box.createVerticalStrut(4));
		}

		salvageListPanel.revalidate();
		salvageListPanel.repaint();
	}

	private void rebuildHazardsList()
	{
		String q = hazardFilterField.getText().trim().toLowerCase();
		int sailing = plugin.getSailingLevel();
		int combat = plugin.getCombatLevel();
		hazardListPanel.removeAll();

		JLabel sec1 = new JLabel("HAZARDOUS WATERS & REGIONS TO AVOID");
		sec1.setFont(new Font("SansSerif", Font.BOLD, 10));
		sec1.setForeground(COLOR_AVOID);
		sec1.setAlignmentX(Component.LEFT_ALIGNMENT);
		hazardListPanel.add(sec1);
		hazardListPanel.add(Box.createVerticalStrut(5));

		for (SailingData.HazardZone z : SailingData.HAZARD_ZONES)
		{
			String blob = (z.name + " " + z.ocean + " " + z.hazardType + " " + z.monsters + " " + z.requiredEquipment + " " + z.effects).toLowerCase();
			if (!q.isEmpty() && !blob.contains(q))
			{
				continue;
			}

			SailingData.RiskLevel risk = z.evaluateRisk(sailing, combat);
			Color rc = risk == SailingData.RiskLevel.AVOID ? COLOR_AVOID
				: (risk == SailingData.RiskLevel.CAUTION ? COLOR_CAUTION : COLOR_SAFE);
			String tag = risk == SailingData.RiskLevel.AVOID ? "AVOID"
				: (risk == SailingData.RiskLevel.CAUTION ? "CAUTION" : "READY");

			JPanel card = createCardPanel();
			card.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(rc),
				new EmptyBorder(6, 8, 6, 8)));

			String reqLine = z.unpassable
				? "Unpassable / Always Avoid"
				: ("Req Sailing " + z.reqSailing + " | Con " + z.reqConstruction + " | Rec Combat " + z.recommendedCombat + "+");

			JLabel body = new JLabel("<html>"
				+ "<b style='color:#edf2ff;'>" + z.name + "</b> "
				+ "<span style='color:" + toHex(rc) + ";'>[" + tag + "]</span><br>"
				+ "<span style='color:#9eb2da;'>Ocean:</span> " + z.ocean + " | " + z.hazardType + "<br>"
				+ "<span style='color:#9eb2da;'>Levels:</span> " + reqLine + "<br>"
				+ "<span style='color:#9eb2da;'>Protection:</span> " + z.requiredEquipment + "<br>"
				+ "<span style='color:#9eb2da;'>Monsters:</span> " + z.monsters + "<br>"
				+ "<span style='color:#9eb2da;'>Effect:</span> " + z.effects
				+ "</html>");
			body.setForeground(TEXT_PRIMARY);
			body.setFont(new Font("SansSerif", Font.PLAIN, 10));
			card.add(body);
			hazardListPanel.add(card);
			hazardListPanel.add(Box.createVerticalStrut(6));
		}

		JLabel sec2 = new JLabel("SEA MONSTERS REFERENCE (AGGRESSIVE FIRST)");
		sec2.setFont(new Font("SansSerif", Font.BOLD, 10));
		sec2.setForeground(ACCENT_AMBER);
		sec2.setAlignmentX(Component.LEFT_ALIGNMENT);
		hazardListPanel.add(Box.createVerticalStrut(4));
		hazardListPanel.add(sec2);
		hazardListPanel.add(Box.createVerticalStrut(5));

		for (SailingData.SeaMonster m : SailingData.SEA_MONSTERS)
		{
			String blob = (m.name + " " + m.note + " " + m.combatLevel + (m.aggressive ? " aggressive" : " passive")).toLowerCase();
			if (!q.isEmpty() && !blob.contains(q))
			{
				continue;
			}

			Color mc = m.aggressive ? COLOR_AVOID : TEXT_MUTED;
			String aggText = m.aggressive ? "AGGRESSIVE" : "Non-aggressive";

			JPanel card = createCardPanel();
			JLabel body = new JLabel("<html>"
				+ "<b style='color:#edf2ff;'>" + m.name + " (Cb " + m.combatLevel + ")</b> "
				+ "<span style='color:" + toHex(mc) + ";'>[" + aggText + "]</span><br>"
				+ "<span style='color:#9eb2da;'>" + m.note + "</span>"
				+ "</html>");
			body.setForeground(TEXT_PRIMARY);
			body.setFont(new Font("SansSerif", Font.PLAIN, 10));
			card.add(body);
			hazardListPanel.add(card);
			hazardListPanel.add(Box.createVerticalStrut(4));
		}

		hazardListPanel.revalidate();
		hazardListPanel.repaint();
	}

	private static JPanel createCardPanel()
	{
		JPanel p = new JPanel(new BorderLayout());
		p.setBackground(BG_CARD);
		p.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(BORDER_SUBTLE),
			new EmptyBorder(6, 8, 6, 8)));
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	private static void styleButton(JButton btn, Color bg, Color fg)
	{
		btn.setBackground(bg);
		btn.setForeground(fg);
		btn.setFocusPainted(false);
		btn.setFont(new Font("SansSerif", Font.BOLD, 11));
		btn.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(BORDER_SUBTLE),
			new EmptyBorder(4, 8, 4, 8)));
	}

	private static String toHex(Color c)
	{
		return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
	}

	private static DocumentListener simpleDocListener(Runnable action)
	{
		return new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				action.run();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				action.run();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				action.run();
			}
		};
	}
}
