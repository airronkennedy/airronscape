package com.airronscape.firstperson;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Renderable;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.Hooks;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Airronscape First Person",
	description = "True eye-level first-person perspective camera with Skyrim-style center crosshair and target prompt, animated first-person arms, Sailing boat support, and instant F8 toggle.",
	tags = {"airronscape", "first", "person", "camera", "pov", "arms", "crosshair", "controller", "gamepad"}
)
public class FirstPersonPlugin extends Plugin
{
	private static final int FULL_CIRCLE_14 = 16384;
	private static final int HALF_CIRCLE_14 = 8192;
	private static final int MAX_PITCH_14 = 4096;
	private static final int DEFAULT_FREE_CAMERA_SPEED = 12;
	private static final int HORIZON_PITCH_14 = 220;
	private static final int STEEP_PITCH_THRESHOLD_14 = 900;
	private static final double CROSSHAIR_PROXIMITY_PX = 28.0;

	public static final class CrosshairState
	{
		static final CrosshairState EMPTY = new CrosshairState(false, false, false, "", "");

		final boolean hasTarget;
		final boolean cursorNearCenter;
		final boolean menuOpen;
		final String option;
		final String target;

		CrosshairState(boolean hasTarget, boolean cursorNearCenter, boolean menuOpen, String option, String target)
		{
			this.hasTarget = hasTarget;
			this.cursorNearCenter = cursorNearCenter;
			this.menuOpen = menuOpen;
			this.option = option;
			this.target = target;
		}
	}

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private FirstPersonConfig config;

	@Inject
	private Hooks hooks;

	@Inject
	private KeyManager keyManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private FirstPersonOverlay overlay;

	@Inject
	private FirstPersonHandsOverlay handsOverlay;

	@Inject
	private FirstPersonCrosshairOverlay crosshairOverlay;

	private ControllerManager controllerManager;

	@Getter
	private volatile boolean active;

	@Getter
	private volatile double playerMoveSpeed;

	@Getter
	private volatile double playerStrafeSpeed;

	@Getter
	private volatile CrosshairState crosshairState = CrosshairState.EMPTY;

	private boolean hasPrevPlayerPos;
	private double prevPlayerX;
	private double prevPlayerY;

	private boolean appliedCameraState;
	private int savedPitchBeforeEnable = -1;

	private final Hooks.RenderableDrawListener drawListener = this::shouldDraw;

	private final HotkeyListener toggleListener = new HotkeyListener(() -> config.toggleHotkey())
	{
		@Override
		public void hotkeyPressed()
		{
			toggleFirstPerson();
		}
	};

