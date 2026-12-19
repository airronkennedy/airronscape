package com.airronscape.controller;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.win32.StdCallLibrary;
import java.awt.Canvas;
import java.awt.Dimension;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;

/**
 * Polls a Windows XInput controller and translates its state into manual input,
 * Skyrim-style viewport-center Crosshair Aim, and optional repeat left-clicking.
 * Input is only sent while the RuneLite window has OS focus.
 */
@Slf4j
@Singleton
public class ControllerManager
{
	private static final int ERROR_SUCCESS = 0;
	private static final int FULL_CIRCLE_14 = 16384;
	private static final int MAX_PITCH_14 = 4096;
	private static final int TRIGGER_THRESHOLD = 30;
	private static final int BUTTON_COUNT = 16;

	private static final long REPEAT_MIN_MS = 3000L;
	private static final long REPEAT_MAX_MS = 3500L;

	// Button order: A, B, X, Y, LB, RB, LT, RT, L3, R3, Start, Back, DUp, DRight, DDown, DLeft
	private static final int BTN_DPAD_UP = 0x0001;
	private static final int BTN_DPAD_DOWN = 0x0002;
	private static final int BTN_DPAD_LEFT = 0x0004;
	private static final int BTN_DPAD_RIGHT = 0x0008;
	private static final int BTN_START = 0x0010;
	private static final int BTN_BACK = 0x0020;
	private static final int BTN_LEFT_THUMB = 0x0040;
	private static final int BTN_RIGHT_THUMB = 0x0080;
	private static final int BTN_LB = 0x0100;
	private static final int BTN_RB = 0x0200;
	private static final int BTN_A = 0x1000;
	private static final int BTN_B = 0x2000;
	private static final int BTN_X = 0x4000;
	private static final int BTN_Y = 0x8000;

	public interface XInputLibrary extends StdCallLibrary
	{
		int XInputGetState(int dwUserIndex, XInputState pState);
	}

	@Structure.FieldOrder({"wButtons", "bLeftTrigger", "bRightTrigger", "sThumbLX", "sThumbLY", "sThumbRX", "sThumbRY"})
	public static class XInputGamepad extends Structure
	{
		public short wButtons;
		public byte bLeftTrigger;
		public byte bRightTrigger;
		public short sThumbLX;
		public short sThumbLY;
		public short sThumbRX;
		public short sThumbRY;
	}

	@Structure.FieldOrder({"dwPacketNumber", "Gamepad"})
	public static class XInputState extends Structure
	{
		public int dwPacketNumber;
		public XInputGamepad Gamepad = new XInputGamepad();
	}

	private final Client client;
	private final AirronscapeControllerConfig config;

	private XInputLibrary xinput;
	private final XInputState state = new XInputState();
	private Robot robot;
	private boolean available;
	private boolean initialized;

	private int activeUserIndex = -1;
	private long lastScanNanos = 0L;
	private long lastPollNanos = 0L;

	@Getter
	private volatile boolean controllerConnected;

	@Getter
	private volatile boolean cursorLocked;

	@Getter
	private volatile boolean crosshairAim;

	@Getter
	private volatile boolean repeatClickActive;

	private final boolean[] prevDown = new boolean[BUTTON_COUNT];
	// Held controller buttons currently driving each mouse mask / key code.
	private final Map<Integer, Integer> heldMouse = new HashMap<>();
	private final Map<Integer, Integer> heldKeys = new HashMap<>();

	// Drop Item: a pending Shift + Left Click sequence, advanced one step per poll so the
	// game sees Shift held before the click and the click finished before Shift is released.
	private static final int DROP_IDLE = 0;
	private static final int DROP_SHIFT_DOWN = 1;
	private static final int DROP_CLICK_DOWN = 2;
	private int dropStage = DROP_IDLE;

	// Repeat Left Click: non-blocking 2-step click driven by poll timestamps.
	private static final int REPEAT_IDLE = 0;
	private static final int REPEAT_CLICK_DOWN = 1;
	private int repeatClickStage = REPEAT_IDLE;
	private long nextRepeatClickNanos = 0L;

