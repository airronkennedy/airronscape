package com.airronscape.skillcoach;

import com.google.inject.Provides;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.Notifier;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;

/**
 * AFK Skill Coach: tracks the active skill's XP/hr, progress and ETA to a target level,
 * and raises idle, inventory-full, and goal-reached alerts. Visual and notification only;
 * it never clicks or plays the game for you.
 */
@PluginDescriptor(
	name = "Airronscape AFK Skill Coach",
	description = "Tracks your active skill XP/hr, time to target level, and shows impossible-to-miss idle, inventory-full, and goal-reached alerts for chill AFK leveling.",
	tags = {"airronscape", "afk", "skilling", "xp", "idle", "coach", "leveling"}
)
public class SkillCoachPlugin extends Plugin
{
	enum Status
	{
		READY("READY"),
		SKILLING("SKILLING"),
		IDLE("IDLE"),
		INVENTORY_FULL("INVENTORY FULL"),
		TARGET_REACHED("TARGET REACHED");

		final String label;

		Status(String label)
		{
			this.label = label;
		}
	}

	/** Rolling window used for the live XP/hr calculation. */
	private static final long XP_WINDOW_MS = 10 * 60 * 1000L;
	/** Minimum measured time before XP/hr is shown, to avoid wild early numbers. */
	private static final long MIN_RATE_MS = 20 * 1000L;
	/** A skill trained within this window counts as the current activity for idle alerts. */
	private static final long ACTIVITY_WINDOW_MS = 5 * 60 * 1000L;
	private static final int INVENTORY_SIZE = 28;
	private static final int LOGIN_SYNC_TICKS = 3;

	@Inject
	private Client client;

	@Inject
	private SkillCoachConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private Notifier notifier;

	@Inject
	private KeyManager keyManager;

	@Inject
	private SkillCoachOverlay coachOverlay;

	@Inject
	private SkillCoachAlertOverlay alertOverlay;

	private final Map<Skill, Integer> lastXp = new EnumMap<>(Skill.class);
	private final Map<Skill, Session> sessions = new EnumMap<>(Skill.class);

	private Skill autoSkill;
	private boolean loggedIn;
	private int loginTick = -1;

	private long lastActiveMs;
	private long lastXpGainMs;
	private WorldPoint lastLocation;
	private int lastAnimation = -1;

	private boolean inventoryFull;
	private Status status = Status.READY;
	private Status lastAlerted = Status.READY;

	private final HotkeyListener resetHotkeyListener = new HotkeyListener(() -> config.resetHotkey())
	{
		@Override
		public void hotkeyPressed()
		{
			resetSession();
		}
	};

