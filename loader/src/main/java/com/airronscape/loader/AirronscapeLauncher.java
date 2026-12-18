package com.airronscape.loader;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.time.Instant;
import javax.swing.UIManager;

public final class AirronscapeLauncher
{
	private static final String BRIDGE_CLASS = "com.airronscape.loader.AirronscapeClientBridge";

	public static void main(String[] args)
	{
		File logFile = resolveLogFile();
		log(logFile, "AirronscapeLauncher starting (args=" + args.length + ")");

		// Force official RuneLite Launcher to use ReflectionLauncher inside this JVM
		// so all Jagex Launcher environment variables stay intact and we can attach to the client ClassLoader.
		System.setProperty("runelite.launcher.nojvm", "true");
		System.setProperty("runelite.launcher.reflect", "true");

		startClientWatcher(logFile);

		try
		{
			Class<?> rlLauncher = Class.forName("net.runelite.launcher.Launcher");
			Method main = rlLauncher.getMethod("main", String[].class);
			main.invoke(null, (Object) args);
		}
		catch (Throwable t)
		{
			log(logFile, "Failed to invoke net.runelite.launcher.Launcher.main: " + t);
			logTrace(logFile, t);
		}
	}

	private static void startClientWatcher(File logFile)
	{
		Thread watcher = new Thread(() -> {
			try
			{
				ClassLoader clientLoader = waitForClientClassLoader(logFile);
				if (clientLoader == null)
				{
					log(logFile, "Timed out waiting for RuneLite client ClassLoader.");
					return;
				}

				log(logFile, "Found RuneLite client ClassLoader: " + clientLoader.getClass().getName());

				URI ourUri = AirronscapeLauncher.class.getProtectionDomain().getCodeSource().getLocation().toURI();
				URL ourUrl = ourUri.toURL();
				log(logFile, "Attaching bridge from: " + ourUrl);

				// Create a child URLClassLoader whose parent is RuneLite's client ClassLoader.
				// Works cleanly on Java 11, 17, and 21 without needing --add-opens on java.base.
				URLClassLoader bridgeLoader = new URLClassLoader(new URL[]{ourUrl}, clientLoader);
				Class<?> bridgeClass = bridgeLoader.loadClass(BRIDGE_CLASS);
				Method startMethod = bridgeClass.getMethod("start", String.class, ClassLoader.class);
				startMethod.invoke(null, logFile.getAbsolutePath(), clientLoader);
			}
			catch (Throwable t)
			{
				log(logFile, "Error in Airronscape client watcher: " + t);
				logTrace(logFile, t);
			}
		}, "Airronscape-Loader");
		watcher.setDaemon(true);
		watcher.start();
	}

	private static ClassLoader waitForClientClassLoader(File logFile)
	{
		long deadline = System.currentTimeMillis() + 180_000L;
		while (System.currentTimeMillis() < deadline)
		{
			Object obj = UIManager.get("ClassLoader");
			if (obj instanceof ClassLoader)
			{
				ClassLoader cl = (ClassLoader) obj;
				try
				{
					cl.loadClass("net.runelite.client.RuneLite");
					return cl;
				}
				catch (ClassNotFoundException ignored)
				{
					// Not the client classloader yet
				}
			}

			try
			{
				Thread.sleep(150L);
			}
			catch (InterruptedException e)
			{
				Thread.currentThread().interrupt();
				return null;
			}
		}
		log(logFile, "Client ClassLoader wait loop ended without match.");
		return null;
	}

	private static File resolveLogFile()
	{
		String home = System.getProperty("user.home", ".");
		File logsDir = new File(new File(home, ".runelite"), "logs");
		logsDir.mkdirs();
		return new File(logsDir, "airronscape-loader.log");
	}

	private static synchronized void log(File logFile, String message)
	{
		try (PrintWriter pw = new PrintWriter(new FileWriter(logFile, true)))
		{
			pw.println(Instant.now() + " [LAUNCHER] " + message);
		}
		catch (Exception ignored)
		{
		}
	}

	private static synchronized void logTrace(File logFile, Throwable t)
	{
		try (PrintWriter pw = new PrintWriter(new FileWriter(logFile, true)))
		{
			t.printStackTrace(pw);
		}
		catch (Exception ignored)
		{
		}
	}
}