	private double yawRemainder;
	private double pitchRemainder;
	private double cursorAccumX;
	private double cursorAccumY;

	@Inject
	public ControllerManager(Client client, AirronscapeControllerConfig config)
	{
		this.client = client;
		this.config = config;
	}

	public void startUp()
	{
		if (initialized)
		{
			return;
		}
		initialized = true;
		cursorLocked = config.cursorLockEnabled();
		crosshairAim = config.crosshairAimEnabled();
		repeatClickActive = false;
		repeatClickStage = REPEAT_IDLE;

		String os = System.getProperty("os.name", "").toLowerCase();
		if (!os.contains("win"))
		{
			available = false;
			return;
		}

		for (String dll : new String[] {"xinput1_4", "xinput9_1_0", "xinput1_3"})
		{
			try
			{
				xinput = Native.load(dll, XInputLibrary.class);
				break;
			}
			catch (Throwable ignored)
			{
			}
		}
		if (xinput == null)
		{
			available = false;
			return;
		}

		try
		{
			robot = new Robot();
			available = true;
		}
		catch (Throwable t)
		{
			log.debug("Controller Robot unavailable: {}", t.getMessage());
			available = false;
		}
	}

	public void shutDown()
	{
		releaseAllInputs();
		controllerConnected = false;
		activeUserIndex = -1;
		lastPollNanos = 0L;
		initialized = false;
		resetPrev();
	}

	public void setCursorLocked(boolean locked)
	{
		cursorLocked = locked;
	}

	public void setCrosshairAim(boolean enabled)
	{
		crosshairAim = enabled;
	}

	/**
	 * Flips Crosshair Aim and returns the new state. Turning it on clears cursor lock so the
	 * aim state is never silently blocked by a lock.
	 */
	public boolean toggleCrosshairAim()
	{
		crosshairAim = !crosshairAim;
		if (crosshairAim)
		{
			cursorLocked = false;
		}
		return crosshairAim;
	}

	public void poll()
	{
		if (!available)
		{
			return;
		}

		long now = System.nanoTime();
		double dt = lastPollNanos == 0L ? 0.016 : (now - lastPollNanos) / 1_000_000_000.0;
		lastPollNanos = now;
		dt = Math.max(0.001, Math.min(0.05, dt));

		if (!readController(now))
		{
			releaseAllInputs();
			controllerConnected = false;
			resetPrev();
			return;
		}
		controllerConnected = true;

		boolean[] down = readButtons();

		if (!isWindowFocused())
		{
			// Never send input while unfocused; disarm repeat click and treat current buttons
			// as already seen so a button held across focus gain does not fire.
			releaseAllInputs();
			System.arraycopy(down, 0, prevDown, 0, BUTTON_COUNT);
			return;
		}

		advanceDrop();
		advanceRepeatClick(now);

		ControllerAction[] bindings = readBindings();
		boolean precision = false;

		for (int i = 0; i < BUTTON_COUNT; i++)
		{
			boolean isDown = down[i];
			boolean wasDown = prevDown[i];
			ControllerAction action = bindings[i] == null ? ControllerAction.NONE : bindings[i];

			if (action.getKind() == ControllerAction.Kind.PRECISION)
			{
				precision |= isDown;
			}

			if (isDown && !wasDown)
			{
				pressAction(action, now);
			}
			else if (!isDown && wasDown)
			{
				releaseAction(action);
			}
			prevDown[i] = isDown;
		}

		double deadzone = config.stickDeadzone() / 100.0;
		double[] left = applyRadialDeadzone(state.Gamepad.sThumbLX / 32767.0, state.Gamepad.sThumbLY / 32767.0, deadzone);
		double[] right = applyRadialDeadzone(state.Gamepad.sThumbRX / 32767.0, state.Gamepad.sThumbRY / 32767.0, deadzone);

		boolean loggedIn = client.getGameState() == GameState.LOGGED_IN;
		// Safety guard: only ever move the cursor while a controller is actually connected,
		// the window has focus, the player is logged in, and no right-click menu is open.
		boolean snapCrosshair = crosshairAim && controllerConnected && isWindowFocused()
			&& !cursorLocked && loggedIn && !client.isMenuOpen();

		if (snapCrosshair)
		{
			cursorAccumX = 0.0;
			cursorAccumY = 0.0;
			snapCursorToViewportCenter();
		}
		else
		{
			// Cursor: sticks in Mouse Cursor mode. While locked, stick movement is ignored
			// entirely so the cursor stays parked (e.g. on High Alchemy) while buttons are tapped.
			double cx = 0.0;
			double cy = 0.0;
			if (config.leftStickMode() == StickMode.MOUSE_CURSOR)
			{
				cx += left[0];
				cy += -left[1];
			}
			if (config.rightStickMode() == StickMode.MOUSE_CURSOR)
			{
				cx += right[0];
				cy += -right[1];
			}
			if (cursorLocked)
			{
				cursorAccumX = 0.0;
				cursorAccumY = 0.0;
			}
			else if (cx != 0.0 || cy != 0.0)
			{
				double mag = Math.hypot(cx, cy);
				if (mag > 1.0)
				{
					cx /= mag;
					cy /= mag;
				}
				double speed = config.cursorSpeed();
				if (precision)
				{
					speed *= config.precisionMultiplier() / 100.0;
				}
				moveCursor(cx, cy, speed, dt);
			}
		}

		// Camera look: sticks in Camera Look mode.
		if (loggedIn)
		{
			double lx = 0.0;
			double ly = 0.0;
			if (config.leftStickMode() == StickMode.CAMERA_LOOK)
			{
				lx += left[0];
				ly += left[1];
			}
			if (config.rightStickMode() == StickMode.CAMERA_LOOK)
			{
				lx += right[0];
				ly += right[1];
			}
			if (lx != 0.0 || ly != 0.0)
			{
				applyCameraLook(Math.max(-1.0, Math.min(1.0, lx)), Math.max(-1.0, Math.min(1.0, ly)), dt);
			}
		}
	}