	@Provides
	SkillCoachConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SkillCoachConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(coachOverlay);
		overlayManager.add(alertOverlay);
		keyManager.registerKeyListener(resetHotkeyListener);
		clearAll();
		if (config.resetSession())
		{
			configManager.setConfiguration(SkillCoachConfig.GROUP, "resetSession", false);
		}
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			loggedIn = true;
			loginTick = client.getTickCount();
			snapshotXp();
		}
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(coachOverlay);
		overlayManager.remove(alertOverlay);
		keyManager.unregisterKeyListener(resetHotkeyListener);
		clearAll();
	}

	private void clearAll()
	{
		lastXp.clear();
		sessions.clear();
		autoSkill = null;
		loggedIn = false;
		loginTick = -1;
		lastActiveMs = 0;
		lastXpGainMs = 0;
		lastLocation = null;
		lastAnimation = -1;
		inventoryFull = false;
		status = Status.READY;
		lastAlerted = Status.READY;
	}

	void resetSession()
	{
		sessions.clear();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!SkillCoachConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if ("resetSession".equals(event.getKey()) && "true".equals(event.getNewValue()))
		{
			resetSession();
			configManager.setConfiguration(SkillCoachConfig.GROUP, "resetSession", false);
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGGED_IN)
		{
			if (!loggedIn)
			{
				loggedIn = true;
				loginTick = client.getTickCount();
				lastLocation = null;
				lastActiveMs = System.currentTimeMillis();
			}
		}
		else if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		{
			// Pause: keep sessions, but drop XP baselines so the login sync is not counted as gains.
			loggedIn = false;
			lastXp.clear();
			loginTick = -1;
			lastLocation = null;
			status = Status.READY;
			lastAlerted = Status.READY;
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		Skill skill = event.getSkill();
		if (skill == null || "Overall".equals(skill.getName()))
		{
			return;
		}
		int xp = event.getXp();
		Integer prev = lastXp.put(skill, xp);
		if (!loggedIn || prev == null)
		{
			// First value seen (login XP sync) is only a baseline.
			return;
		}
		if (loginTick >= 0 && client.getTickCount() - loginTick <= LOGIN_SYNC_TICKS)
		{
			return;
		}
		int gained = xp - prev;
		if (gained <= 0)
		{
			return;
		}

		long now = System.currentTimeMillis();
		Session session = sessions.get(skill);
		if (session == null)
		{
			session = new Session(now, prev);
			sessions.put(skill, session);
		}
		session.add(now, gained, xp);
		lastXpGainMs = now;
		lastActiveMs = now;

		Skill pinned = config.pinnedSkill().getSkill();
		if (pinned == null)
		{
			autoSkill = skill;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		loggedIn = true;
		if (lastXp.isEmpty())
		{
			snapshotXp();
			if (loginTick < 0)
			{
				loginTick = client.getTickCount();
			}
		}

		long now = System.currentTimeMillis();
		Player player = client.getLocalPlayer();
		if (player != null)
		{
			int anim = player.getAnimation();
			WorldPoint loc = player.getWorldLocation();
			boolean moving = lastLocation != null && loc != null && !loc.equals(lastLocation);
			boolean walkingPose = player.getPoseAnimation() != player.getIdlePoseAnimation();
			if (anim != -1 || moving || walkingPose)
			{
				lastActiveMs = now;
			}
			lastAnimation = anim;
			lastLocation = loc;
		}

		inventoryFull = countInventorySlots() >= INVENTORY_SIZE;
		status = computeStatus(now);
		handleAlertTransition();
	}

	private void snapshotXp()
	{
		for (Skill skill : Skill.values())
		{
			if ("Overall".equals(skill.getName()))
			{
				continue;
			}
			try
			{
				lastXp.put(skill, client.getSkillExperience(skill));
			}
			catch (RuntimeException ignored)
			{
				// Skill not available on this client build.
			}
		}
	}

	private int countInventorySlots()
	{
		ItemContainer inv = client.getItemContainer(InventoryID.INV);
		if (inv == null)
		{
			return 0;
		}
		int filled = 0;
		for (Item item : inv.getItems())
		{
			if (item != null && item.getId() > -1 && item.getQuantity() > 0)
			{
				filled++;
			}
		}
		return filled;
	}

	private Status computeStatus(long now)
	{
		Skill skill = getTrackedSkill();
		if (skill == null)
		{
			return Status.READY;
		}
		// Only call the goal reached once the skill was trained this session,
		// so a pinned skill already past its target does not alert on login.
		if (isTargetReached(skill) && sessions.containsKey(skill))
		{
			return Status.TARGET_REACHED;
		}
		boolean recentActivity = lastXpGainMs > 0 && now - lastXpGainMs <= ACTIVITY_WINDOW_MS;
		if (!recentActivity)
		{
			return Status.READY;
		}
		if (config.inventoryFullAlert() && inventoryFull)
		{
			return Status.INVENTORY_FULL;
		}
		if (config.idleAlert() && now - lastActiveMs >= config.idleDelay() * 1000L)
		{
			return Status.IDLE;
		}
		return Status.SKILLING;
	}

	private void handleAlertTransition()
	{
		Status alert = alertStatus();
		if (alert == lastAlerted)
		{
			return;
		}
		lastAlerted = alert;
		if (alert == null || !config.notifierPing())
		{
			return;
		}
		Skill skill = getTrackedSkill();
		String name = skill == null ? "Skill" : skill.getName();
		switch (alert)
		{
			case IDLE:
				notifier.notify("[Airronscape AFK Skill Coach] You are idle. Click to resume " + name + ".");
				break;
			case INVENTORY_FULL:
				notifier.notify("[Airronscape AFK Skill Coach] Your inventory is full.");
				break;
			case TARGET_REACHED:
				notifier.notify("[Airronscape AFK Skill Coach] Goal reached: " + name + " level " + getTargetLevel(skill) + ".");
				break;
			default:
				break;
		}
	}

	/** The status that should raise a big alert, or null when nothing should alert. */
	Status alertStatus()
	{
		if (!loggedIn)
		{
			return null;
		}
		switch (status)
		{
			case IDLE:
				return config.idleAlert() ? Status.IDLE : null;
			case INVENTORY_FULL:
				return config.inventoryFullAlert() ? Status.INVENTORY_FULL : null;
			case TARGET_REACHED:
				return config.goalAlert() ? Status.TARGET_REACHED : null;
			default:
				return null;
		}
	}

	boolean isLoggedIn()
	{
		return loggedIn;
	}

	Status getStatus()
	{
		return status;
	}

	Skill getTrackedSkill()
	{
		Skill pinned = config.pinnedSkill().getSkill();
		return pinned != null ? pinned : autoSkill;
	}

	int getXp(Skill skill)
	{
		Integer xp = lastXp.get(skill);
		return xp != null ? xp : client.getSkillExperience(skill);
	}

	int getLevel(Skill skill)
	{
		return Math.min(99, Experience.getLevelForXp(Math.max(0, getXp(skill))));
	}

	int getTargetLevel(Skill skill)
	{
		int target = config.targetLevel();
		if (target <= 0)
		{
			return Math.min(99, getLevel(skill) + 1);
		}
		return Math.min(99, target);
	}

	boolean isTargetReached(Skill skill)
	{
		int xp = getXp(skill);
		int target = config.targetLevel();
		if (target <= 0)
		{
			return Experience.getLevelForXp(Math.max(0, xp)) >= 99;
		}
		return xp >= Experience.getXpForLevel(target);
	}

	/** Progress from the start of the current level toward the target level, 0..1. */
	double getProgress(Skill skill)
	{
		if (isTargetReached(skill))
		{
			return 1.0;
		}
		int xp = getXp(skill);
		int level = getLevel(skill);
		int start = Experience.getXpForLevel(level);
		int end = Experience.getXpForLevel(getTargetLevel(skill));
		if (end <= start)
		{
			return 0.0;
		}
		return Math.max(0.0, Math.min(1.0, (xp - start) / (double) (end - start)));
	}

	int getXpLeft(Skill skill)
	{
		if (isTargetReached(skill))
		{
			return 0;
		}
		return Math.max(0, Experience.getXpForLevel(getTargetLevel(skill)) - getXp(skill));
	}

	/** Live XP/hr over the rolling session window, or -1 when not enough data yet. */
	double getXpPerHour(Skill skill)
	{
		Session s = sessions.get(skill);
		if (s == null)
		{
			return -1;
		}
		long now = System.currentTimeMillis();
		s.trim(now);
		long windowStart = Math.max(s.startMs, now - XP_WINDOW_MS);
		long elapsed = now - windowStart;
		if (elapsed < MIN_RATE_MS)
		{
			return -1;
		}
		int gained = 0;
		for (Gain g : s.gains)
		{
			if (g.timeMs >= windowStart)
			{
				gained += g.amount;
			}
		}
		return gained * 3600000.0 / elapsed;
	}

	private static final class Gain
	{
		final long timeMs;
		final int amount;

		Gain(long timeMs, int amount)
		{
			this.timeMs = timeMs;
			this.amount = amount;
		}
	}

	private static final class Session
	{
		final long startMs;
		final int startXp;
		final Deque<Gain> gains = new ArrayDeque<>();

		Session(long startMs, int startXp)
		{
			this.startMs = startMs;
			this.startXp = startXp;
		}

		void add(long now, int amount, int totalXp)
		{
			gains.addLast(new Gain(now, amount));
			trim(now);
		}

		void trim(long now)
		{
			// Keep one extra window of history so the rolling rate stays smooth.
			long cutoff = now - XP_WINDOW_MS;
			Iterator<Gain> it = gains.iterator();
			while (it.hasNext())
			{
				if (it.next().timeMs < cutoff)
				{
					it.remove();
				}
				else
				{
					break;
				}
			}
		}
	}
}
