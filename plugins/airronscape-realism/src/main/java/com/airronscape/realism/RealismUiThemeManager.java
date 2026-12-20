package com.airronscape.realism;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.IndexDataBase;
import net.runelite.api.SpriteID;
import net.runelite.api.SpritePixels;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;

@Slf4j
final class RealismUiThemeManager
{
	// Panel & dialog backgrounds
	private static final int[] PANEL_BG_SPRITES = {
		SpriteID.RESIZEABLE_MODE_SIDE_PANEL_BACKGROUND,
		SpriteID.FIXED_MODE_SIDE_PANEL_BACKGROUND,
		SpriteID.RS2_SIDE_PANEL_BACKGROUND,
		SpriteID.CHATBOX,
		SpriteID.RS2_CHATBOX_BACKGROUND,
		SpriteID.CHATBOX_BUTTONS_BACKGROUND_STONES,
		SpriteID.DIALOG_BACKGROUND,
		SpriteID.DIALOG_BACKGROUND_BRIGHTER,
		SpriteID.BANK_PIN_MARBLE_BACKGROUND,
		SpriteID.LOGIN_SCREEN_DIALOG_BACKGROUND
	};

	// Tabs, buttons, slots & close buttons (unselected / normal)
	private static final int[] BUTTON_NORMAL_SPRITES = {
		SpriteID.RESIZEABLE_MODE_TAB_STONE_MIDDLE,
		SpriteID.CHATBOX_BUTTON,
		SpriteID.CHATBOX_REPORT_BUTTON,
		SpriteID.BANK_TAB,
		SpriteID.BANK_TAB_EMPTY,
		SpriteID.EQUIPMENT_SLOT_TILE,
		SpriteID.WINDOW_CLOSE_BUTTON,
		SpriteID.WINDOW_CLOSE_BUTTON_PARCHMENT,
		SpriteID.WINDOW_CLOSE_BUTTON_RED_X,
		SpriteID.WINDOW_CLOSE_BUTTON_BROWN_X,
		SpriteID.UNKNOWN_WINDOW_CLOSE_BUTTON_BROWN_X,
		SpriteID.BOTTOM_LINE_MODE_WINDOW_CLOSE_BUTTON_SMALL,
		SpriteID.LOGIN_SCREEN_BUTTON_BACKGROUND
	};

	// Selected / hovered tabs & buttons
	private static final int[] BUTTON_ACTIVE_SPRITES = {
		SpriteID.RESIZEABLE_MODE_TAB_STONE_MIDDLE_SELECTED,
		SpriteID.TAB_STONE_TOP_LEFT_SELECTED,
		SpriteID.TAB_STONE_TOP_RIGHT_SELECTED,
		SpriteID.TAB_STONE_BOTTOM_LEFT_SELECTED,
		SpriteID.TAB_STONE_BOTTOM_RIGHT_SELECTED,
		SpriteID.TAB_STONE_MIDDLE_SELECTED,
		SpriteID.RS2_TAB_STONE_FAR_LEFT_SELECTED,
		SpriteID.RS2_TAB_STONE_MIDDLE_LEFT_SELECTED,
		SpriteID.RS2_TAB_STONE_MIDDLE_SELECTED,
		SpriteID.CHATBOX_BUTTON_HOVERED,
		SpriteID.CHATBOX_BUTTON_SELECTED,
		SpriteID.CHATBOX_BUTTON_SELECTED_HOVERED,
		SpriteID.CHATBOX_BUTTON_NEW_MESSAGES,
		SpriteID.CHATBOX_REPORT_BUTTON_HOVERED,
		SpriteID.BANK_TAB_HOVERED,
		SpriteID.BANK_TAB_SELECTED,
		SpriteID.EQUIPMENT_SLOT_SELECTED,
		SpriteID.WINDOW_CLOSE_BUTTON_HOVERED,
		SpriteID.WINDOW_CLOSE_BUTTON_PARCHMENT_HOVERED,
		SpriteID.WINDOW_CLOSE_BUTTON_RED_X_HOVERED,
		SpriteID.WINDOW_CLOSE_BUTTON_BROWN_X_HOVERED,
		SpriteID.UNKNOWN_WINDOW_CLOSE_BUTTON_BROWN_X_HOVERED,
		SpriteID.BOTTOM_LINE_MODE_WINDOW_CLOSE_BUTTON_SMALL_HOVERED
	};

