package com.airronscape.loader;

import com.google.inject.Injector;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.net.URL;
import java.net.URLClassLoader;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import javax.swing.SwingUtilities;
import net.runelite.client.RuneLite;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ExternalPluginsChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.SplashScreen;

public final class AirronscapeClientBridge
{
	private AirronscapeClientBridge()
	{
	}

	public static void start(String logFilePath, ClassLoader clientClassLoader)
	{
		File logFile = new File(logFilePath);
		Thread thread = new Thread(() -> runBridge(logFile, clientClassLoader), "Airronscape-PluginBridge");
		thread.setDaemon(true);
		thread.start();
	}

	private static void runBridge(File logFile, ClassLoader clientClassLoader)
	{
		try
		{
			log(logFile, "Bridge started. Waiting for RuneLite Injector...");
			long deadline = System.currentTimeMillis() + 180_000L;
			Injector injector = null;
			while (System.currentTimeMillis() < deadline)
			{
				injector = RuneLite.getInjector();
				if (injector != null)
				{
					break;
				}
				Thread.sleep(150L);
			}

			if (injector == null)
			{
				log(logFile, "Timed out waiting for RuneLite.getInjector().");
				return;
			}

			log(logFile, "Injector ready. Waiting for SplashScreen to close...");
			while (SplashScreen.isOpen() && System.currentTimeMillis() < deadline)
			{
				Thread.sleep(150L);
			}

			// Brief settle delay so core plugins finish initial startup
			Thread.sleep(500L);

			PluginManager pluginManager = injector.getInstance(PluginManager.class);
			EventBus eventBus = injector.getInstance(EventBus.class);

			File sideloadDir = new File(new File(System.getProperty("user.home", "."), ".runelite"), "sideloaded-plugins");
			log(logFile, "Scanning sideloaded plugins folder: " + sideloadDir.getAbsolutePath());

			File[] jars = sideloadDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".jar"));
			if (jars == null || jars.length == 0)
			{
				log(logFile, "No plugin JARs found in sideloaded-plugins.");
				return;
			}

			List<Class<?>> discoveredPluginClasses = new ArrayList<>();
			for (File jar : jars)
			{
				try
				{
					List<Class<?>> found = scanJarForPlugins(jar, clientClassLoader, logFile);
					discoveredPluginClasses.addAll(found);
				}
				catch (Throwable t)
				{
					log(logFile, "Error scanning JAR " + jar.getName() + ": " + t);
					logTrace(logFile, t);
				}
			}

			if (discoveredPluginClasses.isEmpty())
			{
				log(logFile, "No @PluginDescriptor Plugin classes found in " + jars.length + " JAR(s).");
				return;
			}

			log(logFile, "Loading " + discoveredPluginClasses.size() + " plugin class(es) into PluginManager...");
			List<Plugin> loaded = pluginManager.loadPlugins(discoveredPluginClasses, null);
			pluginManager.loadDefaultPluginConfiguration(loaded);
			log(logFile, "Loaded " + loaded.size() + " plugin instance(s). Starting on EDT...");

			SwingUtilities.invokeAndWait(() -> {
				for (Plugin plugin : loaded)
				{
					try
					{
						boolean started = pluginManager.startPlugin(plugin);
						log(logFile, "startPlugin(" + plugin.getName() + ") -> " + started);
					}
					catch (Throwable t)
					{
						log(logFile, "Failed to start plugin " + plugin.getClass().getName() + ": " + t);
						logTrace(logFile, t);
					}
				}
			});

			eventBus.post(new ExternalPluginsChanged());
			log(logFile, "Posted ExternalPluginsChanged. Airronscape plugins are live.");
		}
		catch (Throwable t)
		{
			log(logFile, "Bridge fatal error: " + t);
			logTrace(logFile, t);
		}
	}

	private static List<Class<?>> scanJarForPlugins(File jarFile, ClassLoader parentLoader, File logFile) throws Exception
	{
		List<Class<?>> pluginClasses = new ArrayList<>();
		URLClassLoader pluginLoader = new URLClassLoader(new URL[]{jarFile.toURI().toURL()}, parentLoader);

		try (JarFile jf = new JarFile(jarFile))
		{
			Enumeration<JarEntry> entries = jf.entries();
			while (entries.hasMoreElements())
			{
				JarEntry entry = entries.nextElement();
				String name = entry.getName();
				if (entry.isDirectory() || !name.endsWith(".class") || name.contains("$") || name.equals("module-info.class"))
				{
					continue;
				}

				String className = name.substring(0, name.length() - 6).replace('/', '.');
				try
				{
					Class<?> clazz = pluginLoader.loadClass(className);
					if (clazz.getSuperclass() == Plugin.class && clazz.isAnnotationPresent(PluginDescriptor.class))
					{
						PluginDescriptor desc = clazz.getAnnotation(PluginDescriptor.class);
						log(logFile, "Found plugin in " + jarFile.getName() + ": " + desc.name() + " (" + className + ")");
						pluginClasses.add(clazz);
					}
				}
				catch (Throwable t)
				{
					log(logFile, "Skipping class " + className + " in " + jarFile.getName() + ": " + t.getClass().getSimpleName());
				}
			}
		}

		return pluginClasses;
	}

	private static synchronized void log(File logFile, String message)
	{
		try (PrintWriter pw = new PrintWriter(new FileWriter(logFile, true)))
		{
			pw.println(Instant.now() + " [BRIDGE] " + message);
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