	private boolean[] readButtons()
	{
		int b = state.Gamepad.wButtons & 0xFFFF;
		boolean[] down = new boolean[BUTTON_COUNT];
		down[0] = (b & BTN_A) != 0;
		down[1] = (b & BTN_B) != 0;
		down[2] = (b & BTN_X) != 0;
		down[3] = (b & BTN_Y) != 0;
		down[4] = (b & BTN_LB) != 0;
		down[5] = (b & BTN_RB) != 0;
		down[6] = (state.Gamepad.bLeftTrigger & 0xFF) >= TRIGGER_THRESHOLD;
		down[7] = (state.Gamepad.bRightTrigger & 0xFF) >= TRIGGER_THRESHOLD;
		down[8] = (b & BTN_LEFT_THUMB) != 0;
		down[9] = (b & BTN_RIGHT_THUMB) != 0;
		down[10] = (b & BTN_START) != 0;
		down[11] = (b & BTN_BACK) != 0;
		down[12] = (b & BTN_DPAD_UP) != 0;
		down[13] = (b & BTN_DPAD_RIGHT) != 0;
		down[14] = (b & BTN_DPAD_DOWN) != 0;
		down[15] = (b & BTN_DPAD_LEFT) != 0;
		return down;
	}

	private ControllerAction[] readBindings()
	{
		return new ControllerAction[] {
			config.bindA(), config.bindB(), config.bindX(), config.bindY(),
			config.bindLB(), config.bindRB(), config.bindLT(), config.bindRT(),
			config.bindL3(), config.bindR3(), config.bindStart(), config.bindBack(),
			config.bindDpadUp(), config.bindDpadRight(), config.bindDpadDown(), config.bindDpadLeft()
		};
	}