	// Frames, borders, minimap chrome, orbs & scrollbars
	private static final int[] FRAME_CHROME_SPRITES = {
		SpriteID.RESIZEABLE_MODE_MINIMAP_AND_COMPASS_FRAME,
		SpriteID.FIXED_MODE_MINIMAP_AND_COMPASS_FRAME,
		SpriteID.FIXED_MODE_MINIMAP_LEFT_EDGE,
		SpriteID.FIXED_MODE_MINIMAP_RIGHT_EDGE,
		SpriteID.FIXED_MODE_MINIMAP_FRAME_BOTTOM,
		SpriteID.FIXED_MODE_WINDOW_FRAME_EDGE_TOP,
		SpriteID.FIXED_MODE_TABS_TOP_ROW,
		SpriteID.FIXED_MODE_TABS_ROW_BOTTOM,
		SpriteID.MINIMAP_ORB_FRAME,
		SpriteID.MINIMAP_ORB_FRAME_HOVERED,
		SpriteID.MINIMAP_ORB_WORLD_MAP_FRAME,
		SpriteID.RESIZEABLE_MODE_SIDE_PANEL_EDGE_LEFT,
		SpriteID.RESIZEABLE_MODE_SIDE_PANEL_EDGE_RIGHT,
		SpriteID.OLD_SCHOOl_MODE_SIDE_PANEL_EDGE_LEFT_UPPER,
		SpriteID.OLD_SCHOOl_MODE_SIDE_PANEL_EDGE_LEFT_LOWER,
		SpriteID.OLD_SCHOOl_MODE_SIDE_PANEL_EDGE_RIGHT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_EDGE_TOP,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_EDGE_LEFT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_EDGE_BOTTOM,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_EDGE_RIGHT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_CORNER_TOP_LEFT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_CORNER_TOP_RIGHT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_CORNER_BOTTOM_LEFT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_CORNER_BOTTOM_RIGHT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_EDGE_HORIZONTAL,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_INTERSECTION_LEFT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_INTERSECTION_RIGHT,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_INTERSECTION_TOP,
		SpriteID.BOTTOM_LINE_MODE_SIDE_PANEL_INTERSECTION_BOTTOM,
		SpriteID.UNKNOWN_BORDER_EDGE_HORIZONTAL,
		SpriteID.UNKNOWN_BORDER_EDGE_VERTICAL,
		SpriteID.UNKNOWN_BORDER_EDGE_HORIZONTAL_989,
		SpriteID.UNKNOWN_BORDER_EDGE_VERTICAL_990,
		SpriteID.UNKNOWN_BORDER_CORNER_TOP_LEFT,
		SpriteID.UNKNOWN_BORDER_CORNER_TOP_RIGHT,
		SpriteID.UNKNOWN_BORDER_CORNER_BOTTOM_LEFT,
		SpriteID.UNKNOWN_BORDER_CORNER_BOTTOM_RIGHT,
		SpriteID.UNKNOWN_BORDER_EDGE_HORIZONTAL_995,
		SpriteID.UNKNOWN_BORDER_INTERSECTION_LEFT,
		SpriteID.UNKNOWN_BORDER_INTERSECTION_RIGHT,
		SpriteID.WORLD_MAP_BUTTON_METAL_CORNER_TOP_RIGHT,
		SpriteID.WORLD_MAP_BUTTON_METAL_CORNER_BOTTOM_LEFT,
		SpriteID.WORLD_MAP_BUTTON_METAL_CORNER_BOTTOM_RIGHT,
		SpriteID.WORLD_MAP_BUTTON_EDGE_LEFT,
		SpriteID.WORLD_MAP_BUTTON_EDGE_TOP,
		SpriteID.WORLD_MAP_BUTTON_EDGE_RIGHT,
		SpriteID.WORLD_MAP_BUTTON_EDGE_BOTTOM,
		SpriteID.SCROLLBAR_ARROW_UP,
		SpriteID.SCROLLBAR_ARROW_DOWN,
		SpriteID.SCROLLBAR_THUMB_TOP,
		SpriteID.SCROLLBAR_THUMB_MIDDLE,
		SpriteID.SCROLLBAR_THUMB_BOTTOM,
		SpriteID.SCROLLBAR_THUMB_MIDDLE_DARK,
		SpriteID.RS2_CHATBOX_EDGE_TOP,
		SpriteID.RS2_CHATBOX_EDGE_LEFT,
		SpriteID.RS2_WINDOW_FRAME_EDGE_LEFT,
		SpriteID.RS2_WINDOW_FRAME_EDGE_TOP,
		SpriteID.RS2_SIDE_PANEL_EDGES_LEFT_AND_RIGHT,
		SpriteID.RS2_SIDE_PANEL_EDGE_LEFT_UPPER,
		SpriteID.RS2_SIDE_PANEL_EDGE_LEFT_LOWER_JOINING_CHATBOX_EDGE_RIGHT
	};

