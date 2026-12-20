package com.airronscape.realism;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import lombok.extern.slf4j.Slf4j;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.EXTTextureFilterAnisotropic;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL33C.*;

@Slf4j
final class RealismTexturePack
{
	static final int LAYER_COUNT = 6;
	static final int TEX_SIZE = 256;

	private static final String[] LAYERS = {
		"grass",
		"stone",
		"wood",
		"earth",
		"metal",
		"water"
	};

	private int albedoArrayTex = 0;
	private int normalArrayTex = 0;
	private boolean ready = false;

	void init(int anisotropicLevel)
	{
		shutdown();
		try
		{
			albedoArrayTex = uploadLayerArray("_albedo.png", anisotropicLevel, false);
			normalArrayTex = uploadLayerArray("_normal.png", anisotropicLevel, true);
			ready = (albedoArrayTex != 0 && normalArrayTex != 0);
			if (ready)
			{
				log.info("Loaded Airronscape Realism HD PBR texture pack ({} layers, {}x{})", LAYER_COUNT, TEX_SIZE, TEX_SIZE);
			}
		}
		catch (Exception ex)
		{
			log.warn("Failed to load Airronscape Realism HD PBR texture pack; falling back to procedural materials", ex);
			shutdown();
		}
	}

	boolean isReady()
	{
		return ready;
	}

	int getAlbedoArrayTex()
	{
		return albedoArrayTex;
	}

	int getNormalArrayTex()
	{
		return normalArrayTex;
	}

	void shutdown()
	{
		ready = false;
		if (albedoArrayTex != 0)
		{
			glDeleteTextures(albedoArrayTex);
			albedoArrayTex = 0;
		}
		if (normalArrayTex != 0)
		{
			glDeleteTextures(normalArrayTex);
			normalArrayTex = 0;
		}
	}

	private int uploadLayerArray(String suffix, int anisotropicLevel, boolean isNormal) throws IOException
	{
		int tex = glGenTextures();
		glBindTexture(GL_TEXTURE_2D_ARRAY, tex);
		glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, TEX_SIZE, TEX_SIZE, LAYER_COUNT, 0, GL_RGBA, GL_UNSIGNED_BYTE, (ByteBuffer) null);

		ByteBuffer buf = BufferUtils.createByteBuffer(TEX_SIZE * TEX_SIZE * 4);
		for (int layer = 0; layer < LAYER_COUNT; layer++)
		{
			String resourcePath = "/com/airronscape/realism/textures/" + LAYERS[layer] + suffix;
			BufferedImage img = loadImage(resourcePath);
			buf.clear();
			if (img != null)
			{
				int w = img.getWidth();
				int h = img.getHeight();
				for (int y = 0; y < TEX_SIZE; y++)
				{
					int sy = (y * h) / TEX_SIZE;
					for (int x = 0; x < TEX_SIZE; x++)
					{
						int sx = (x * w) / TEX_SIZE;
						int argb = img.getRGB(sx, sy);
						buf.put((byte) ((argb >> 16) & 0xFF));
						buf.put((byte) ((argb >> 8) & 0xFF));
						buf.put((byte) (argb & 0xFF));
						buf.put((byte) 0xFF);
					}
				}
			}
			else
			{
				// Safe neutral fallback if any layer is missing
				byte r = (byte) (isNormal ? 128 : 128);
				byte g = (byte) (isNormal ? 128 : 128);
				byte b = (byte) (isNormal ? 255 : 128);
				for (int i = 0; i < TEX_SIZE * TEX_SIZE; i++)
				{
					buf.put(r).put(g).put(b).put((byte) 0xFF);
				}
			}
			buf.flip();
			glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, layer, TEX_SIZE, TEX_SIZE, 1, GL_RGBA, GL_UNSIGNED_BYTE, buf);
		}

		glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_S, GL_REPEAT);
		glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_T, GL_REPEAT);

		if (anisotropicLevel > 0 && GL.getCapabilities().GL_EXT_texture_filter_anisotropic)
		{
			float maxAniso = glGetFloat(EXTTextureFilterAnisotropic.GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT);
			float clamped = Math.min(Math.max(1.0f, (float) anisotropicLevel), maxAniso);
			glTexParameterf(GL_TEXTURE_2D_ARRAY, EXTTextureFilterAnisotropic.GL_TEXTURE_MAX_ANISOTROPY_EXT, clamped);
		}

		glBindTexture(GL_TEXTURE_2D_ARRAY, 0);
		return tex;
	}

	private BufferedImage loadImage(String resourcePath) throws IOException
	{
		try (InputStream in = RealismTexturePack.class.getResourceAsStream(resourcePath))
		{
			if (in == null)
			{
				log.warn("Missing Realism texture resource: {}", resourcePath);
				return null;
			}
			return ImageIO.read(in);
		}
	}
}