	private void pressAction(ControllerAction action, long nowNanos)
	{
		switch (action.getKind())
		{
			case MOUSE:
			{
				pressMouseRef(action.getCode());
				break;
			}
			case KEY:
			{
				pressKeyRef(action.getCode());
				break;
			}
			case SCROLL:
				// One scroll step per button press; holding never repeats.
				robot.mouseWheel(action.getCode());
				break;
			case CROSSHAIR_AIM:
				toggleCrosshairAim();
				break;
			case CURSOR_LOCK:
				cursorLocked = !cursorLocked;
				break;
			case DROP:
				// Edge-triggered: one drop per press, holding never repeats. Ignored while a
				// previous drop sequence is still finishing.
				if (dropStage == DROP_IDLE)
				{
					startDrop();
				}
				break;
			case REPEAT_CLICK:
				if (repeatClickActive)
				{
					stopRepeatClick();
				}
				else
				{
					startRepeatClick(nowNanos);
				}
				break;
			default:
				break;
		}
	}

	private void releaseAction(ControllerAction action)
	{
		switch (action.getKind())
		{
			case MOUSE:
				releaseMouseRef(action.getCode());
				break;
			case KEY:
				releaseKeyRef(action.getCode());
				break;
			default:
				break;
		}
	}

	private void pressMouseRef(int mask)
	{
		int count = heldMouse.getOrDefault(mask, 0);
		if (count == 0 && robot != null)
		{
			robot.mousePress(mask);
		}
		heldMouse.put(mask, count + 1);
	}

	private void releaseMouseRef(int mask)
	{
		int count = heldMouse.getOrDefault(mask, 0);
		if (count <= 1)
		{
			if (count == 1 && robot != null)
			{
				robot.mouseRelease(mask);
			}
			heldMouse.remove(mask);
		}
		else
		{
			heldMouse.put(mask, count - 1);
		}
	}

	private void pressKeyRef(int code)
	{
		int count = heldKeys.getOrDefault(code, 0);
		if (count == 0 && robot != null)
		{
			robot.keyPress(code);
		}
		heldKeys.put(code, count + 1);
	}

	private void releaseKeyRef(int code)
	{
		int count = heldKeys.getOrDefault(code, 0);
		if (count <= 1)
		{
			if (count == 1 && robot != null)
			{
				robot.keyRelease(code);
			}
			heldKeys.remove(code);
		}
		else
		{
			heldKeys.put(code, count - 1);
		}
	}

	private void startRepeatClick(long nowNanos)
	{
		repeatClickActive = true;
		repeatClickStage = REPEAT_IDLE;
		nextRepeatClickNanos = nowNanos;
	}

	private void advanceRepeatClick(long nowNanos)
	{
		if (!repeatClickActive || robot == null)
		{
			return;
		}
		int mask = InputEvent.BUTTON1_DOWN_MASK;
		if (repeatClickStage == REPEAT_CLICK_DOWN)
		{
			releaseMouseRef(mask);
			long delayMs = ThreadLocalRandom.current().nextLong(REPEAT_MIN_MS, REPEAT_MAX_MS + 1L);
			nextRepeatClickNanos = nowNanos + delayMs * 1_000_000L;
			repeatClickStage = REPEAT_IDLE;
			return;
		}
		if (nowNanos >= nextRepeatClickNanos)
		{
			pressMouseRef(mask);
			repeatClickStage = REPEAT_CLICK_DOWN;
		}
	}

	private void stopRepeatClick()
	{
		if (repeatClickStage == REPEAT_CLICK_DOWN)
		{
			releaseMouseRef(InputEvent.BUTTON1_DOWN_MASK);
		}
		repeatClickStage = REPEAT_IDLE;
		repeatClickActive = false;
		nextRepeatClickNanos = 0L;
	}

	private void startDrop()
	{
		pressKeyRef(KeyEvent.VK_SHIFT);
		dropStage = DROP_SHIFT_DOWN;
	}

	/**
	 * Advances a pending drop by one step. Called once per poll while focused;
	 * releaseAllInputs cancels a pending sequence so Shift or the mouse is never left stuck.
	 */
	private void advanceDrop()
	{
		if (dropStage == DROP_IDLE || robot == null)
		{
			return;
		}
		int mask = InputEvent.BUTTON1_DOWN_MASK;
		if (dropStage == DROP_SHIFT_DOWN)
		{
			pressMouseRef(mask);
			dropStage = DROP_CLICK_DOWN;
			return;
		}
		// DROP_CLICK_DOWN: finish the click, then release Shift.
		releaseMouseRef(mask);
		releaseKeyRef(KeyEvent.VK_SHIFT);
		dropStage = DROP_IDLE;
	}