	private final Set<Integer> overriddenSpriteIds = new HashSet<>();
	private final Map<Widget, Integer> originalWidgetColors = new HashMap<>();
	private RealismUiTheme appliedTheme = RealismUiTheme.CLASSIC_OSRS;

	/**
	 * Must be called on the RuneLite ClientThread.
	 */
	void applyTheme(Client client, RealismUiTheme theme)
	{
		if (client == null)
		{
			return;
		}
		if (theme == null || theme == RealismUiTheme.CLASSIC_OSRS)
		{
			clearTheme(client);
			return;
		}

		// Clear any old overrides first so we always read pristine original sprites from IndexSprites
		clearOverridesOnly(client);
		restoreWidgetColors();

		IndexDataBase indexSprites = client.getIndexSprites();
		if (indexSprites == null)
		{
			return;
		}

		Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
		int count = 0;

		for (int id : PANEL_BG_SPRITES)
		{
			if (overrideSprite(client, indexSprites, overrides, id, theme, 0))
			{
				count++;
			}
		}
		for (int id : BUTTON_NORMAL_SPRITES)
		{
			if (overrideSprite(client, indexSprites, overrides, id, theme, 1))
			{
				count++;
			}
		}
		for (int id : BUTTON_ACTIVE_SPRITES)
		{
			if (overrideSprite(client, indexSprites, overrides, id, theme, 2))
			{
				count++;
			}
		}
		for (int id : FRAME_CHROME_SPRITES)
		{
			if (overrideSprite(client, indexSprites, overrides, id, theme, 3))
			{
				count++;
			}
		}

		resetCaches(client);
		appliedTheme = theme;

		// Restyle any already-loaded interface widgets (Bank, GE, Chat, Settings, etc.)
		restyleAllLoadedWidgets(client, theme);
		log.debug("Applied Airronscape Realism UI theme {} ({} sprite overrides)", theme, count);
	}

	/**
	 * Must be called on the RuneLite ClientThread.
	 */
	void clearTheme(Client client)
	{
		if (client == null)
		{
			return;
		}
		boolean hadOverrides = !overriddenSpriteIds.isEmpty();
		clearOverridesOnly(client);
		restoreWidgetColors();
		if (hadOverrides)
		{
			resetCaches(client);
		}
		appliedTheme = RealismUiTheme.CLASSIC_OSRS;
	}

