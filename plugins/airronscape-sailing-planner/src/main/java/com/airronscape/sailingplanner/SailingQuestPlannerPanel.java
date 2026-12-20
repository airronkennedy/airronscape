package com.airronscape.sailingplanner;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

public class SailingQuestPlannerPanel extends PluginPanel
{
	private static final Color BG_MAIN = ColorScheme.DARK_GRAY_COLOR;
	private static final Color BG_CARD = ColorScheme.DARKER_GRAY_COLOR;
	private static final Color BORDER_CARD = ColorScheme.MEDIUM_GRAY_COLOR;
	private static final Color TEXT_MAIN = Color.WHITE;
	private static final Color TEXT_MUTED = ColorScheme.LIGHT_GRAY_COLOR;

	private static final Color ACCENT_TEAL = new Color(56, 189, 248);
	private static final Color COLOR_DONE = new Color(64, 212, 136);
	private static final Color COLOR_READY = new Color(82, 224, 196);
	private static final Color COLOR_IN_PROG = new Color(96, 165, 250);
	private static final Color COLOR_WARN = new Color(245, 184, 65);
	private static final Color COLOR_MISSING = new Color(248, 113, 113);

	private static final NumberFormat NUM_FMT = NumberFormat.getIntegerInstance(Locale.US);

	private final SailingQuestPlannerPlugin plugin;
	private final SailingQuestPlannerConfig config;

	private final JLabel summaryLabel = new JLabel("Log in to load live stats and quests");
	private final JLabel sailingLevelLabel = new JLabel("Sailing: --");
	private final JCheckBox hideDoneBox = new JCheckBox("Hide Done");
	private final JPanel questListPanel = new JPanel();
	private final JPanel actionPlanPanel = new JPanel();

	private PlayerProgressSnapshot lastSnapshot = PlayerProgressSnapshot.loggedOut();

	public SailingQuestPlannerPanel(SailingQuestPlannerPlugin plugin, SailingQuestPlannerConfig config)
	{
		super(false);
		this.plugin = plugin;
		this.config = config;

		setLayout(new BorderLayout());
		setBackground(BG_MAIN);

		add(buildHeader(), BorderLayout.NORTH);

		JTabbedPane tabs = new JTabbedPane();
		tabs.setBackground(BG_MAIN);
		tabs.setForeground(TEXT_MAIN);
		tabs.setFont(FontManager.getRunescapeSmallFont());

		tabs.addTab("Quests", wrapScroll(questListPanel));
		tabs.addTab("Level Next", wrapScroll(actionPlanPanel));
		add(tabs, BorderLayout.CENTER);

		updateView(lastSnapshot);
	}

