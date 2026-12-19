/*
 * Copyright (c) 2018, Adam <Adam@sigterm.info>
 * Copyright (c) 2026, Airronscape
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
#version 330

#include colorblind_mode

uniform sampler2DArray textures;
uniform float brightness;
uniform float smoothBanding;
uniform vec4 fogColor;
uniform float textureLightMode;

uniform int toonPreset;
uniform float toonCelIntensity;
uniform float toonCelBands;

in vec4 fColor;
noperspective centroid in float fHsl;
flat in int fTextureId;
in vec2 fUv;
in float fFogAmount;

out vec4 FragColor;

#include "hsl_to_rgb.glsl"

#if COLORBLIND_MODE > 0
#include "colorblind.glsl"
#endif

vec3 applyCelShading(vec3 rgb, int preset, float intensity, float bands) {
  if (intensity <= 0.001) {
    return rgb;
  }

  float lum = dot(rgb, vec3(0.299, 0.587, 0.114));
  float safeLum = max(lum, 0.0005);

  // Softness of cel band transitions per preset
  float edgeSoft = (preset == 0) ? 0.035 : ((preset == 1) ? 0.17 : 0.28);

  // Quantize luminance into stepped bands with anti-aliased transitions
  float scaled = clamp(lum, 0.0, 1.0) * bands;
  float bandIdx = floor(scaled);
  float bandFrac = fract(scaled);
  float smoothStep = smoothstep(0.5 - edgeSoft, 0.5 + edgeSoft, bandFrac);
  float celLum = clamp((bandIdx + smoothStep + 0.18) / (bands + 0.18), 0.0, 1.0);

  float band = clamp(floor(bandIdx + smoothStep), 0.0, bands - 1.0);
  float bandT = (bands > 1.0) ? band / (bands - 1.0) : 1.0;
  if (preset == 0) {
    // Comic / Borderlands: hard posterized 3-4 tone lighting with a deep shadow band
    float comicLum = (bandT < 0.01) ? 0.30 : mix(0.52, 1.06, bandT);
    celLum = clamp(mix(celLum, comicLum, 0.85), 0.0, 1.0);
  }

  // Lift shadow floor slightly for bright/pastel presets so colors stay clean
  if (preset == 1) {
    celLum = mix(celLum, pow(celLum, 0.86), 0.55);
  } else if (preset == 2) {
    celLum = mix(celLum, celLum * 0.88 + 0.09, 0.65);
  } else {
    // Comic / Borderlands: keep the hard posterized tones
    celLum = clamp(celLum, 0.0, 1.0);
  }

  float gain = clamp(celLum / safeLum, (preset == 0) ? 0.18 : 0.25, (preset == 0) ? 2.8 : 2.25);
  vec3 celRgb = clamp(rgb * gain, 0.0, 1.0);

  // Subtle preset shadow/highlight hue stylization
  float shadowMask = 1.0 - smoothstep(0.15, 0.55, celLum);
  float highlightMask = smoothstep(0.60, 0.95, celLum);
  if (preset == 0) {
    celRgb = mix(celRgb, celRgb * vec3(0.80, 0.84, 1.12), shadowMask * 0.45);
    celRgb = mix(celRgb, celRgb * vec3(1.08, 1.04, 0.95), highlightMask * 0.30);
  } else if (preset == 1) {
    celRgb = mix(celRgb, celRgb * vec3(0.86, 0.98, 1.08), shadowMask * 0.25);
    celRgb = mix(celRgb, celRgb * vec3(1.05, 1.04, 0.94), highlightMask * 0.22);
  } else {
    celRgb = mix(celRgb, celRgb * vec3(0.98, 0.91, 0.96), shadowMask * 0.24);
    celRgb = mix(celRgb, celRgb * vec3(1.07, 1.01, 0.90), highlightMask * 0.30);
  }

  return clamp(mix(rgb, celRgb, intensity), 0.0, 1.0);
}

vec3 presetFogColor(vec3 baseFog, int preset) {
  float fogLum = max(baseFog.r, max(baseFog.g, baseFog.b));
  // Preserve dark underground cave fog
  if (fogLum < 0.05) {
    return baseFog;
  }
  vec3 target;
  if (preset == 0) {
    target = vec3(0.56, 0.84, 0.97);
  } else if (preset == 1) {
    target = vec3(0.60, 0.94, 0.95);
  } else {
    target = vec3(0.98, 0.84, 0.68);
  }
  float blend = smoothstep(0.05, 0.20, fogLum) * 0.45;
  return mix(baseFog, target, blend);
}

void main() {
  vec4 c;

  if (fTextureId > 0) {
    int textureIdx = fTextureId - 1;

    vec4 textureColor = texture(textures, vec3(fUv, float(textureIdx)));
    vec4 textureColor0 = textureLod(textures, vec3(fUv, float(textureIdx)), 0.f);

    if (textureColor0.a < 1.f)
      discard;

    textureColor = vec4(textureColor.rgb, 1.f);
    textureColor = pow(textureColor, vec4(brightness, brightness, brightness, 1.f));

    // textured triangles hsl is a 7 bit lightness 2-126
    float light = fHsl / 127.f;
    vec3 mul = (1.f - textureLightMode) * vec3(light) + textureLightMode * fColor.rgb;
    c = textureColor * vec4(mul, fColor.a);
  } else {
    vec3 hsl = vec3(int(fHsl) >> 10 & 63, int(fHsl) >> 7 & 7, int(fHsl) & 127);
    vec3 rgb = mix(fColor.rgb, hslToRgb(hsl), smoothBanding);
    c = vec4(rgb, fColor.a);
  }

  c.rgb = applyCelShading(c.rgb, toonPreset, toonCelIntensity, toonCelBands);

#if COLORBLIND_MODE > 0
  c.rgb = colorblind(c.rgb);
#endif

  vec3 styledFog = presetFogColor(fogColor.rgb, toonPreset);
  vec3 mixedColor = mix(c.rgb, styledFog, fFogAmount);
  FragColor = vec4(mixedColor, c.a);
}
