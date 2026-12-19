package com.airronscape.firstperson;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.win32.StdCallLibrary;
import java.awt.Canvas;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Robot;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;

@Slf4j
public class ControllerManager
{
	private static final int ERROR_SUCCESS = 0;
	private static final int FULL_CIRCLE_14 = 16384;
	private static final int MAX_PITCH_14 = 4096;

	private static final int BTN_DPAD_UP = 0x0001;
	private static final int BTN_DPAD_DOWN = 0x0002;
	private static final int BTN_DPAD_LEFT = 0x0004;
	private static final int BTN_DPAD_RIGHT = 0x0008;
	private static final int BTN_BACK = 0x0020;
	private static final int BTN_RIGHT_THUMB = 0x0080;
	private static final int BTN_LB = 0x0100;
	private static final int BTN_RB = 0x0200;
	private static final int BTN_A = 0x1000;
	private static final int BTN_B = 0x2000;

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
	private final FirstPersonPlugin plugin;
	private final FirstPersonConfig config;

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

	private int prevButtons = 0;
	private boolean leftMouseHeld;
	private boolean rightMouseHeld;
	private boolean escHeld;
	private boolean f1Held;
	private boolean f2Held;
	private boolean f3Held;

	private double yawRemainder;
	private double pitchRemainder;
	private double cursorAccumX;
	private double cursorAccumY;

	public ControllerManager(Client client, FirstPersonPlugin plugin, FirstPersonConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
	}

	public void startUp()
	{
		if (initialized)
		{
			return;
		}
		initialized = true;

		String os = System.getProperty("os.name", "").toLowerCase();
		if (!os.contains("win"))
		{
			available = false;
			return;
		}

		String[] dlls = {"xinput1_4", "xinput9_1_0", "xinput1_3"};
		for (String dll : dlls)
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
		prevButtons = 0;
		lastPollNanos = 0L;
	}