	private void cancelDrop()
	{
		if (dropStage == DROP_IDLE)
		{
			return;
		}
		releaseKeyRef(KeyEvent.VK_SHIFT);
		if (dropStage == DROP_CLICK_DOWN)
		{
			releaseMouseRef(InputEvent.BUTTON1_DOWN_MASK);
		}
		dropStage = DROP_IDLE;
	}

	private void releaseAllInputs()
	{
		stopRepeatClick();
		cancelDrop();

		if (robot != null)
		{
			for (Map.Entry<Integer, Integer> e : heldMouse.entrySet())
			{
				if (e.getValue() > 0)
				{
					robot.mouseRelease(e.getKey());
				}
			}
			for (Map.Entry<Integer, Integer> e : heldKeys.entrySet())
			{
				if (e.getValue() > 0)
				{
					robot.keyRelease(e.getKey());
				}
			}
		}
		heldMouse.clear();
		heldKeys.clear();
	}

	private boolean readController(long nowNanos)
	{
		try
		{
			int forced = config.controllerSlot().getIndex();
			if (forced >= 0)
			{
				activeUserIndex = forced;
				return xinput.XInputGetState(forced, state) == ERROR_SUCCESS;
			}

			if (activeUserIndex >= 0)
			{
				if (xinput.XInputGetState(activeUserIndex, state) == ERROR_SUCCESS)
				{
					return true;
				}
				activeUserIndex = -1;
			}

			if (nowNanos - lastScanNanos < 1_250_000_000L)
			{
				return false;
			}
			lastScanNanos = nowNanos;

			for (int i = 0; i < 4; i++)
			{
				if (xinput.XInputGetState(i, state) == ERROR_SUCCESS)
				{
					activeUserIndex = i;
					return true;
				}
			}
		}
		catch (Throwable t)
		{
			log.debug("XInput poll failed, disabling controller support: {}", t.getMessage());
			available = false;
		}
		return false;
	}

	private boolean isWindowFocused()
	{
		Canvas canvas = client.getCanvas();
		if (canvas == null || !canvas.isShowing())
		{
			return false;
		}
		if (canvas.isFocusOwner())
		{
			return true;
		}
		Window window = SwingUtilities.getWindowAncestor(canvas);
		return window != null && window.isFocused();
	}

	private Point getViewportCenterOnScreen(Canvas canvas)
	{
		int vw = client.getViewportWidth();
		int vh = client.getViewportHeight();
		if (vw <= 0 || vh <= 0)
		{
			return null;
		}

		Point origin;
		try
		{
			origin = canvas.getLocationOnScreen();
		}
		catch (Throwable ignored)
		{
			return null;
		}

		double canvasX = client.getViewportXOffset() + vw / 2.0;
		double canvasY = client.getViewportYOffset() + vh / 2.0;

		if (client.isStretchedEnabled())
		{
			Dimension stretched = client.getStretchedDimensions();
			Dimension real = client.getRealDimensions();
			if (stretched != null && real != null && real.width > 0 && real.height > 0)
			{
				canvasX *= stretched.width / (double) real.width;
				canvasY *= stretched.height / (double) real.height;
			}
		}

		int targetX = origin.x + (int) Math.round(canvasX);
		int targetY = origin.y + (int) Math.round(canvasY);
		return new Point(targetX, targetY);
	}

	private void snapCursorToViewportCenter()
	{
		Canvas canvas = client.getCanvas();
		if (canvas == null || !canvas.isShowing() || robot == null)
		{
			return;
		}
		Point center = getViewportCenterOnScreen(canvas);
		if (center == null)
		{
			return;
		}
		PointerInfo pointerInfo = MouseInfo.getPointerInfo();
		if (pointerInfo != null)
		{
			Point cur = pointerInfo.getLocation();
			if (cur.x == center.x && cur.y == center.y)
			{
				return;
			}
		}
		robot.mouseMove(center.x, center.y);
	}