	private JPanel buildHeader()
	{
		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
		header.setBackground(BG_CARD);
		header.setBorder(new CompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CARD),
			new EmptyBorder(10, 10, 8, 10)
		));

		JPanel topRow = new JPanel(new BorderLayout(6, 0));
		topRow.setOpaque(false);
		topRow.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel title = new JLabel("SAILING QUEST PLANNER");
		title.setFont(new Font("SansSerif", Font.BOLD, 12));
		title.setForeground(ACCENT_TEAL);
		topRow.add(title, BorderLayout.WEST);

		sailingLevelLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
		sailingLevelLabel.setForeground(COLOR_WARN);
		topRow.add(sailingLevelLabel, BorderLayout.EAST);

		summaryLabel.setFont(FontManager.getRunescapeSmallFont());
		summaryLabel.setForeground(TEXT_MUTED);
		summaryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel controls = new JPanel(new BorderLayout(6, 0));
		controls.setOpaque(false);
		controls.setAlignmentX(Component.LEFT_ALIGNMENT);

		hideDoneBox.setOpaque(false);
		hideDoneBox.setForeground(TEXT_MUTED);
		hideDoneBox.setFont(FontManager.getRunescapeSmallFont());
		hideDoneBox.setSelected(config.hideCompletedQuests());
		hideDoneBox.setFocusPainted(false);
		hideDoneBox.addActionListener(e -> updateView(lastSnapshot));
		controls.add(hideDoneBox, BorderLayout.WEST);

		JButton refreshBtn = new JButton("Refresh");
		refreshBtn.setBackground(ColorScheme.MEDIUM_GRAY_COLOR);
		refreshBtn.setForeground(TEXT_MAIN);
		refreshBtn.setFocusPainted(false);
		refreshBtn.setFont(FontManager.getRunescapeSmallFont());
		refreshBtn.setBorder(new EmptyBorder(3, 8, 3, 8));
		refreshBtn.addActionListener(e -> plugin.requestRefresh());
		controls.add(refreshBtn, BorderLayout.EAST);

		header.add(topRow);
		header.add(Box.createVerticalStrut(4));
		header.add(summaryLabel);
		header.add(Box.createVerticalStrut(6));
		header.add(controls);
		return header;
	}

	private JScrollPane wrapScroll(JPanel inner)
	{
		inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
		inner.setBackground(BG_MAIN);
		inner.setBorder(new EmptyBorder(8, 8, 12, 8));

		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(BG_MAIN);
		wrapper.add(inner, BorderLayout.NORTH);

		JScrollPane scroll = new JScrollPane(wrapper);
		scroll.setBackground(BG_MAIN);
		scroll.getViewport().setBackground(BG_MAIN);
		scroll.setBorder(null);
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		return scroll;
	}

	public void syncConfigAndRefresh()
	{
		hideDoneBox.setSelected(config.hideCompletedQuests());
		updateView(lastSnapshot);
	}

	public void updateView(PlayerProgressSnapshot snapshot)
	{
		this.lastSnapshot = snapshot != null ? snapshot : PlayerProgressSnapshot.loggedOut();

		int totalQuests = SailingQuestData.SAILING_QUESTS.size();
		int doneCount = 0;
		int readyCount = 0;
		Set<Skill> missingSkills = new LinkedHashSet<>();

		if (lastSnapshot.isLoggedIn())
		{
			sailingLevelLabel.setText("Sailing " + lastSnapshot.getLevel(Skill.SAILING));
			for (SailingQuestData.QuestSpec spec : SailingQuestData.SAILING_QUESTS)
			{
				if (lastSnapshot.isQuestFinished(spec.getQuest()))
				{
					doneCount++;
					continue;
				}
				int missing = lastSnapshot.countMissingRequirements(spec);
				if (missing == 0)
				{
					readyCount++;
				}
				for (Map.Entry<Skill, Integer> req : spec.getSkillRequirements().entrySet())
				{
					if (lastSnapshot.getLevel(req.getKey()) < req.getValue())
					{
						missingSkills.add(req.getKey());
					}
				}
			}
			summaryLabel.setText(
				doneCount + "/" + totalQuests + " Done  |  " + readyCount + " Ready  |  " + missingSkills.size() + " Skills Left"
			);
		}
		else
		{
			sailingLevelLabel.setText("Sailing: --");
			summaryLabel.setText("Log in to track live levels & quests (" + totalQuests + " Sailing quests)");
		}

		rebuildQuestChecklist();
		rebuildActionPlan();
	}

	private void rebuildQuestChecklist()
	{
		questListPanel.removeAll();
		boolean hideDone = hideDoneBox.isSelected();
		int shown = 0;

		for (SailingQuestData.QuestSpec spec : SailingQuestData.SAILING_QUESTS)
		{
			boolean finished = lastSnapshot.isLoggedIn() && lastSnapshot.isQuestFinished(spec.getQuest());
			if (hideDone && finished)
			{
				continue;
			}
			questListPanel.add(buildQuestCard(spec));
			questListPanel.add(Box.createVerticalStrut(7));
			shown++;
		}

		if (shown == 0)
		{
			questListPanel.add(buildEmptyCard(
				"All Sailing Quests Complete",
				"You have finished every Sailing quest currently in OSRS."
			));
		}

		questListPanel.revalidate();
		questListPanel.repaint();
	}

	private JPanel buildQuestCard(SailingQuestData.QuestSpec spec)
	{
		JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(BG_CARD);
		card.setAlignmentX(Component.LEFT_ALIGNMENT);

		QuestState state = lastSnapshot.getQuestState(spec.getQuest());
		int missingCount = lastSnapshot.countMissingRequirements(spec);

		String statusText;
		Color statusColor;
		if (!lastSnapshot.isLoggedIn())
		{
			statusText = spec.getDifficulty().toUpperCase(Locale.ROOT);
			statusColor = TEXT_MUTED;
		}
		else if (state == QuestState.FINISHED)
		{
			statusText = "DONE";
			statusColor = COLOR_DONE;
		}
		else if (state == QuestState.IN_PROGRESS)
		{
			statusText = "IN PROG";
			statusColor = COLOR_IN_PROG;
		}
		else if (missingCount == 0)
		{
			statusText = "READY";
			statusColor = COLOR_READY;
		}
		else
		{
			statusText = "MISSING " + missingCount;
			statusColor = missingCount <= 2 ? COLOR_WARN : COLOR_MISSING;
		}

		card.setBorder(new CompoundBorder(
			new LineBorder(state == QuestState.FINISHED && lastSnapshot.isLoggedIn()
				? new Color(40, 110, 74)
				: BORDER_CARD, 1),
			new EmptyBorder(7, 8, 7, 8)
		));

		// Title + status badge row
		JPanel titleRow = new JPanel(new BorderLayout(4, 0));
		titleRow.setOpaque(false);
		titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel nameLbl = new JLabel(spec.getName());
		nameLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
		nameLbl.setForeground(state == QuestState.FINISHED && lastSnapshot.isLoggedIn() ? COLOR_DONE : TEXT_MAIN);
		titleRow.add(nameLbl, BorderLayout.WEST);

		JLabel badge = createBadge(statusText, statusColor);
		titleRow.add(badge, BorderLayout.EAST);
		card.add(titleRow);

		// Meta row (reward & start)
		if (config.showStartLocations())
		{
			card.add(Box.createVerticalStrut(3));
			JLabel meta = new JLabel(
				"<html><body style='width:180px'>"
					+ "+" + NUM_FMT.format(spec.getSailingXpReward()) + " Sailing XP (" + spec.getDifficulty() + ", " + spec.getLength() + ")"
					+ "<br><span style='color:#9ca3af'>Start: " + escapeHtml(spec.getStartLocation()) + "</span>"
					+ "</body></html>"
			);
			meta.setFont(FontManager.getRunescapeSmallFont());
			meta.setForeground(ACCENT_TEAL);
			meta.setAlignmentX(Component.LEFT_ALIGNMENT);
			card.add(meta);
		}

		// Skill requirements
		if (spec.getSkillRequirements().isEmpty())
		{
			card.add(Box.createVerticalStrut(4));
			JLabel none = new JLabel("No skill requirements (unlocks Sailing)");
			none.setFont(FontManager.getRunescapeSmallFont());
			none.setForeground(COLOR_DONE);
			none.setAlignmentX(Component.LEFT_ALIGNMENT);
			card.add(none);
		}
		else
		{
			card.add(Box.createVerticalStrut(5));
			JPanel skillsGrid = new JPanel(new GridLayout(0, 2, 4, 3));
			skillsGrid.setOpaque(false);
			skillsGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

			for (Map.Entry<Skill, Integer> entry : spec.getSkillRequirements().entrySet())
			{
				Skill skill = entry.getKey();
				int req = entry.getValue();
				int cur = lastSnapshot.getLevel(skill);
				boolean met = lastSnapshot.isLoggedIn() && cur >= req;

				String text = lastSnapshot.isLoggedIn()
					? skill.getName() + " " + cur + "/" + req
					: skill.getName() + " " + req;

				JLabel chip = new JLabel(text);
				chip.setFont(FontManager.getRunescapeSmallFont());
				chip.setOpaque(true);
				chip.setBorder(new EmptyBorder(2, 4, 2, 4));
				if (!lastSnapshot.isLoggedIn())
				{
					chip.setBackground(new Color(45, 48, 56));
					chip.setForeground(TEXT_MUTED);
				}
				else if (met)
				{
					chip.setBackground(new Color(24, 62, 44));
					chip.setForeground(COLOR_DONE);
				}
				else
				{
					chip.setBackground(new Color(68, 30, 34));
					chip.setForeground(COLOR_MISSING);
					int xpLeft = lastSnapshot.getXpRemaining(skill, req);
					chip.setToolTipText(NUM_FMT.format(xpLeft) + " XP remaining to level " + req);
				}
				skillsGrid.add(chip);
			}
			card.add(skillsGrid);
		}

		// Prerequisite quests
		if (!spec.getQuestPrerequisites().isEmpty())
		{
			card.add(Box.createVerticalStrut(5));
			for (Quest prereq : spec.getQuestPrerequisites())
			{
				boolean met = lastSnapshot.isLoggedIn() && lastSnapshot.isQuestFinished(prereq);
				String tag = !lastSnapshot.isLoggedIn() ? "" : (met ? " [DONE]" : " [NEEDED]");
				JLabel qLbl = new JLabel("Req: " + SailingQuestData.formatQuestName(prereq) + tag);
				qLbl.setFont(FontManager.getRunescapeSmallFont());
				qLbl.setForeground(!lastSnapshot.isLoggedIn() ? TEXT_MUTED : (met ? COLOR_DONE : COLOR_WARN));
				qLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
				card.add(qLbl);
			}
		}

		return card;
	}

	private void rebuildActionPlan()
	{
		actionPlanPanel.removeAll();

		if (!lastSnapshot.isLoggedIn())
		{
			actionPlanPanel.add(buildEmptyCard(
				"Log In to Build Your Plan",
				"Once logged in, this tab calculates the highest missing level per skill across your incomplete Sailing quests, exact XP left, and the best AFK vs. Fast training methods."
			));
			actionPlanPanel.revalidate();
			actionPlanPanel.repaint();
			return;
		}

		// Aggregate highest needed level per missing skill across all incomplete Sailing quests
		Map<Skill, Integer> maxNeeded = new EnumMap<>(Skill.class);
		Map<Skill, List<String>> questReasons = new EnumMap<>(Skill.class);
		Set<Quest> missingPrereqQuests = new LinkedHashSet<>();

		for (SailingQuestData.QuestSpec spec : SailingQuestData.SAILING_QUESTS)
		{
			if (lastSnapshot.isQuestFinished(spec.getQuest()))
			{
				continue;
			}
			for (Map.Entry<Skill, Integer> req : spec.getSkillRequirements().entrySet())
			{
				Skill skill = req.getKey();
				int target = req.getValue();
				if (lastSnapshot.getLevel(skill) < target)
				{
					int prev = maxNeeded.getOrDefault(skill, 0);
					if (target > prev)
					{
						maxNeeded.put(skill, target);
					}
					questReasons.computeIfAbsent(skill, k -> new ArrayList<>())
						.add(spec.getName() + " (" + target + ")");
				}
			}
			for (Quest prereq : spec.getQuestPrerequisites())
			{
				if (!lastSnapshot.isQuestFinished(prereq))
				{
					missingPrereqQuests.add(prereq);
				}
			}
		}

		if (maxNeeded.isEmpty() && missingPrereqQuests.isEmpty())
		{
			actionPlanPanel.add(buildEmptyCard(
				"All Sailing Prerequisites Met",
				"You have every skill level and prerequisite quest needed for all remaining Sailing quests."
			));
			actionPlanPanel.revalidate();
			actionPlanPanel.repaint();
			return;
		}

		if (!maxNeeded.isEmpty())
		{
			// Sort by smallest XP remaining first so Airron gets quick wins at the top
			List<Map.Entry<Skill, Integer>> sorted = new ArrayList<>(maxNeeded.entrySet());
			sorted.sort(Comparator.comparingInt(e -> lastSnapshot.getXpRemaining(e.getKey(), e.getValue())));

			JLabel intro = new JLabel(
				"<html><body style='width:188px'><b>" + sorted.size()
					+ " missing skill(s)</b> sorted by quickest XP to knock out first:</body></html>"
			);
			intro.setFont(FontManager.getRunescapeSmallFont());
			intro.setForeground(TEXT_MUTED);
			intro.setAlignmentX(Component.LEFT_ALIGNMENT);
			actionPlanPanel.add(intro);
			actionPlanPanel.add(Box.createVerticalStrut(6));

			for (Map.Entry<Skill, Integer> entry : sorted)
			{
				Skill skill = entry.getKey();
				int target = entry.getValue();
				actionPlanPanel.add(buildSkillActionCard(skill, target, questReasons.get(skill)));
				actionPlanPanel.add(Box.createVerticalStrut(7));
			}
		}

		if (!missingPrereqQuests.isEmpty())
		{
			actionPlanPanel.add(buildPrereqQuestsCard(missingPrereqQuests));
		}

		actionPlanPanel.revalidate();
		actionPlanPanel.repaint();
	}

	private JPanel buildSkillActionCard(Skill skill, int targetLevel, List<String> reasons)
	{
		int currentLevel = lastSnapshot.getLevel(skill);
		int xpRemaining = lastSnapshot.getXpRemaining(skill, targetLevel);
		SailingQuestData.TrainingMethod method = SailingQuestData.getTrainingMethod(skill, currentLevel);

		JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(BG_CARD);
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.setBorder(new CompoundBorder(
			new LineBorder(BORDER_CARD, 1),
			new EmptyBorder(7, 8, 7, 8)
		));

		JPanel top = new JPanel(new BorderLayout(4, 0));
		top.setOpaque(false);
		top.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel skillLbl = new JLabel(skill.getName() + "  " + currentLevel + " -> " + targetLevel);
		skillLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
		skillLbl.setForeground(TEXT_MAIN);
		top.add(skillLbl, BorderLayout.WEST);

		JLabel xpBadge = createBadge(formatCompactXp(xpRemaining) + " XP", COLOR_WARN);
		top.add(xpBadge, BorderLayout.EAST);
		card.add(top);

		card.add(Box.createVerticalStrut(4));
		JProgressBar bar = new JProgressBar(0, targetLevel);
		bar.setValue(Math.min(currentLevel, targetLevel));
		bar.setStringPainted(false);
		bar.setForeground(ACCENT_TEAL);
		bar.setBackground(new Color(45, 48, 56));
		bar.setBorderPainted(false);
		bar.setPreferredSize(new Dimension(100, 5));
		bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 5));
		bar.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(bar);

		card.add(Box.createVerticalStrut(4));
		JLabel exactXp = new JLabel(NUM_FMT.format(xpRemaining) + " XP remaining");
		exactXp.setFont(FontManager.getRunescapeSmallFont());
		exactXp.setForeground(TEXT_MUTED);
		exactXp.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(exactXp);

		if (reasons != null && !reasons.isEmpty())
		{
			card.add(Box.createVerticalStrut(2));
			JLabel reasonLbl = new JLabel(
				"<html><body style='width:180px'><span style='color:#9ca3af'>For: "
					+ escapeHtml(String.join(", ", reasons)) + "</span></body></html>"
			);
			reasonLbl.setFont(FontManager.getRunescapeSmallFont());
			reasonLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
			card.add(reasonLbl);
		}

		card.add(Box.createVerticalStrut(5));

		JPanel afkRow = buildMethodBlock(
			"AFK / LOW-EFFORT",
			COLOR_DONE,
			method.getAfkMethod(),
			formatDuration(xpRemaining, method.getAfkXpPerHour())
		);
		JPanel fastRow = buildMethodBlock(
			"FAST",
			ACCENT_TEAL,
			method.getFastMethod(),
			formatDuration(xpRemaining, method.getFastXpPerHour())
		);

		if (config.preferAfkMethods())
		{
			card.add(afkRow);
			card.add(Box.createVerticalStrut(4));
			card.add(fastRow);
		}
		else
		{
			card.add(fastRow);
			card.add(Box.createVerticalStrut(4));
			card.add(afkRow);
		}

		return card;
	}

	private JPanel buildMethodBlock(String label, Color accent, String description, String estTime)
	{
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(new Color(34, 37, 44));
		box.setAlignmentX(Component.LEFT_ALIGNMENT);
		box.setBorder(new CompoundBorder(
			BorderFactory.createMatteBorder(0, 2, 0, 0, accent),
			new EmptyBorder(4, 6, 4, 6)
		));

		JPanel hdr = new JPanel(new BorderLayout(4, 0));
		hdr.setOpaque(false);
		hdr.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel tag = new JLabel(label);
		tag.setFont(new Font("SansSerif", Font.BOLD, 10));
		tag.setForeground(accent);
		hdr.add(tag, BorderLayout.WEST);

		JLabel time = new JLabel(estTime);
		time.setFont(new Font("SansSerif", Font.PLAIN, 10));
		time.setForeground(TEXT_MUTED);
		hdr.add(time, BorderLayout.EAST);

		JLabel desc = new JLabel("<html><body style='width:168px'>" + escapeHtml(description) + "</body></html>");
		desc.setFont(FontManager.getRunescapeSmallFont());
		desc.setForeground(TEXT_MAIN);
		desc.setAlignmentX(Component.LEFT_ALIGNMENT);

		box.add(hdr);
		box.add(Box.createVerticalStrut(2));
		box.add(desc);
		return box;
	}

	private JPanel buildPrereqQuestsCard(Set<Quest> missingQuests)
	{
		JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(BG_CARD);
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.setBorder(new CompoundBorder(
			new LineBorder(BORDER_CARD, 1),
			new EmptyBorder(7, 8, 7, 8)
		));

		JLabel title = new JLabel("MISSING PREREQUISITE QUESTS");
		title.setFont(new Font("SansSerif", Font.BOLD, 11));
		title.setForeground(COLOR_WARN);
		title.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(title);
		card.add(Box.createVerticalStrut(4));

		for (Quest q : missingQuests)
		{
			JLabel row = new JLabel("- " + SailingQuestData.formatQuestName(q));
			row.setFont(FontManager.getRunescapeSmallFont());
			row.setForeground(TEXT_MAIN);
			row.setAlignmentX(Component.LEFT_ALIGNMENT);
			card.add(row);
			card.add(Box.createVerticalStrut(2));
		}

		return card;
	}

	private JPanel buildEmptyCard(String title, String body)
	{
		JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(BG_CARD);
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.setBorder(new CompoundBorder(
			new LineBorder(BORDER_CARD, 1),
			new EmptyBorder(10, 10, 10, 10)
		));

		JLabel t = new JLabel(title);
		t.setFont(new Font("SansSerif", Font.BOLD, 12));
		t.setForeground(ACCENT_TEAL);
		t.setAlignmentX(Component.LEFT_ALIGNMENT);

		JLabel b = new JLabel("<html><body style='width:180px'>" + escapeHtml(body) + "</body></html>");
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setForeground(TEXT_MUTED);
		b.setAlignmentX(Component.LEFT_ALIGNMENT);

		card.add(t);
		card.add(Box.createVerticalStrut(4));
		card.add(b);
		return card;
	}

	private JLabel createBadge(String text, Color fg)
	{
		JLabel badge = new JLabel(text);
		badge.setFont(new Font("SansSerif", Font.BOLD, 10));
		badge.setForeground(fg);
		badge.setOpaque(true);
		badge.setBackground(new Color(
			Math.max(18, fg.getRed() / 5),
			Math.max(18, fg.getGreen() / 5),
			Math.max(18, fg.getBlue() / 5)
		));
		badge.setBorder(new EmptyBorder(2, 5, 2, 5));
		return badge;
	}

	private static String formatCompactXp(int xp)
	{
		if (xp >= 1_000_000)
		{
			return String.format(Locale.US, "%.1fM", xp / 1_000_000.0);
		}
		if (xp >= 1_000)
		{
			return String.format(Locale.US, "%.1fk", xp / 1_000.0);
		}
		return Integer.toString(xp);
	}

	private static String formatDuration(int xpRemaining, int xpPerHour)
	{
		if (xpRemaining <= 0 || xpPerHour <= 0)
		{
			return "Ready";
		}
		double hours = (double) xpRemaining / (double) xpPerHour;
		int mins = (int) Math.ceil(hours * 60.0);
		if (mins < 60)
		{
			return "~" + Math.max(1, mins) + "m";
		}
		return String.format(Locale.US, "~%.1fh", hours);
	}

	private static String escapeHtml(String text)
	{
		return text
			.replace("&", "&amp;")
			.replace("<", "&lt;")
			.replace(">", "&gt;");
	}
}