	/**
	 * Must be called on the RuneLite ClientThread when a widget group loads.
	 */
	void onWidgetLoaded(Client client, int groupId, RealismUiTheme theme)
	{
		if (client == null || theme == null || theme == RealismUiTheme.CLASSIC_OSRS)
		{
			return;
		}
		Widget root = client.getWidget(groupId, 0);
		if (root != null)
		{
			restyleWidgetTree(root, theme);
		}
	}

	private void restyleAllLoadedWidgets(Client client, RealismUiTheme theme)
	{
		Widget[] roots = client.getWidgetRoots();
		if (roots == null)
		{
			return;
		}
		for (Widget root : roots)
		{
			if (root != null)
			{
				restyleWidgetTree(root, theme);
			}
		}
	}

	private void restyleWidgetTree(Widget w, RealismUiTheme theme)
	{
		if (w == null)
		{
			return;
		}
		if (w.getType() == WidgetType.RECTANGLE)
		{
			int col = w.getTextColor() & 0xFFFFFF;
			int replacement = mapClassicPanelColor(col, w.isFilled(), theme);
			if (replacement != -1 && replacement != col)
			{
				originalWidgetColors.putIfAbsent(w, col);
				w.setTextColor(replacement);
			}
		}

		restyleChildren(w.getDynamicChildren(), theme);
		restyleChildren(w.getStaticChildren(), theme);
		restyleChildren(w.getNestedChildren(), theme);
	}

	private void restyleChildren(Widget[] children, RealismUiTheme theme)
	{
		if (children == null)
		{
			return;
		}
		for (Widget child : children)
		{
			if (child != null)
			{
				restyleWidgetTree(child, theme);
			}
		}
	}

	private int mapClassicPanelColor(int rgb, boolean filled, RealismUiTheme theme)
	{
		int r = (rgb >> 16) & 0xFF;
		int g = (rgb >> 8) & 0xFF;
		int b = rgb & 0xFF;

		// Match OSRS's signature warm-brown / dark-stone interface panel fills & borders
		// (e.g. 0x494034, 0x3E3529, 0x5D5447, 0x332D25, 0x2E2820, 0x463D32, 0x4D4438, 0x52493C)
		boolean isOsrsBrown = (r >= 36 && r <= 112)
			&& (g >= 30 && g <= 100)
			&& (b >= 22 && b <= 86)
			&& (r >= g && g >= b)
			&& ((r - b) >= 6 && (r - b) <= 38);

		if (!isOsrsBrown)
		{
			return -1;
		}

		if (theme == RealismUiTheme.COSMIC_OBSIDIAN)
		{
			if (!filled)
			{
				// Crisp brushed-gold frame border on non-filled rectangle outlines
				return 0xC9A45C;
			}
			// Deeper obsidian for darker OSRS fills, slightly lighter slate for lighter fills
			return (r < 66) ? 0x0E121E : 0x161C2E;
		}
		else if (theme == RealismUiTheme.DARK_GLASS)
		{
			if (!filled)
			{
				// Crisp frosted-cyan glass rim
				return 0x4A90B8;
			}
			return (r < 66) ? 0x111722 : 0x192333;
		}
		return -1;
	}

	private void restoreWidgetColors()
	{
		for (Map.Entry<Widget, Integer> entry : originalWidgetColors.entrySet())
		{
			Widget w = entry.getKey();
			if (w != null)
			{
				try
				{
					w.setTextColor(entry.getValue());
				}
				catch (Exception ignored)
				{
				}
			}
		}
		originalWidgetColors.clear();
	}

	private void clearOverridesOnly(Client client)
	{
		if (overriddenSpriteIds.isEmpty())
		{
			return;
		}
		Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
		for (Integer id : overriddenSpriteIds)
		{
			overrides.remove(id);
		}
		overriddenSpriteIds.clear();
	}

