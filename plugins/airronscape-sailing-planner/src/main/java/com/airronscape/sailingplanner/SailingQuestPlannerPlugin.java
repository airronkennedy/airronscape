package com.airronscape.sailingplanner;

import com.google.inject.Provides;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

@Slf4j
@PluginDescriptor(
	name = "Airronscape Sailing Quest Planner",
	description = "Tracks every Sailing quest prerequisite (live skill levels and quest states) and recommends fast or AFK training methods for each missing level.",
	tags = {"airronscape", "sailing", "quests", "skilling", "planner", "leveling"}
)
public class SailingQuestPlannerPlugin extends Plugin
{
	private static final int TICK_REFRESH_INTERVAL = 5;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private SailingQuestPlannerConfig config;

	private SailingQuestPlannerPanel panel;
	private NavigationButton navButton;
	private PlayerProgressSnapshot lastSnapshot = PlayerProgressSnapshot.loggedOut();
	private int ticksSinceRefresh = 0;

	@Provides
	SailingQuestPlannerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SailingQuestPlannerConfig.class);
	}

	@Override
	protected void startUp()
	{
		panel = new SailingQuestPlannerPanel(this, config);
		navButton = NavigationButton.builder()
			.tooltip("Airronscape Sailing Quest Planner")
			.icon(createPlannerIcon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		requestRefresh();
		log.info("Airronscape Sailing Quest Planner started");
	}

	@Override
	protected void shutDown()
	{
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButton = null;
		}
		panel = null;
		lastSnapshot = PlayerProgressSnapshot.loggedOut();
		log.info("Airronscape Sailing Quest Planner stopped");
	}

	public void requestRefresh()
	{
		clientThread.invokeLater(() -> captureAndPush(true));
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGGED_IN)
		{
			ticksSinceRefresh = TICK_REFRESH_INTERVAL;
			captureAndPush(true);
		}
		else if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			pushSnapshot(PlayerProgressSnapshot.loggedOut(), true);
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			captureAndPush(false);
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		ticksSinceRefresh++;
		if (ticksSinceRefresh >= TICK_REFRESH_INTERVAL)
		{
			ticksSinceRefresh = 0;
			captureAndPush(false);
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!"airronscapeSailingPlanner".equals(event.getGroup()))
		{
			return;
		}
		final SailingQuestPlannerPanel currentPanel = panel;
		if (currentPanel != null)
		{
			SwingUtilities.invokeLater(currentPanel::syncConfigAndRefresh);
		}
	}

	private void captureAndPush(boolean force)
	{
		PlayerProgressSnapshot snapshot = PlayerProgressSnapshot.capture(client);
		pushSnapshot(snapshot, force);
	}

	private void pushSnapshot(PlayerProgressSnapshot snapshot, boolean force)
	{
		if (!force && snapshot.equals(lastSnapshot))
		{
			return;
		}
		lastSnapshot = snapshot;
		final SailingQuestPlannerPanel currentPanel = panel;
		if (currentPanel != null)
		{
			SwingUtilities.invokeLater(() -> currentPanel.updateView(snapshot));
		}
	}

	/**
	 * Draws a crisp 16x16 nautical compass & checklist icon (no emojis).
	 */
	private static BufferedImage createPlannerIcon()
	{
		BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		// Deep navy circle badge
		g.setColor(new Color(18, 36, 58));
		g.fillOval(1, 1, 14, 14);

		// Teal rim
		g.setColor(new Color(56, 189, 248));
		g.setStroke(new BasicStroke(1.3f));
		g.drawOval(1, 1, 13, 13);

		// Stylized sail / compass triangle in gold
		int[] xs = {8, 12, 8};
		int[] ys = {3, 10, 10};
		g.setColor(new Color(245, 184, 65));
		g.fillPolygon(xs, ys, 3);

		// Left sail accent in crisp white
		int[] xs2 = {7, 4, 7};
		int[] ys2 = {5, 10, 10};
		g.setColor(new Color(236, 244, 255));
		g.fillPolygon(xs2, ys2, 3);

		// Boat hull bar
		g.setColor(new Color(56, 189, 248));
		g.fillRect(4, 11, 8, 2);

		g.dispose();
		return img;
	}
}