	public void poll()
	{
		if (!available || !config.enableControllerSupport())
		{
			releaseAllInputs();
			controllerConnected = false;
			return;
		}

		long now = System.nanoTime();
		double dt = lastPollNanos == 0L ? 0.016 : (now - lastPollNanos) / 1_000_000_000.0;
		lastPollNanos = now;
		dt = Math.max(0.001, Math.min(0.05, dt));

		if (!readActiveController(now))
		{
			releaseAllInputs();
			controllerConnected = false;
			prevButtons = 0;
			return;
		}

		controllerConnected = true;

		if (!isWindowFocused())
		{
			releaseAllInputs();
			prevButtons = state.Gamepad.wButtons & 0xFFFF;
			return;
		}

		int buttons = state.Gamepad.wButtons & 0xFFFF;
		int pressed = buttons & ~prevButtons;
		int released = prevButtons & ~buttons;
		prevButtons = buttons;

		// R3 (Right Stick Click) or Back/View toggles First Person anytime
		if ((pressed & (BTN_RIGHT_THUMB | BTN_BACK)) != 0)
		{
			plugin.toggleFirstPerson();
		}

		// 1:1 Mouse buttons: A = Left Click, B = Right Click
		if ((pressed & BTN_A) != 0 && !leftMouseHeld)
		{
			robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
			leftMouseHeld = true;
		}
		else if ((released & BTN_A) != 0 && leftMouseHeld)
		{
			robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
			leftMouseHeld = false;
		}

		if ((pressed & BTN_B) != 0 && !rightMouseHeld)
		{
			robot.mousePress(InputEvent.BUTTON3_DOWN_MASK);
			rightMouseHeld = true;
		}
		else if ((released & BTN_B) != 0 && rightMouseHeld)
		{
			robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
			rightMouseHeld = false;
		}

		// 1:1 LB / RB zoom / FOV step
		if ((pressed & BTN_LB) != 0)
		{
			robot.mouseWheel(2);
		}
		if ((pressed & BTN_RB) != 0)
		{
			robot.mouseWheel(-2);
		}

		// 1:1 D-Pad quick tab keys
		escHeld = handleKeyButton(pressed, released, BTN_DPAD_UP, KeyEvent.VK_ESCAPE, escHeld);
		f1Held = handleKeyButton(pressed, released, BTN_DPAD_RIGHT, KeyEvent.VK_F1, f1Held);
		f2Held = handleKeyButton(pressed, released, BTN_DPAD_DOWN, KeyEvent.VK_F2, f2Held);
		f3Held = handleKeyButton(pressed, released, BTN_DPAD_LEFT, KeyEvent.VK_F3, f3Held);

		double deadzone = config.stickDeadzone() / 100.0;

		// Left Stick -> smooth 1:1 mouse cursor movement clamped to RuneLite canvas
		double[] leftStick = applyRadialDeadzone(
			state.Gamepad.sThumbLX / 32767.0,
			state.Gamepad.sThumbLY / 32767.0,
			deadzone
		);
		if (leftStick[0] != 0.0 || leftStick[1] != 0.0)
		{
			moveCursor(leftStick[0], -leftStick[1], dt);
		}

		// Right Stick -> smooth 360-degree camera look
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			double[] rightStick = applyRadialDeadzone(
				state.Gamepad.sThumbRX / 32767.0,
				state.Gamepad.sThumbRY / 32767.0,
				deadzone
			);
			if (rightStick[0] != 0.0 || rightStick[1] != 0.0)
			{
				applyCameraLook(rightStick[0], rightStick[1], dt);
			}
		}
	}

	private boolean readActiveController(long nowNanos)
	{
		try
		{
			if (activeUserIndex >= 0)
			{
				if (xinput.XInputGetState(activeUserIndex, state) == ERROR_SUCCESS)
				{
					return true;
				}
				activeUserIndex = -1;
			}

			// Scan ports 0..3 every 1.25s when disconnected to avoid overhead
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

	private boolean handleKeyButton(int pressed, int released, int mask, int keyCode, boolean currentlyHeld)
	{
		if ((pressed & mask) != 0 && !currentlyHeld)
		{
			robot.keyPress(keyCode);
			return true;
		}
		if ((released & mask) != 0 && currentlyHeld)
		{
			robot.keyRelease(keyCode);
			return false;
		}
		return currentlyHeld;
	}

	private void moveCursor(double normX, double normY, double dt)
	{
		Canvas canvas = client.getCanvas();
		if (canvas == null || !canvas.isShowing())
		{
			return;
		}
		PointerInfo pointerInfo = MouseInfo.getPointerInfo();
		if (pointerInfo == null)
		{
			return;
		}
		Point mouseLoc = pointerInfo.getLocation();
		Point canvasOrigin;
		try
		{
			canvasOrigin = canvas.getLocationOnScreen();
		}
		catch (Throwable ignored)
		{
			return;
		}

		double speed = config.controllerCursorSpeed();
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

		int minX = canvasOrigin.x + 2;
		int minY = canvasOrigin.y + 2;
		int maxX = canvasOrigin.x + Math.max(4, canvas.getWidth() - 3);
		int maxY = canvasOrigin.y + Math.max(4, canvas.getHeight() - 3);

		int nextX = Math.max(minX, Math.min(maxX, mouseLoc.x + dx));
		int nextY = Math.max(minY, Math.min(maxY, mouseLoc.y + dy));
		robot.mouseMove(nextX, nextY);
	}

	private void applyCameraLook(double normX, double normY, double dt)
	{
		double sensitivity = config.controllerLookSensitivity() / 100.0;
		// 14-bit yaw: 0=N, 4096=W, 8192=S, 12288=E (turning right decreases yaw)
		double yawSpeed = 5200.0 * sensitivity;
		double pitchSpeed = 3000.0 * sensitivity;

		yawRemainder += (-normX) * yawSpeed * dt;
		double pitchSign = config.invertLookY() ? 1.0 : -1.0;
		pitchRemainder += (normY * pitchSign) * pitchSpeed * dt;

		int yawStep = (int) Math.round(yawRemainder);
		int pitchStep = (int) Math.round(pitchRemainder);
		yawRemainder -= yawStep;
		pitchRemainder -= pitchStep;

		if (yawStep != 0)
		{
			int nextYaw = (client.getCameraYawTarget() + yawStep) & (FULL_CIRCLE_14 - 1);
			client.setCameraYawTarget(nextYaw);
		}
		if (pitchStep != 0)
		{
			int nextPitch = Math.max(0, Math.min(MAX_PITCH_14, client.getCameraPitchTarget() + pitchStep));
			client.setCameraPitchTarget(nextPitch);
		}
	}

	private static double[] applyRadialDeadzone(double x, double y, double deadzone)
	{
		double mag = Math.hypot(x, y);
		if (mag <= deadzone)
		{
			return new double[] {0.0, 0.0};
		}
		double clamped = Math.min(1.0, mag);
		double scaled = (clamped - deadzone) / (1.0 - deadzone);
		// Smooth response curve for fine control + fast turns
		double curved = Math.pow(scaled, 1.35);
		return new double[] {(x / mag) * curved, (y / mag) * curved};
	}

	private void releaseAllInputs()
	{
		if (robot == null)
		{
			return;
		}
		if (leftMouseHeld)
		{
			robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
			leftMouseHeld = false;
		}
		if (rightMouseHeld)
		{
			robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
			rightMouseHeld = false;
		}
		if (escHeld)
		{
			robot.keyRelease(KeyEvent.VK_ESCAPE);
			escHeld = false;
		}
		if (f1Held)
		{
			robot.keyRelease(KeyEvent.VK_F1);
			f1Held = false;
		}
		if (f2Held)
		{
			robot.keyRelease(KeyEvent.VK_F2);
			f2Held = false;
		}
		if (f3Held)
		{
			robot.keyRelease(KeyEvent.VK_F3);
			f3Held = false;
		}
	}
}