	private void resetCaches(Client client)
	{
		try
		{
			client.getWidgetSpriteCache().reset();
		}
		catch (Exception ex)
		{
			log.debug("Could not reset widget sprite cache", ex);
		}
	}

	/**
	 * Category:
	 * 0 = panel background, 1 = normal button/tab, 2 = selected/hovered button/tab, 3 = metallic frame/border/chrome
	 */
	private boolean overrideSprite(
		Client client,
		IndexDataBase indexSprites,
		Map<Integer, SpritePixels> overrides,
		int spriteId,
		RealismUiTheme theme,
		int category)
	{
		SpritePixels[] sprites;
		try
		{
			sprites = client.getSprites(indexSprites, spriteId, 0);
		}
		catch (Exception ex)
		{
			return false;
		}
		if (sprites == null || sprites.length == 0 || sprites[0] == null)
		{
			return false;
		}

		SpritePixels orig = sprites[0];
		int w = orig.getWidth();
		int h = orig.getHeight();
		int[] src = orig.getPixels();
		if (w <= 0 || h <= 0 || src == null || src.length < w * h)
		{
			return false;
		}

		int[] dst = new int[w * h];
		boolean cosmic = (theme == RealismUiTheme.COSMIC_OBSIDIAN);

		for (int y = 0; y < h; y++)
		{
			float fy = (h > 1) ? ((float) y / (float) (h - 1)) : 0.5f;
			for (int x = 0; x < w; x++)
			{
				int idx = y * w + x;
				int px = src[idx];
				// Preserve exact OSRS transparent pixels (0 = transparent in SpritePixels)
				if ((px & 0xFFFFFF) == 0)
				{
					dst[idx] = 0;
					continue;
				}

				int sr = (px >> 16) & 0xFF;
				int sg = (px >> 8) & 0xFF;
				int sb = px & 0xFF;

				// Preserve vibrant non-chrome icons (e.g. red X on close buttons, green/gold icons)
				int maxC = Math.max(sr, Math.max(sg, sb));
				int minC = Math.min(sr, Math.min(sg, sb));
				int chroma = maxC - minC;
				if ((category == 1 || category == 2) && chroma > 78 && sr > 150 && sg < 95 && sb < 95)
				{
					dst[idx] = px;
					continue;
				}

				float lum = (0.299f * sr + 0.587f * sg + 0.114f * sb) / 255.0f;
				float fx = (w > 1) ? ((float) x / (float) (w - 1)) : 0.5f;

				boolean isEdge = (x == 0 || y == 0 || x == w - 1 || y == h - 1);
				boolean isInnerBevel = (x == 1 || y == 1 || x == w - 2 || y == h - 2);

				float rr, gg, bb;
				if (category == 0)
				{
					// Deep cosmic obsidian / frosted glass panel with subtle nebula/stardust shimmer + metallic inner rim
					float shimmer = 0.04f * (float) Math.sin(fx * 5.2 + fy * 3.8);
					float grain = (lum - 0.35f) * 0.18f;
					if (cosmic)
					{
						rr = 0.065f + fy * 0.035f + shimmer + grain;
						gg = 0.080f + fy * 0.045f + shimmer * 0.7f + grain;
						bb = 0.135f + fy * 0.065f + shimmer * 1.4f + grain;
						if (isEdge && w >= 24 && h >= 24)
						{
							rr = 0.04f; gg = 0.05f; bb = 0.09f;
						}
						else if (isInnerBevel && w >= 24 && h >= 24)
						{
							rr = 0.68f; gg = 0.55f; bb = 0.30f; // Brushed gold inner hairline
						}
					}
					else
					{
						rr = 0.075f + fy * 0.035f + grain;
						gg = 0.110f + fy * 0.050f + grain;
						bb = 0.165f + fy * 0.065f + shimmer + grain;
						if (isEdge && w >= 24 && h >= 24)
						{
							rr = 0.05f; gg = 0.08f; bb = 0.12f;
						}
						else if (isInnerBevel && w >= 24 && h >= 24)
						{
							rr = 0.28f; gg = 0.55f; bb = 0.72f; // Frosted cyan glass hairline
						}
					}
				}
				else if (category == 1)
				{
					// Normal sculpted button / tab stone
					float shade = 0.78f + (1.0f - fy) * 0.32f + (lum - 0.4f) * 0.35f;
					if (cosmic)
					{
						rr = 0.10f * shade;
						gg = 0.12f * shade;
						bb = 0.19f * shade;
						if (isEdge)
						{
							rr = 0.48f; gg = 0.39f; bb = 0.22f;
						}
					}
					else
					{
						rr = 0.11f * shade;
						gg = 0.16f * shade;
						bb = 0.23f * shade;
						if (isEdge)
						{
							rr = 0.24f; gg = 0.46f; bb = 0.60f;
						}
					}
				}
				else if (category == 2)
				{
					// Active / selected / hovered button or tab with gleaming accent
					float shade = 0.85f + (1.0f - fy) * 0.35f + (lum - 0.4f) * 0.35f;
					if (cosmic)
					{
						rr = 0.24f * shade + 0.10f;
						gg = 0.20f * shade + 0.07f;
						bb = 0.14f * shade + 0.04f;
						if (isEdge || isInnerBevel)
						{
							rr = 0.84f; gg = 0.68f; bb = 0.36f; // Gleaming gold active border
						}
					}
					else
					{
						rr = 0.14f * shade + 0.04f;
						gg = 0.26f * shade + 0.08f;
						bb = 0.38f * shade + 0.12f;
						if (isEdge || isInnerBevel)
						{
							rr = 0.36f; gg = 0.72f; bb = 0.90f; // Bright glass cyan active border
						}
					}
				}
				else
				{
					// Category 3: Metallic frames, minimap bezels, orb rings, borders & scrollbars
					// Luminance-preserving metallic curve: dark recessed obsidian/slate + bright gold/titanium bevels!
					float hi = clamp01((lum - 0.42f) / 0.48f);
					if (cosmic)
					{
						// Deep obsidian metal shadow -> brushed gold bevel highlight
						rr = lerp(0.06f + lum * 0.22f, 0.86f, hi * hi);
						gg = lerp(0.08f + lum * 0.24f, 0.70f, hi * hi);
						bb = lerp(0.14f + lum * 0.30f, 0.38f, hi * hi);
					}
					else
					{
						// Sleek dark titanium shadow -> brushed silver-cyan highlight
						rr = lerp(0.08f + lum * 0.24f, 0.46f, hi * hi);
						gg = lerp(0.12f + lum * 0.30f, 0.72f, hi * hi);
						bb = lerp(0.18f + lum * 0.38f, 0.86f, hi * hi);
					}
				}

				int cr = clampByte((int) (rr * 255.0f));
				int cg = clampByte((int) (gg * 255.0f));
				int cb = clampByte((int) (bb * 255.0f));
				// Avoid accidentally producing 0x000000 (transparent sentinel in SpritePixels)
				int packed = (cr << 16) | (cg << 8) | cb;
				if (packed == 0)
				{
					packed = 0x010102;
				}
				dst[idx] = packed;
			}
		}

		SpritePixels themed = client.createSpritePixels(dst, w, h);
		themed.setMaxWidth(orig.getMaxWidth());
		themed.setMaxHeight(orig.getMaxHeight());
		themed.setOffsetX(orig.getOffsetX());
		themed.setOffsetY(orig.getOffsetY());

		overrides.put(spriteId, themed);
		overriddenSpriteIds.add(spriteId);
		return true;
	}

	private static float clamp01(float v)
	{
		return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
	}

	private static float lerp(float a, float b, float t)
	{
		return a + (b - a) * t;
	}

	private static int clampByte(int v)
	{
		return v < 0 ? 0 : (v > 255 ? 255 : v);
	}
}