	private void moveCursor(double normX, double normY, double speed, double dt)
	{
		Canvas canvas = client.getCanvas();
		if (canvas == null || !canvas.isShowing() || robot == null)
		{
			return;
		}
		PointerInfo pointerInfo = MouseInfo.getPointerInfo();
		if (pointerInfo == null)
		{
			return;
		}
		Point mouseLoc = pointerInfo.getLocation();
		Point origin;
		try
		{
			origin = canvas.getLocationOnScreen();
		}
		catch (Throwable ignored)
		{
			return;
		}

		int minX = origin.x + 2;
		int minY = origin.y + 2;
		int maxX = origin.x + Math.max(4, canvas.getWidth() - 3);
		int maxY = origin.y + Math.max(4, canvas.getHeight() - 3);

		// If the cursor started outside the focused RuneLite canvas, bring it to viewport center
		// so the stick responds immediately instead of appearing stuck.
		if (mouseLoc.x < origin.x || mouseLoc.x > origin.x + canvas.getWidth()
			|| mouseLoc.y < origin.y || mouseLoc.y > origin.y + canvas.getHeight())
		{
			Point center = getViewportCenterOnScreen(canvas);
			if (center != null)
			{
				robot.mouseMove(
					Math.max(minX, Math.min(maxX, center.x)),
					Math.max(minY, Math.min(maxY, center.y))
				);
			}
			return;
		}

		cursorAccumX += normX * speed * dt;
		cursorAccumY += normY * speed * dt;

		int dx = (int) Math.round(cursorAccumX);
		int dy = (int) Math.round(cursorAccumY);
		if (dx == 0 && dy == 0)
		{
			return;
		}
		cursorAccumX -= dx;
		cursorAccumY -= dy;

		int nextX = Math.max(minX, Math.min(maxX, mouseLoc.x + dx));
		int nextY = Math.max(minY, Math.min(maxY, mouseLoc.y + dy));
		robot.mouseMove(nextX, nextY);
	}

	private void applyCameraLook(double normX, double normY, double dt)
	{
		double sensitivity = config.lookSensitivity() / 100.0;
		double yawSpeed = 5200.0 * sensitivity;
		double pitchSpeed = 3000.0 * sensitivity;

		yawRemainder += (-normX) * yawSpeed * dt;
		double pitchSign = config.invertCameraY() ? 1.0 : -1.0;
		pitchRemainder += (normY * pitchSign) * pitchSpeed * dt;

		int yawStep = (int) Math.round(yawRemainder);
		int pitchStep = (int) Math.round(pitchRemainder);
		yawRemainder -= yawStep;
		pitchRemainder -= pitchStep;

		if (yawStep != 0)
		{
			client.setCameraYawTarget((client.getCameraYawTarget() + yawStep) & (FULL_CIRCLE_14 - 1));
		}
		if (pitchStep != 0)
		{
			int nextPitch = Math.max(0, Math.min(MAX_PITCH_14, client.getCameraPitchTarget() + pitchStep));
			client.setCameraPitchTarget(nextPitch);
		}
	}

	private static double[] applyRadialDeadzone(double x, double y, double deadzone)
	{
		x = Math.max(-1.0, Math.min(1.0, x));
		y = Math.max(-1.0, Math.min(1.0, y));
		double mag = Math.hypot(x, y);
		if (mag <= deadzone)
		{
			return new double[] {0.0, 0.0};
		}
		double clamped = Math.min(1.0, mag);
		double scaled = (clamped - deadzone) / (1.0 - deadzone);
		double curved = Math.pow(scaled, 1.35);
		return new double[] {(x / mag) * curved, (y / mag) * curved};
	}

	private void resetPrev()
	{
		for (int i = 0; i < BUTTON_COUNT; i++)
		{
			prevDown[i] = false;
		}
	}
}