	@Provides
	FirstPersonConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(FirstPersonConfig.class);
	}

	@Override
	protected void startUp()
	{
		controllerManager = new ControllerManager(client, this, config);
		controllerManager.startUp();

		keyManager.registerKeyListener(toggleListener);
		hooks.registerRenderableDrawListener(drawListener);
		overlayManager.add(handsOverlay);
		overlayManager.add(crosshairOverlay);
		overlayManager.add(overlay);

		if (config.startEnabled())
		{
			activate();
		}
	}

	@Override
	protected void shutDown()
	{
		if (controllerManager != null)
		{
			controllerManager.shutDown();
		}
		keyManager.unregisterKeyListener(toggleListener);
		hooks.unregisterRenderableDrawListener(drawListener);
		overlayManager.remove(handsOverlay);
		overlayManager.remove(crosshairOverlay);
		overlayManager.remove(overlay);
		hasPrevPlayerPos = false;
		playerMoveSpeed = 0.0;
		playerStrafeSpeed = 0.0;
		crosshairState = CrosshairState.EMPTY;
		deactivate();
	}

	public boolean isControllerConnected()
	{
		return controllerManager != null && controllerManager.isControllerConnected();
	}

	public void toggleFirstPerson()
	{
		if (active)
		{
			deactivate();
		}
		else
		{
			activate();
		}
	}

	private void activate()
	{
		active = true;
		hasPrevPlayerPos = false;
		clientThread.invokeLater(() ->
		{
			if (!active)
			{
				return;
			}
			applyFreeCameraState(true);
			updateFirstPersonCamera(false);
			updateCrosshairState();
		});
	}

	private void deactivate()
	{
		active = false;
		crosshairState = CrosshairState.EMPTY;
		clientThread.invokeLater(this::restoreThirdPersonCamera);
	}

	private void applyFreeCameraState(boolean isInitialEnable)
	{
		client.setCameraPitchRelaxerEnabled(true);
		client.setFreeCameraSpeed(0);
		client.setCameraMode(1);
		appliedCameraState = true;

		if (isInitialEnable && config.levelPitchOnEnable() && client.getGameState() == GameState.LOGGED_IN)
		{
			int currentPitch = client.getCameraPitchTarget();
			if (currentPitch > STEEP_PITCH_THRESHOLD_14)
			{
				savedPitchBeforeEnable = currentPitch;
				client.setCameraPitchTarget(HORIZON_PITCH_14);
			}
		}
	}

	private void restoreThirdPersonCamera()
	{
		if (!appliedCameraState)
		{
			return;
		}
		client.setCameraMode(0);
		client.setFreeCameraSpeed(DEFAULT_FREE_CAMERA_SPEED);
		client.setCameraPitchRelaxerEnabled(false);

		if (savedPitchBeforeEnable >= 0 && client.getGameState() == GameState.LOGGED_IN)
		{
			client.setCameraPitchTarget(savedPitchBeforeEnable);
		}
		savedPitchBeforeEnable = -1;
		appliedCameraState = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN && active)
		{
			hasPrevPlayerPos = false;
			applyFreeCameraState(false);
		}
		else if (event.getGameState() != GameState.LOGGED_IN)
		{
			crosshairState = CrosshairState.EMPTY;
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (!active || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		if (config.autoAlignCamera())
		{
			alignCameraBehindPlayer();
		}

		updateFirstPersonCamera(true);
		updateCrosshairState();
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		if (controllerManager != null)
		{
			controllerManager.poll();
		}

		if (!active || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		updateFirstPersonCamera(false);
		updateCrosshairState();
	}

	private void updateCrosshairState()
	{
		int vw = client.getViewportWidth();
		int vh = client.getViewportHeight();
		if (vw <= 0 || vh <= 0)
		{
			crosshairState = CrosshairState.EMPTY;
			return;
		}

		int cx = client.getViewportXOffset() + vw / 2;
		int cy = client.getViewportYOffset() + vh / 2;
		Point mousePos = client.getMouseCanvasPosition();
		boolean nearCenter = mousePos != null
			&& Math.hypot(mousePos.getX() - cx, mousePos.getY() - cy) <= CROSSHAIR_PROXIMITY_PX;
		boolean menuOpen = client.isMenuOpen();

		if (!nearCenter || menuOpen)
		{
			crosshairState = new CrosshairState(false, nearCenter, menuOpen, "", "");
			return;
		}

		MenuEntry[] entries = client.getMenuEntries();
		if (entries == null || entries.length == 0)
		{
			crosshairState = new CrosshairState(false, true, false, "", "");
			return;
		}

		MenuEntry top = entries[entries.length - 1];
		if (top == null)
		{
			crosshairState = new CrosshairState(false, true, false, "", "");
			return;
		}

		MenuAction type = top.getType();
		if (type == MenuAction.CANCEL || type == MenuAction.WALK)
		{
			crosshairState = new CrosshairState(false, true, false, "", "");
			return;
		}

		String option = top.getOption() != null ? Text.removeTags(top.getOption()).trim() : "";
		String target = top.getTarget() != null ? Text.removeTags(top.getTarget()).trim() : "";
		if (option.isEmpty() || "Walk here".equalsIgnoreCase(option) || "Cancel".equalsIgnoreCase(option))
		{
			crosshairState = new CrosshairState(false, true, false, "", "");
			return;
		}

		crosshairState = new CrosshairState(true, true, false, option, target);
	}

	private void alignCameraBehindPlayer()
	{
		Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null)
		{
			return;
		}

		int orientation = localPlayer.getCurrentOrientation();
		int desiredYaw = ((1024 - orientation) & 2047) * 8;
		int currentYaw = client.getCameraYawTarget() & (FULL_CIRCLE_14 - 1);

		int delta = desiredYaw - currentYaw;
		if (delta > HALF_CIRCLE_14)
		{
			delta -= FULL_CIRCLE_14;
		}
		else if (delta < -HALF_CIRCLE_14)
		{
			delta += FULL_CIRCLE_14;
		}

		if (Math.abs(delta) < 16)
		{
			return;
		}

		double factor = config.autoAlignSpeed() / 100.0;
		int step = (int) Math.round(delta * factor);
		if (step == 0)
		{
			step = delta > 0 ? 1 : -1;
		}

		int nextYaw = (currentYaw + step) & (FULL_CIRCLE_14 - 1);
		client.setCameraYawTarget(nextYaw);
	}

	private void updateFirstPersonCamera(boolean sampleVelocity)
	{
		Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null)
		{
			return;
		}

		LocalPoint lp = localPlayer.getLocalLocation();
		WorldView topLevel = client.getTopLevelWorldView();
		if (lp == null || topLevel == null)
		{
			return;
		}

		if (client.getCameraMode() != 1)
		{
			applyFreeCameraState(false);
		}

		LocalPoint mainWorldPoint = lp;
		int groundHeight;
		if (lp.getWorldView() != WorldView.TOPLEVEL)
		{
			WorldEntity worldEntity = topLevel.worldEntities().byIndex(lp.getWorldView());
			if (worldEntity != null)
			{
				LocalPoint transformed = worldEntity.transformToMainWorld(lp);
				if (transformed != null)
				{
					mainWorldPoint = transformed;
				}
			}
			WorldView subView = client.getWorldView(lp.getWorldView());
			int plane = subView != null ? subView.getPlane() : topLevel.getPlane();
			groundHeight = Perspective.getTileHeight(client, lp, plane);
		}
		else
		{
			groundHeight = Perspective.getTileHeight(client, lp, topLevel.getPlane());
		}

		int yaw = client.getCameraYaw();
		int pitch = Math.max(0, Math.min(MAX_PITCH_14, client.getCameraPitch()));

		double yawRad = (yaw * (2.0 * Math.PI) / FULL_CIRCLE_14) - Math.PI;
		double pitchRad = pitch * (2.0 * Math.PI) / FULL_CIRCLE_14;

		double sinYaw = Math.sin(yawRad);
		double cosYaw = Math.cos(yawRad);
		double sinPitch = Math.sin(pitchRad);
		double cosPitch = Math.cos(pitchRad);

		double curX = mainWorldPoint.getX();
		double curY = mainWorldPoint.getY();
		if (sampleVelocity)
		{
			if (hasPrevPlayerPos)
			{
				double dx = curX - prevPlayerX;
				double dy = curY - prevPlayerY;
				double dist = Math.hypot(dx, dy);
				if (dist < 512.0)
				{
					// Right vector (90 deg clockwise from forward = (sinYaw, -cosYaw)) is (-cosYaw, -sinYaw)
					playerMoveSpeed = dist;
					playerStrafeSpeed = dx * (-cosYaw) + dy * (-sinYaw);
				}
				else
				{
					playerMoveSpeed = 0.0;
					playerStrafeSpeed = 0.0;
				}
			}
			prevPlayerX = curX;
			prevPlayerY = curY;
			hasPrevPlayerPos = true;
		}

		double forward = config.forwardOffset();
		double eyeX = curX + forward * sinYaw;
		double eyeY = groundHeight - config.eyeHeightOffset();
		double eyeZ = curY - forward * cosYaw;

		// OSRS free-camera orbit distance: D(pitch) = 750 + 0.46875 * pitch
		double orbitDistance = 750.0 + 0.46875 * pitch;

		double focalX = eyeX + orbitDistance * cosPitch * sinYaw;
		double focalY = eyeY + orbitDistance * sinPitch;
		double focalZ = eyeZ - orbitDistance * cosPitch * cosYaw;

		client.setCameraFocalPointX((float) focalX);
		client.setCameraFocalPointY((float) focalY);
		client.setCameraFocalPointZ((float) focalZ);
	}

	private boolean shouldDraw(Renderable renderable, boolean drawingUI)
	{
		if (!active)
		{
			return true;
		}

		Player local = client.getLocalPlayer();
		if (local == null)
		{
			return true;
		}

		if (renderable == local)
		{
			return drawingUI ? !config.hideOwn2D() : !config.hideOwnCharacter();
		}

		if (config.hideOwnPet() && renderable instanceof NPC)
		{
			NPC npc = (NPC) renderable;
			NPCComposition comp = npc.getComposition();
			if (comp != null && comp.isFollower() && npc.getInteracting() == local)
			{
				return false;
			}
		}

		return true;
	}
}
