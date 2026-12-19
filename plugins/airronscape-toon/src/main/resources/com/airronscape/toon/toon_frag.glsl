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
uniform float toonTime;
uniform int toonMaterials;
uniform float toonMaterialIntensity;
uniform int toonDirLight;
uniform int toonRimLight;

in vec4 fColor;
noperspective centroid in float fHsl;
flat in int fTextureId;
in vec2 fUv;
in float fFogAmount;
in vec3 fWorldPos;
in vec3 fCamPos;

out vec4 FragColor;

#include "hsl_to_rgb.glsl"

#if COLORBLIND_MODE > 0
#include "colorblind.glsl"
#endif

vec3 rgbToHsv(vec3 c) {
  vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
  vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
  vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
  float d = q.x - min(q.w, q.y);
  float e = 1.0e-5;
  return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

vec3 hsvToRgb(vec3 c) {
  vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
  vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
  return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}

float hash21(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * (3.0 - 2.0 * f);
  float a = hash21(i);
  float b = hash21(i + vec2(1.0, 0.0));
  float c = hash21(i + vec2(0.0, 1.0));
  float d = hash21(i + vec2(1.0, 1.0));
  return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

vec3 sunDirection(int preset) {
  // OSRS world Y is negative-up, so sky/sun has negative Y
  if (preset == 0) {
    return normalize(vec3(0.56, -0.72, 0.40));
  } else if (preset == 1) {
    return normalize(vec3(0.42, -0.84, 0.34));
  } else {
    return normalize(vec3(0.74, -0.45, 0.50));
  }
}

vec3 applyStylizedMaterials(vec3 rgb, vec3 N, vec3 V, vec3 L, float upFactor, int preset, float intensity) {
  if (intensity <= 0.001) {
    return rgb;
  }

  vec3 hsv = rgbToHsv(rgb);
  float H = hsv.x;
  float S = hsv.y;
  float Val = hsv.z;

  // Keep pitch-black underground voids untouched
  if (Val < 0.03) {
    return rgb;
  }

  vec3 styled = rgb;

  // 1. Cartoon Ocean & Water (horizontal blue/cyan surfaces)
  float isWaterHue = smoothstep(0.44, 0.50, H) * (1.0 - smoothstep(0.69, 0.75, H));
  float isWater = isWaterHue * smoothstep(0.16, 0.32, S) * smoothstep(0.68, 0.88, upFactor);
  if (isWater > 0.01) {
    vec2 wp = fWorldPos.xz * 0.0085;
    float t = toonTime * 0.65;
    float w1 = valueNoise(wp * 1.4 + vec2(t * 0.45, t * 0.25));
    float w2 = valueNoise(wp * 2.6 - vec2(t * 0.30, -t * 0.52));
    float wave = w1 * 0.6 + w2 * 0.4;

    // Stepped Wind Waker / comic wave bands + crisp white foam crests
    float band1 = smoothstep(0.46, 0.51, wave);
    float foam = smoothstep(0.71, 0.75, wave);

    // Sun specular glints on water
    vec3 Hvec = normalize(L + V);
    float glint = smoothstep(0.86, 0.90, pow(max(dot(N, Hvec), 0.0), 18.0) * (0.65 + 0.55 * w2));

    vec3 deepWater;
    vec3 midWater;
    vec3 foamColor;
    if (preset == 0) {
      deepWater = vec3(0.06, 0.32, 0.74);
      midWater  = vec3(0.14, 0.62, 0.95);
      foamColor = vec3(0.92, 0.98, 1.00);
    } else if (preset == 1) {
      deepWater = vec3(0.03, 0.52, 0.76);
      midWater  = vec3(0.10, 0.82, 0.88);
      foamColor = vec3(0.96, 1.00, 0.99);
    } else {
      deepWater = vec3(0.15, 0.42, 0.62);
      midWater  = vec3(0.32, 0.68, 0.78);
      foamColor = vec3(1.00, 0.96, 0.88);
    }

    vec3 waterCol = mix(deepWater, midWater, band1);
    waterCol = mix(waterCol, foamColor, clamp(foam * 0.88 + glint * 0.70, 0.0, 1.0));
    // Preserve dark depths / dungeon water luminance scaling
    float lumScale = clamp(Val * 1.35 + 0.25, 0.35, 1.15);
    styled = mix(styled, clamp(waterCol * lumScale, 0.0, 1.0), isWater * 0.92);
  }

  // 2. Stylized Foliage & Grass (clean up muddy olive OSRS greens into vibrant painterly greens)
  float isGreenHue = smoothstep(0.16, 0.22, H) * (1.0 - smoothstep(0.42, 0.48, H));
  float isFoliage = isGreenHue * smoothstep(0.14, 0.30, S) * (1.0 - isWater);
  if (isFoliage > 0.01) {
    float tuft = valueNoise(fWorldPos.xz * 0.018);
    float tuftStep = smoothstep(0.45, 0.55, tuft);
    vec3 foliageHsv = hsv;
    if (preset == 0) {
      foliageHsv.x = mix(foliageHsv.x, 0.31, 0.45);
      foliageHsv.y = clamp(foliageHsv.y * 1.32 + 0.12, 0.0, 1.0);
      foliageHsv.z = clamp(foliageHsv.z * (0.94 + 0.16 * tuftStep), 0.0, 1.0);
    } else if (preset == 1) {
      foliageHsv.x = mix(foliageHsv.x, 0.33, 0.58);
      foliageHsv.y = clamp(foliageHsv.y * 1.38 + 0.16, 0.0, 1.0);
      foliageHsv.z = clamp(foliageHsv.z * (1.02 + 0.16 * tuftStep), 0.0, 1.0);
    } else {
      foliageHsv.x = mix(foliageHsv.x, 0.26, 0.42);
      foliageHsv.y = clamp(foliageHsv.y * 1.10 + 0.06, 0.0, 1.0);
      foliageHsv.z = clamp(foliageHsv.z * (1.00 + 0.14 * tuftStep), 0.0, 1.0);
    }
    vec3 foliageCol = hsvToRgb(foliageHsv);
    // Warm sunlit leaf tips on upward-facing foliage
    float sunTip = smoothstep(0.35, 0.85, max(dot(N, L), 0.0)) * upFactor;
    vec3 tipTint = (preset == 2) ? vec3(1.10, 1.04, 0.84) : vec3(1.08, 1.08, 0.86);
    foliageCol = clamp(mix(foliageCol, foliageCol * tipTint, sunTip * 0.45), 0.0, 1.0);
    styled = mix(styled, foliageCol, isFoliage * 0.85);
  }

  // 3. Stylized Wood & Planks (warm brown/amber hues)
  float isWoodHue = smoothstep(0.03, 0.06, H) * (1.0 - smoothstep(0.13, 0.16, H));
  float isWood = isWoodHue * smoothstep(0.22, 0.42, S) * smoothstep(0.10, 0.24, Val) * (1.0 - smoothstep(0.75, 0.90, Val));
  if (isWood > 0.01) {
    float plank = smoothstep(0.42, 0.58, valueNoise(vec2(fWorldPos.x * 0.025, fWorldPos.z * 0.008 + fWorldPos.y * 0.025)));
    vec3 woodCol = styled * (0.91 + 0.16 * plank);
    if (preset == 0) {
      woodCol *= vec3(1.08, 0.98, 0.88);
    } else if (preset == 1) {
      woodCol *= vec3(1.12, 1.03, 0.86);
    } else {
      woodCol *= vec3(1.12, 1.00, 0.88);
    }
    styled = mix(styled, clamp(woodCol, 0.0, 1.0), isWood * 0.72);
  }

  // 4. Stylized Stone & Masonry (clean architectural block contrast, zero muddy grain)
  float isStone = (1.0 - smoothstep(0.12, 0.24, S)) * smoothstep(0.14, 0.28, Val) * (1.0 - smoothstep(0.84, 0.96, Val));
  if (isStone > 0.01) {
    vec2 blockCoord = (upFactor > 0.6) ? fWorldPos.xz * 0.015 : vec2((fWorldPos.x + fWorldPos.z) * 0.015, fWorldPos.y * 0.022);
    float blockTone = smoothstep(0.42, 0.58, valueNoise(blockCoord));
    vec3 stoneTint = (preset == 0) ? vec3(0.95, 0.98, 1.07) : ((preset == 1) ? vec3(1.04, 1.03, 0.96) : vec3(1.07, 1.01, 0.93));
    vec3 stoneCol = clamp(styled * stoneTint * (0.93 + 0.14 * blockTone), 0.0, 1.0);
    styled = mix(styled, stoneCol, isStone * 0.68);
  }

  // 5. Metallic / Armor / Weapon Pop (crisp stepped cartoon specular shine on non-flat-ground entities/gear)
  float isEntityOrVertical = 1.0 - smoothstep(0.76, 0.94, upFactor);
  float isMetallicHue =
      // Silver / steel / iron / white armor
      ((1.0 - smoothstep(0.18, 0.32, S)) * smoothstep(0.32, 0.55, Val)) +
      // Gold / bronze / brass / rune cyan / dragon crimson / mithril blue
      (smoothstep(0.42, 0.65, S) * smoothstep(0.28, 0.50, Val));
  float isMetal = clamp(isMetallicHue, 0.0, 1.0) * isEntityOrVertical * (1.0 - isWater) * (1.0 - isFoliage * 0.7);
  if (isMetal > 0.01) {
    vec3 Hvec = normalize(L + V);
    float specRaw = pow(max(dot(N, Hvec), 0.0), 20.0);
    // Hard stepped anime/comic specular spot + subtle secondary sheen
    float specHard = smoothstep(0.42, 0.48, specRaw);
    float specSoft = smoothstep(0.16, 0.24, specRaw) * 0.22;
    vec3 specColor = (preset == 2) ? vec3(1.0, 0.95, 0.84) : vec3(1.0, 0.99, 0.96);
    vec3 metalCol = clamp(styled * 1.08 + specColor * (specHard * 0.58 + specSoft), 0.0, 1.0);
    styled = mix(styled, metalCol, isMetal * 0.88);
  }

  return mix(rgb, styled, intensity);
}

vec3 applyToonLightingAndCel(vec3 rgb, vec3 N, vec3 V, vec3 L, float upFactor, int preset, float celIntensity, float bands) {
  float lum = dot(rgb, vec3(0.299, 0.587, 0.114));
  float safeLum = max(lum, 0.0005);

  // Combine baked OSRS shading with true 3D geometric directional lighting
  float ndotl = dot(N, L);
  float dirFactor = 1.0;
  if (toonDirLight == 1) {
    // Remap N.L from [-1, 1] into dramatic 3D cel lighting
    float rawLight = clamp(ndotl * 0.55 + 0.52, 0.0, 1.0);
    float edgeSoft = (preset == 0) ? 0.035 : ((preset == 1) ? 0.07 : 0.15);
    float scaledL = rawLight * bands;
    float idxL = floor(scaledL);
    float fracL = fract(scaledL);
    float stepL = smoothstep(0.5 - edgeSoft, 0.5 + edgeSoft, fracL);
    float steppedLight = clamp((idxL + stepL) / bands, 0.0, 1.0);

    if (preset == 0) {
      // Comic / Borderlands: dramatic 3-tone contrast (deep ink shadow / crisp mid / bright lit)
      dirFactor = mix(0.52, 1.24, steppedLight);
    } else if (preset == 1) {
      // Wind Waker: bright sunlit cel steps with clean shadow floor
      dirFactor = mix(0.68, 1.22, steppedLight);
    } else {
      // Cozy Storybook: warm sunlit highlights with gentle shaded faces
      dirFactor = mix(0.72, 1.18, steppedLight);
    }
  }

  vec3 litRgb = clamp(rgb * mix(1.0, dirFactor, celIntensity), 0.0, 1.0);

  // Quantize final luminance into clean anti-aliased cel bands
  vec3 result = litRgb;
  if (celIntensity > 0.001) {
    float litLum = dot(litRgb, vec3(0.299, 0.587, 0.114));
    float safeLitLum = max(litLum, 0.0005);
    float edgeSoft = (preset == 0) ? 0.035 : ((preset == 1) ? 0.11 : 0.22);

    float scaled = clamp(litLum, 0.0, 1.0) * bands;
    float bandIdx = floor(scaled);
    float bandFrac = fract(scaled);
    float smoothStep = smoothstep(0.5 - edgeSoft, 0.5 + edgeSoft, bandFrac);
    float celLum = clamp((bandIdx + smoothStep + 0.16) / (bands + 0.16), 0.0, 1.0);

    if (preset == 0) {
      float band = clamp(floor(bandIdx + smoothStep), 0.0, bands - 1.0);
      float bandT = (bands > 1.0) ? band / (bands - 1.0) : 1.0;
      float comicLum = (bandT < 0.01) ? 0.24 : mix(0.50, 1.08, bandT);
      celLum = clamp(mix(celLum, comicLum, 0.85), 0.0, 1.0);
    } else if (preset == 1) {
      celLum = mix(celLum, pow(celLum, 0.85), 0.55);
    } else {
      celLum = mix(celLum, celLum * 0.86 + 0.11, 0.65);
    }

    float gain = clamp(celLum / safeLitLum, (preset == 0) ? 0.22 : 0.30, (preset == 0) ? 2.4 : 2.0);
    vec3 celRgb = clamp(litRgb * gain, 0.0, 1.0);

    // Theme-matched shadow & highlight hue stylization
    float shadowMask = 1.0 - smoothstep(0.18, 0.55, celLum);
    float highlightMask = smoothstep(0.62, 0.94, celLum);
    if (preset == 0) {
      celRgb = mix(celRgb, celRgb * vec3(0.76, 0.82, 1.16), shadowMask * 0.48);
      celRgb = mix(celRgb, celRgb * vec3(1.09, 1.04, 0.94), highlightMask * 0.32);
    } else if (preset == 1) {
      celRgb = mix(celRgb, celRgb * vec3(0.80, 0.96, 1.14), shadowMask * 0.35);
      celRgb = mix(celRgb, celRgb * vec3(1.08, 1.06, 0.90), highlightMask * 0.30);
    } else {
      celRgb = mix(celRgb, celRgb * vec3(0.96, 0.84, 1.04), shadowMask * 0.38);
      celRgb = mix(celRgb, celRgb * vec3(1.12, 1.02, 0.84), highlightMask * 0.42);
    }

    result = clamp(mix(litRgb, celRgb, celIntensity), 0.0, 1.0);
  }

  // Crisp Cartoon Rim Lighting on characters, NPCs, armor, trees, buildings, and boats
  if (toonRimLight == 1 && lum > 0.035) {
    float ndotv = clamp(dot(N, V), 0.0, 1.0);
    float rimRaw = pow(1.0 - ndotv, 2.8) * (0.35 + 0.65 * clamp(ndotl * 0.5 + 0.5, 0.0, 1.0));
    // Suppress rim glow on flat ground/water tiles so silhouettes pop cleanly
    float verticalMask = 1.0 - smoothstep(0.68, 0.92, upFactor);
    float rimStep = smoothstep(0.36, 0.46, rimRaw * verticalMask);

    vec3 rimCol;
    float rimStrength;
    if (preset == 0) {
      rimCol = vec3(1.00, 0.97, 0.88);
      rimStrength = 0.52;
    } else if (preset == 1) {
      rimCol = vec3(0.94, 1.00, 0.92);
      rimStrength = 0.46;
    } else {
      rimCol = vec3(1.00, 0.86, 0.62);
      rimStrength = 0.50;
    }
    result = clamp(mix(result, mix(result, rimCol, 0.72), rimStep * rimStrength), 0.0, 1.0);
  }

  return result;
}

vec3 presetFogColor(vec3 baseFog, int preset) {
  float fogLum = max(baseFog.r, max(baseFog.g, baseFog.b));
  if (fogLum < 0.05) {
    return baseFog;
  }
  vec3 target;
  if (preset == 0) {
    target = vec3(0.54, 0.84, 0.98);
  } else if (preset == 1) {
    target = vec3(0.58, 0.95, 0.96);
  } else {
    target = vec3(1.00, 0.83, 0.62);
  }
  float blend = smoothstep(0.05, 0.18, fogLum) * 0.58;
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

    float light = fHsl / 127.f;
    vec3 mul = (1.f - textureLightMode) * vec3(light) + textureLightMode * fColor.rgb;
    c = textureColor * vec4(mul, fColor.a);
  } else {
    vec3 hsl = vec3(int(fHsl) >> 10 & 63, int(fHsl) >> 7 & 7, int(fHsl) & 127);
    vec3 rgb = mix(fColor.rgb, hslToRgb(hsl), smoothBanding);
    c = vec4(rgb, fColor.a);
  }

  // Compute crisp geometric flat-shaded face normal from interpolated world position
  vec3 rawN = cross(dFdx(fWorldPos), dFdy(fWorldPos));
  float nLen = length(rawN);
  vec3 N = (nLen > 1e-5) ? (rawN / nLen) : vec3(0.0, -1.0, 0.0);
  vec3 viewVec = fCamPos - fWorldPos;
  float vLen = length(viewVec);
  vec3 V = (vLen > 1e-5) ? (viewVec / vLen) : vec3(0.0, -1.0, 0.0);
  if (dot(N, V) < 0.0) {
    N = -N;
  }

  float upFactor = clamp(-N.y, 0.0, 1.0);
  vec3 L = sunDirection(toonPreset);

  if (toonMaterials == 1) {
    c.rgb = applyStylizedMaterials(c.rgb, N, V, L, upFactor, toonPreset, toonMaterialIntensity);
  }

  c.rgb = applyToonLightingAndCel(c.rgb, N, V, L, upFactor, toonPreset, toonCelIntensity, toonCelBands);

#if COLORBLIND_MODE > 0
  c.rgb = colorblind(c.rgb);
#endif

  vec3 styledFog = presetFogColor(fogColor.rgb, toonPreset);
  vec3 mixedColor = mix(c.rgb, styledFog, fFogAmount);
  FragColor = vec4(mixedColor, c.a);
}
