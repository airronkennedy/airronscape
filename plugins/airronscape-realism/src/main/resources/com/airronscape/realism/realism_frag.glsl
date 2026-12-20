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
uniform sampler2DArray realismAlbedoArray;
uniform sampler2DArray realismNormalArray;
uniform float brightness;
uniform float smoothBanding;
uniform vec4 fogColor;
uniform float textureLightMode;

uniform int realismPreset;
uniform float realismTime;
uniform int realismMaterials;
uniform float realismMaterialStrength;
uniform int realismHdTextures;
uniform float realismHdStrength;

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

const float PI = 3.14159265359;

// HD Texture Array Layer Indices
const float LAYER_GRASS = 0.0;
const float LAYER_STONE = 1.0;
const float LAYER_WOOD  = 2.0;
const float LAYER_EARTH = 3.0;
const float LAYER_METAL = 4.0;
const float LAYER_WATER = 5.0;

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
  p = fract(p * vec2(127.1, 311.7));
  p += dot(p, p + 34.32);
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

float fbm2(vec2 p) {
  float v = 0.0;
  float amp = 0.52;
  mat2 rot = mat2(0.80, 0.60, -0.60, 0.80);
  for (int i = 0; i < 3; ++i) {
    v += amp * valueNoise(p);
    p = rot * p * 2.07 + vec2(13.1, 7.7);
    amp *= 0.48;
  }
  return v;
}

// World-space triplanar HD Albedo sampling from GL_TEXTURE_2D_ARRAY
vec3 sampleTriplanarAlbedo(vec3 tilePos, vec3 N, float layer, float scale) {
  vec3 w = pow(abs(N), vec3(4.0));
  w /= max(w.x + w.y + w.z, 0.0001);
  vec3 p = tilePos * scale;
  vec3 cx = texture(realismAlbedoArray, vec3(p.zy, layer)).rgb;
  vec3 cy = texture(realismAlbedoArray, vec3(p.xz, layer)).rgb;
  vec3 cz = texture(realismAlbedoArray, vec3(p.xy, layer)).rgb;
  return cx * w.x + cy * w.y + cz * w.z;
}

// World-space triplanar HD Normal Map perturbation (Whiteout triplanar blend)
vec3 sampleTriplanarNormal(vec3 tilePos, vec3 N, float layer, float scale, float bumpStrength) {
  vec3 w = pow(abs(N), vec3(4.0));
  w /= max(w.x + w.y + w.z, 0.0001);
  vec3 p = tilePos * scale;

  vec3 tnx = texture(realismNormalArray, vec3(p.zy, layer)).xyz * 2.0 - 1.0;
  vec3 tny = texture(realismNormalArray, vec3(p.xz, layer)).xyz * 2.0 - 1.0;
  vec3 tnz = texture(realismNormalArray, vec3(p.xy, layer)).xyz * 2.0 - 1.0;

  tnx.xy *= bumpStrength;
  tny.xy *= bumpStrength;
  tnz.xy *= bumpStrength;

  // Swizzle tangent-space normals into world space aligned with surface normal N
  vec3 nx = vec3(0.0, tnx.y, tnx.x) + vec3(N.x, 0.0, 0.0);
  vec3 ny = vec3(tny.x, 0.0, tny.y) + vec3(0.0, N.y, 0.0);
  vec3 nz = vec3(tnz.x, tnz.y, 0.0) + vec3(0.0, 0.0, N.z);

  return normalize(nx * w.x + ny * w.y + nz * w.z + N * 0.25);
}

// Detail-preserving soft-light / luminance-centered blend so OSRS colors stay recognizable
vec3 blendHdDetail(vec3 baseCol, vec3 hdTex, float strength) {
  float texLuma = dot(hdTex, vec3(0.299, 0.587, 0.114));
  // Center texture brightness around 1.0 so it adds crisp grain/crevices without darkening/brightening flatly
  vec3 detailMod = mix(vec3(1.0), clamp(hdTex / max(texLuma, 0.18), 0.65, 1.45) * mix(0.72, 1.28, texLuma), strength * 0.72);
  vec3 softBlend = mix(baseCol, baseCol * detailMod, strength);
  // Subtle tint pull toward the real HD albedo
  return mix(softBlend, mix(softBlend, hdTex, 0.22), strength * 0.55);
}

// Procedural triplanar bump fallback when HD textures are toggled off
float triplanarNoise(vec3 pos, vec3 nAbs, float scale) {
  vec3 w = pow(nAbs, vec3(4.0));
  w /= max(w.x + w.y + w.z, 0.0001);
  vec3 p = pos * scale;
  return fbm2(p.yz) * w.x + fbm2(p.xz) * w.y + fbm2(p.xy) * w.z;
}

vec3 perturbProceduralNormal(vec3 N, vec3 tilePos, float scale, float bumpAmt) {
  vec3 nAbs = abs(N);
  float eps = 0.035;
  float h0 = triplanarNoise(tilePos, nAbs, scale);
  float hx = triplanarNoise(tilePos + vec3(eps, 0.0, 0.0), nAbs, scale);
  float hy = triplanarNoise(tilePos + vec3(0.0, eps, 0.0), nAbs, scale);
  float hz = triplanarNoise(tilePos + vec3(0.0, 0.0, eps), nAbs, scale);
  vec3 grad = vec3(hx - h0, hy - h0, hz - h0) / eps;
  grad -= N * dot(grad, N);
  return normalize(N - grad * bumpAmt);
}

// Sailing / Open Ocean: Dual-scrolling crossed HD water normal-map ripples + Gerstner swell (OSRS up is -Y)
vec3 computeOceanWaterNormal(vec2 xzTile, float t, float strength, bool useHd, float hdStr, out float foamMask) {
  vec2 g = vec2(0.0);

  // Subtle multi-directional open-ocean swells so large expanses of sea breathe naturally
  float p1 = dot(xzTile, vec2(0.85, 0.55)) + t * 1.15;
  g += vec2(0.85, 0.55) * cos(p1) * 0.036;

  float p2 = dot(xzTile, vec2(-0.68, 1.05)) + t * 1.42;
  g += vec2(-0.68, 1.05) * cos(p2) * 0.028;

  float p3 = dot(xzTile, vec2(1.65, -1.32)) - t * 1.85;
  g += vec2(1.65, -1.32) * cos(p3) * 0.018;

  foamMask = 0.0;

  if (useHd && hdStr > 0.001) {
    // Dual-scrolling crossed HD water normal maps at different scales & rotated axes so waves NEVER visibly repeat
    vec2 uv1 = xzTile * 0.36 + vec2(t * 0.042, t * 0.028);
    mat2 rot = mat2(0.766, -0.643, 0.643, 0.766); // ~40 degree cross angle
    vec2 uv2 = (rot * xzTile) * 0.63 + vec2(-t * 0.034, t * 0.049);
    vec2 uv3 = xzTile * 1.25 + vec2(t * 0.021, -t * 0.031);

    vec3 n1 = texture(realismNormalArray, vec3(uv1, LAYER_WATER)).xyz * 2.0 - 1.0;
    vec3 n2 = texture(realismNormalArray, vec3(uv2, LAYER_WATER)).xyz * 2.0 - 1.0;
    vec3 n3 = texture(realismNormalArray, vec3(uv3, LAYER_WATER)).xyz * 2.0 - 1.0;

    vec2 hdSlope = (n1.xy * 0.52 + n2.xy * 0.44 + n3.xy * 0.22) * (0.68 * hdStr);
    g += hdSlope;

    // Sample caustic/foam map across dual scrolls for crisp wave-crest seafoam
    vec3 a1 = texture(realismAlbedoArray, vec3(uv1, LAYER_WATER)).rgb;
    vec3 a2 = texture(realismAlbedoArray, vec3(uv2, LAYER_WATER)).rgb;
    float crest = (a1.r + a2.r) * 0.5;
    foamMask = smoothstep(0.56, 0.78, crest) * hdStr;
  } else {
    vec2 rUv1 = xzTile * 3.4 + vec2(t * 0.28, -t * 0.22);
    vec2 rUv2 = xzTile * 5.8 + vec2(-t * 0.24, t * 0.34);
    float eps = 0.05;
    float h0 = valueNoise(rUv1) * 0.6 + valueNoise(rUv2) * 0.4;
    float hx = valueNoise(rUv1 + vec2(eps, 0.0)) * 0.6 + valueNoise(rUv2 + vec2(eps, 0.0)) * 0.4;
    float hz = valueNoise(rUv1 + vec2(0.0, eps)) * 0.6 + valueNoise(rUv2 + vec2(0.0, eps)) * 0.4;
    g += vec2(hx - h0, hz - h0) * (1.2 / eps) * 0.05;
    foamMask = smoothstep(0.68, 0.86, h0) * 0.65;
  }

  g *= strength;
  return normalize(vec3(-g.x, -1.0, -g.y));
}

// Cook-Torrance GGX PBR microfacet functions
float distributionGGX(float NdotH, float roughness) {
  float a = roughness * roughness;
  float a2 = a * a;
  float denom = NdotH * NdotH * (a2 - 1.0) + 1.0;
  return a2 / max(PI * denom * denom, 0.0001);
}

float geometrySchlickGGX(float NdotV, float roughness) {
  float r = roughness + 1.0;
  float k = (r * r) / 8.0;
  return NdotV / max(NdotV * (1.0 - k) + k, 0.0001);
}

float geometrySmith(float NdotV, float NdotL, float roughness) {
  return geometrySchlickGGX(NdotV, roughness) * geometrySchlickGGX(NdotL, roughness);
}

vec3 fresnelSchlick(float cosTheta, vec3 F0) {
  return F0 + (1.0 - F0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

// Preset lighting & environment parameters (OSRS up is -Y)
void getPresetLighting(
    int preset,
    out vec3 sunDir,
    out vec3 sunColor,
    out vec3 skyZenith,
    out vec3 skyHorizon,
    out vec3 groundBounce,
    out float sunStrength,
    out float ambientStrength) {
  if (preset == 0) {
    // Realistic Day: crisp natural daylight, deep blue sky fill
    sunDir = normalize(vec3(0.55, -0.74, 0.39));
    sunColor = vec3(1.04, 0.99, 0.91);
    skyZenith = vec3(0.24, 0.48, 0.86);
    skyHorizon = vec3(0.68, 0.81, 0.94);
    groundBounce = vec3(0.28, 0.25, 0.20);
    sunStrength = 1.28;
    ambientStrength = 0.56;
  } else if (preset == 1) {
    // Golden Hour: warm low-angle amber sun, soft twilight sky fill
    sunDir = normalize(vec3(0.76, -0.34, 0.55));
    sunColor = vec3(1.24, 0.75, 0.38);
    skyZenith = vec3(0.26, 0.35, 0.62);
    skyHorizon = vec3(0.96, 0.62, 0.36);
    groundBounce = vec3(0.32, 0.20, 0.13);
    sunStrength = 1.44;
    ambientStrength = 0.48;
  } else if (preset == 2) {
    // Moody Skyrim: cool overcast Nordic lighting, misty slate sky
    sunDir = normalize(vec3(0.45, -0.78, 0.43));
    sunColor = vec3(0.84, 0.90, 0.97);
    skyZenith = vec3(0.28, 0.36, 0.46);
    skyHorizon = vec3(0.56, 0.63, 0.69);
    groundBounce = vec3(0.18, 0.21, 0.18);
    sunStrength = 0.88;
    ambientStrength = 0.62;
  } else {
    // Moonlit Night: deep sapphire moonlight, silver rim & glints
    sunDir = normalize(vec3(-0.48, -0.72, 0.50));
    sunColor = vec3(0.46, 0.62, 0.96);
    skyZenith = vec3(0.05, 0.09, 0.20);
    skyHorizon = vec3(0.12, 0.20, 0.38);
    groundBounce = vec3(0.05, 0.07, 0.11);
    sunStrength = 0.80;
    ambientStrength = 0.36;
  }
}

// Analytical environment reflection for ocean water and metallic surfaces
vec3 sampleEnvironment(vec3 R, vec3 skyZenith, vec3 skyHorizon, vec3 groundBounce, vec3 sunDir, vec3 sunColor) {
  float up = clamp(-R.y, -1.0, 1.0);
  vec3 env;
  if (up >= 0.0) {
    env = mix(skyHorizon, skyZenith, pow(up, 0.55));
  } else {
    env = mix(skyHorizon * 0.68, groundBounce, clamp(-up * 2.2, 0.0, 1.0));
  }
  float sunAlign = max(dot(R, sunDir), 0.0);
  env += sunColor * (pow(sunAlign, 64.0) * 1.15 + pow(sunAlign, 10.0) * 0.18);
  // Subtle cosmic nebula & starlight sheen reflected in grazing-angle ocean water
  float cosmicBand = smoothstep(0.05, 0.65, up);
  float neb = 0.5 + 0.5 * sin(R.x * 4.5 + R.z * 3.2);
  vec3 cosmicTint = mix(vec3(0.14, 0.10, 0.34), vec3(0.08, 0.28, 0.42), neb);
  env += cosmicTint * cosmicBand * 0.22;
  return env;
}

void main() {
  vec4 c;

  if (fTextureId > 0) {
    vec4 textureColor = texture(textures, vec3(fUv, float(fTextureId - 1)));
    if (textureColor.a == 0.f) {
      discard;
    }

    vec4 textureColor2 = textureColor;
    textureColor2.rgb = pow(textureColor2.rgb, vec3(brightness));

    vec4 hslColor = fColor;
    hslColor.rgb = mix(hslColor.rgb, hslToRgb(vec3(int(fHsl) >> 10 & 63, int(fHsl) >> 7 & 7, int(fHsl) & 127)), smoothBanding);
    hslColor.rgb = pow(hslColor.rgb, vec3(brightness));

    c = mix(textureColor2 * hslColor, textureColor2 * vec4(hslColor.rgb, 1.0), textureLightMode);
    c.a = textureColor.a * fColor.a;
  } else {
    vec3 rgb = mix(fColor.rgb, hslToRgb(vec3(int(fHsl) >> 10 & 63, int(fHsl) >> 7 & 7, int(fHsl) & 127)), smoothBanding);
    rgb = pow(rgb, vec3(brightness));
    c = vec4(rgb, fColor.a);
  }

  vec3 baseRgb = clamp(c.rgb, 0.0, 1.0);
  vec3 hsv = rgbToHsv(baseRgb);
  float H = hsv.x;
  float S = hsv.y;
  float Val = hsv.z;

  // Keep pitch-black underground voids untouched
  if (Val >= 0.025) {
    vec3 dpdx = dFdx(fWorldPos);
    vec3 dpdy = dFdy(fWorldPos);
    vec3 geomN = cross(dpdx, dpdy);
    float nLen = length(geomN);
    vec3 N = (nLen > 1.0e-5) ? (geomN / nLen) : vec3(0.0, -1.0, 0.0);

    vec3 V = normalize(fCamPos - fWorldPos);
    if (dot(N, V) < 0.0) {
      N = -N;
    }

    float upFactor = clamp(-N.y, 0.0, 1.0);
    vec3 tilePos = fWorldPos * (1.0 / 128.0);
    float camDistTiles = length(fCamPos - fWorldPos) * (1.0 / 128.0);
    float detailFade = 1.0 - smoothstep(28.0, 68.0, camDistTiles);
    float matStr = (realismMaterials == 1) ? clamp(realismMaterialStrength, 0.0, 1.0) : 0.0;
    bool useHd = (realismHdTextures == 1);
    float hdStr = useHd ? clamp(realismHdStrength, 0.0, 1.0) : 0.0;

    vec3 sunDir;
    vec3 sunColor;
    vec3 skyZenith;
    vec3 skyHorizon;
    vec3 groundBounce;
    float sunStrength;
    float ambientStrength;
    getPresetLighting(
        realismPreset,
        sunDir,
        sunColor,
        skyZenith,
        skyHorizon,
        groundBounce,
        sunStrength,
        ambientStrength);

    vec3 albedo = baseRgb;
    float roughness = 0.78;
    float metallic = 0.0;
    float subsurface = 0.0;
    float emissive = 0.0;
    float waterFactor = 0.0;
    float cavityAo = 1.0;

    // --- MAGIC & SPELLS EMISSIVE DETECTION ---
    // Radiant golden High Alch sparkles, fiery orange/red spells & torches, cyan/ice, arcane purple/magenta, bright emerald nature magic
    float isFireAlchGlow = (1.0 - smoothstep(0.16, 0.21, H) + smoothstep(0.92, 0.98, H)) * smoothstep(0.45, 0.72, S) * smoothstep(0.74, 0.90, Val);
    float isCyanArcane   = smoothstep(0.46, 0.54, H) * (1.0 - smoothstep(0.60, 0.68, H)) * smoothstep(0.58, 0.82, S) * smoothstep(0.76, 0.92, Val);
    float isPurpleArcane = smoothstep(0.71, 0.78, H) * (1.0 - smoothstep(0.90, 0.95, H)) * smoothstep(0.48, 0.75, S) * smoothstep(0.68, 0.88, Val);
    float isEmeraldMagic = smoothstep(0.28, 0.34, H) * (1.0 - smoothstep(0.42, 0.46, H)) * smoothstep(0.72, 0.90, S) * smoothstep(0.82, 0.94, Val);
    // Avoid mistaking flat ocean water for cyan magic
    isCyanArcane *= (1.0 - smoothstep(0.78, 0.95, upFactor));
    emissive = clamp(max(max(isFireAlchGlow, isCyanArcane * 0.95), max(isPurpleArcane * 0.95, isEmeraldMagic * 0.85)), 0.0, 1.0);

    if (matStr > 0.001 || hdStr > 0.001) {
      float effMat = max(matStr, hdStr * 0.75);

      // 1. Open Ocean & Water (horizontal blue/cyan surfaces)
      float isWaterHue = smoothstep(0.46, 0.52, H) * (1.0 - smoothstep(0.69, 0.75, H));
      float isWater = isWaterHue * smoothstep(0.16, 0.34, S) * smoothstep(0.70, 0.90, upFactor) * (1.0 - emissive);

      // 2. Natural Foliage & Grass
      float isFoliageHue = smoothstep(0.16, 0.22, H) * (1.0 - smoothstep(0.42, 0.48, H));
      float isFoliage = isFoliageHue * smoothstep(0.16, 0.34, S) * (1.0 - isWater) * (1.0 - emissive);

      // 3. Wood Planks & Boat Timber (warm browns/ochres on hulls, decks, docks, structures)
      float isWoodHue = smoothstep(0.03, 0.06, H) * (1.0 - smoothstep(0.12, 0.16, H));
      float isWood = isWoodHue * smoothstep(0.22, 0.42, S) * smoothstep(0.10, 0.28, Val) * (1.0 - smoothstep(0.68, 0.82, Val)) * (1.0 - isWater) * (1.0 - emissive);
      // Differentiate horizontal boat decks vs dirt terrain: decks/timbers are richer brown; sand/earth is paler or yellower
      float isEarthHue = smoothstep(0.06, 0.10, H) * (1.0 - smoothstep(0.16, 0.20, H));
      float isEarth = isEarthHue * smoothstep(0.14, 0.34, S) * smoothstep(0.62, 0.85, upFactor) * (1.0 - isFoliage) * (1.0 - isWater) * (1.0 - emissive);
      isWood *= (1.0 - isEarth * 0.85);

      // 4. Sunlit Boat Sails & Bright Cloth (vertical/angled bright white or warm cream surfaces)
      float isSail = (1.0 - smoothstep(0.08, 0.18, S)) * smoothstep(0.76, 0.88, Val) * (1.0 - smoothstep(0.62, 0.84, upFactor)) * (1.0 - isWater) * (1.0 - emissive);

      // 5. Stone, Rock & Cobblestone
      float isStone = (1.0 - smoothstep(0.14, 0.26, S)) * smoothstep(0.10, 0.22, Val) * (1.0 - smoothstep(0.74, 0.84, Val)) * (1.0 - isWater) * (1.0 - isSail) * (1.0 - emissive);

      // 6. Metals, Armor & Weapons
      float isBrightSteel = (1.0 - smoothstep(0.10, 0.22, S)) * smoothstep(0.58, 0.76, Val) * (1.0 - smoothstep(0.70, 0.90, upFactor)) * (1.0 - isSail);
      float isGold = smoothstep(0.09, 0.12, H) * (1.0 - smoothstep(0.16, 0.19, H)) * smoothstep(0.45, 0.70, S) * smoothstep(0.48, 0.72, Val) * (1.0 - smoothstep(0.72, 0.92, upFactor));
      float isColoredMetal = (smoothstep(0.50, 0.62, H) * (1.0 - smoothstep(0.70, 0.78, H)) + (1.0 - smoothstep(0.03, 0.06, H)) + smoothstep(0.95, 0.99, H)) * smoothstep(0.38, 0.62, S) * smoothstep(0.28, 0.50, Val) * (1.0 - smoothstep(0.65, 0.88, upFactor));
      float isMetal = clamp(max(max(isBrightSteel, isGold), isColoredMetal * 0.75), 0.0, 1.0) * (1.0 - isWater) * (1.0 - isFoliage) * (1.0 - emissive);

      // --- APPLY SAILING / OPEN OCEAN WATER (LAYER 5) ---
      if (isWater > 0.01) {
        float w = isWater * effMat;
        waterFactor = w;
        float foamMask = 0.0;
        vec3 waterN = computeOceanWaterNormal(tilePos.xz, realismTime, mix(0.48, 1.0, detailFade), useHd, hdStr, foamMask);
        N = normalize(mix(N, waterN, w));

        // Deep ocean emerald-to-sapphire color depth matched to Time-of-Day preset
        vec3 deepOcean;
        vec3 shallowOcean;
        if (realismPreset == 0) {
          deepOcean    = vec3(0.025, 0.14, 0.28);
          shallowOcean = vec3(0.06, 0.34, 0.42);
        } else if (realismPreset == 1) {
          deepOcean    = vec3(0.04, 0.12, 0.24);
          shallowOcean = vec3(0.14, 0.28, 0.34);
        } else if (realismPreset == 2) {
          deepOcean    = vec3(0.03, 0.10, 0.16);
          shallowOcean = vec3(0.08, 0.22, 0.26);
        } else {
          deepOcean    = vec3(0.015, 0.045, 0.12);
          shallowOcean = vec3(0.04, 0.11, 0.22);
        }
        float swellTint = fbm2(tilePos.xz * 0.35 + vec2(realismTime * 0.03, -realismTime * 0.02));
        vec3 oceanBase = mix(deepOcean, shallowOcean, clamp(Val * 0.72 + swellTint * 0.28, 0.0, 1.0));

        // Subtle wave-crest & hull-edge seafoam highlights
        vec3 foamColor = (realismPreset == 1) ? vec3(0.95, 0.84, 0.72) : ((realismPreset == 3) ? vec3(0.45, 0.56, 0.74) : vec3(0.84, 0.92, 0.96));
        oceanBase = mix(oceanBase, foamColor, foamMask * 0.26 * detailFade);

        albedo = mix(albedo, oceanBase, w * 0.86);
        roughness = mix(roughness, 0.06, w);
      }

      // --- APPLY NATURAL FOLIAGE & GRASS (LAYER 0) ---
      if (isFoliage > 0.01) {
        float w = isFoliage * effMat;
        vec3 naturalHsv = hsv;
        naturalHsv.x = mix(naturalHsv.x, clamp(naturalHsv.x, 0.23, 0.37), 0.45);
        naturalHsv.y *= (realismPreset == 2) ? 0.72 : 0.82;
        naturalHsv.z *= 0.94;
        vec3 groundedGreen = hsvToRgb(naturalHsv);

        if (useHd && hdStr > 0.001) {
          vec3 hdGrass = sampleTriplanarAlbedo(tilePos, N, LAYER_GRASS, 0.52);
          groundedGreen = blendHdDetail(groundedGreen, hdGrass, hdStr * 0.82);
          if (detailFade > 0.02) {
            vec3 hdN = sampleTriplanarNormal(tilePos, N, LAYER_GRASS, 0.52, 0.65 * hdStr * detailFade);
            N = normalize(mix(N, hdN, w));
          }
        } else if (detailFade > 0.02) {
          vec3 foliageN = perturbProceduralNormal(N, tilePos, mix(4.5, 8.0, upFactor), 0.22 * detailFade * w);
          N = normalize(mix(N, foliageN, w));
        }

        albedo = mix(albedo, groundedGreen, w * 0.86);
        roughness = mix(roughness, 0.72, w);
        subsurface = mix(subsurface, 0.55, w);
      }

      // --- APPLY WOOD PLANKS & WET BOAT TIMBER (LAYER 2) ---
      if (isWood > 0.01) {
        float w = isWood * effMat;
        vec3 richWood = albedo * vec3(1.03, 0.97, 0.90);
        if (useHd && hdStr > 0.001) {
          vec3 hdWood = sampleTriplanarAlbedo(tilePos, N, LAYER_WOOD, 0.62);
          richWood = blendHdDetail(richWood, hdWood, hdStr * 0.88);
          if (detailFade > 0.02) {
            vec3 hdN = sampleTriplanarNormal(tilePos, N, LAYER_WOOD, 0.62, 0.72 * hdStr * detailFade);
            N = normalize(mix(N, hdN, w));
          }
        } else if (detailFade > 0.02) {
          vec3 woodN = perturbProceduralNormal(N, tilePos, 5.0, 0.18 * detailFade * w);
          N = normalize(mix(N, woodN, w));
        }
        albedo = mix(albedo, richWood, w * 0.85);
        // Wet-varnished boat timber & planks catch crisp sunlight specular
        roughness = mix(roughness, 0.42, w);
      }

      // --- APPLY SUNLIT BOAT SAILS & CLOTH ---
      if (isSail > 0.01) {
        float w = isSail * effMat;
        // Subtle woven canvas texture & warm backlit sunlit cloth warmth
        float weave = valueNoise(tilePos.xy * 18.0 + tilePos.zy * 18.0);
        vec3 sailCol = albedo * mix(0.95, 1.04, weave) * vec3(1.02, 1.00, 0.96);
        albedo = mix(albedo, sailCol, w * 0.70);
        roughness = mix(roughness, 0.76, w);
        subsurface = mix(subsurface, 0.72, w);
      }

      // --- APPLY EARTH, SAND & TERRAIN (LAYER 3) ---
      if (isEarth > 0.01) {
        float w = isEarth * effMat;
        vec3 earthCol = albedo;
        if (useHd && hdStr > 0.001) {
          vec3 hdEarth = sampleTriplanarAlbedo(tilePos, N, LAYER_EARTH, 0.48);
          earthCol = blendHdDetail(earthCol, hdEarth, hdStr * 0.84);
          if (detailFade > 0.02) {
            vec3 hdN = sampleTriplanarNormal(tilePos, N, LAYER_EARTH, 0.48, 0.68 * hdStr * detailFade);
            N = normalize(mix(N, hdN, w));
          }
        } else if (detailFade > 0.02) {
          vec3 earthN = perturbProceduralNormal(N, tilePos, 7.5, 0.20 * detailFade * w);
          N = normalize(mix(N, earthN, w));
        }
        albedo = mix(albedo, earthCol, w * 0.82);
        roughness = mix(roughness, 0.88, w);
      }

      // --- APPLY STONE, ROCK & COBBLESTONE (LAYER 1) ---
      if (isStone > 0.01) {
        float w = isStone * effMat * (1.0 - isMetal * 0.7);
        vec3 stoneCol = albedo;
        if (useHd && hdStr > 0.001) {
          vec3 hdStone = sampleTriplanarAlbedo(tilePos, N, LAYER_STONE, 0.44);
          stoneCol = blendHdDetail(stoneCol, hdStone, hdStr * 0.86);
          float stoneLuma = dot(hdStone, vec3(0.299, 0.587, 0.114));
          cavityAo = mix(cavityAo, mix(0.76, 1.06, smoothstep(0.18, 0.68, stoneLuma)), w * hdStr * 0.75);
          if (detailFade > 0.02) {
            vec3 hdN = sampleTriplanarNormal(tilePos, N, LAYER_STONE, 0.44, 0.82 * hdStr * detailFade);
            N = normalize(mix(N, hdN, w));
          }
        } else {
          float rockFbm = triplanarNoise(tilePos, abs(N), 3.6);
          cavityAo = mix(cavityAo, mix(0.76, 1.06, smoothstep(0.24, 0.62, rockFbm)), w * 0.80);
          if (detailFade > 0.02) {
            vec3 stoneN = perturbProceduralNormal(N, tilePos, 3.8, 0.26 * detailFade * w);
            N = normalize(mix(N, stoneN, w));
          }
        }
        albedo = mix(albedo, stoneCol, w * 0.86);
        float stoneRough = (realismPreset == 2) ? 0.52 : 0.85;
        roughness = mix(roughness, stoneRough, w);
      }

      // --- APPLY BRUSHED METAL, ARMOR & WEAPONS (LAYER 4) ---
      if (isMetal > 0.01) {
        float w = isMetal * effMat;
        if (useHd && hdStr > 0.001) {
          vec3 hdMetal = sampleTriplanarAlbedo(tilePos, N, LAYER_METAL, 1.35);
          albedo = mix(albedo, blendHdDetail(albedo, hdMetal, hdStr * 0.62), w);
          if (detailFade > 0.02) {
            vec3 hdN = sampleTriplanarNormal(tilePos, N, LAYER_METAL, 1.35, 0.34 * hdStr * detailFade);
            N = normalize(mix(N, hdN, w));
          }
        }
        metallic = mix(metallic, 0.84, w);
        roughness = mix(roughness, 0.22, w);
      }
    }

    // Convert albedo to linear light space for physically-based shading
    vec3 linAlbedo = pow(max(albedo, 0.001), vec3(2.2)) * cavityAo;

    // PBR Direct Lighting (Cook-Torrance GGX)
    vec3 L = sunDir;
    vec3 Hvec = normalize(V + L);
    float NdotL = max(dot(N, L), 0.0);
    float NdotV = max(dot(N, V), 0.001);
    float NdotH = max(dot(N, Hvec), 0.0);
    float HdotV = max(dot(Hvec, V), 0.0);

    vec3 F0 = mix(vec3(0.04), linAlbedo, metallic);
    if (waterFactor > 0.01) {
      F0 = mix(F0, vec3(0.028), waterFactor);
    }

    float D = distributionGGX(NdotH, roughness);
    float G = geometrySmith(NdotV, max(NdotL, 0.001), roughness);
    vec3 F = fresnelSchlick(HdotV, F0);

    vec3 kS = F;
    vec3 kD = (vec3(1.0) - kS) * (1.0 - metallic);

    vec3 specDirect = (D * G * F) / max(4.0 * NdotV * max(NdotL, 0.001), 0.001);
    specDirect = min(specDirect, vec3(4.2));

    // Extra shimmering sun/moon glitter path across open ocean waves
    if (waterFactor > 0.01) {
      float glitter = pow(NdotH, 160.0) * 2.4 + pow(NdotH, 28.0) * 0.28;
      specDirect += sunColor * glitter * waterFactor;
    }

    float diffWrap = clamp((dot(N, L) + 0.14) / 1.14, 0.0, 1.0);
    vec3 directLit = (kD * linAlbedo * (1.0 / PI) * 2.4 * diffWrap + specDirect * NdotL) * sunColor * sunStrength;

    // Warm backlit subsurface scattering for foliage & sunlit boat sails
    if (subsurface > 0.01) {
      float sss = pow(clamp(dot(V, -L), 0.0, 1.0), 3.0) * 0.48 + max(0.0, -dot(N, L)) * 0.20;
      directLit += linAlbedo * sunColor * sss * subsurface * 0.68;
    }

    // Hemisphere Sky/Ground Ambient + Analytical Sky/Horizon Reflection
    float hemi = clamp(-N.y * 0.5 + 0.5, 0.0, 1.0);
    vec3 skyFill = mix(skyHorizon, skyZenith, 0.45);
    vec3 hemiAmbient = mix(groundBounce, skyFill, hemi) * ambientStrength;

    vec3 R = reflect(-V, N);
    vec3 envCol = sampleEnvironment(R, skyZenith, skyHorizon, groundBounce, sunDir, sunColor);
    vec3 envFresnel = fresnelSchlick(NdotV, F0);
    float envRoughAtten = (1.0 - roughness) * (1.0 - roughness * 0.5);
    // Boost grazing-angle Fresnel sky reflection on open ocean water
    float envBoost = mix(mix(0.65, 1.38, metallic), 1.45, waterFactor);
    vec3 ambientSpec = envCol * envFresnel * envRoughAtten * envBoost;

    vec3 ambientLit = kD * linAlbedo * hemiAmbient + ambientSpec;

    // Preserve OSRS's baked vertex lighting variation gently
    float bakedLuma = dot(baseRgb, vec3(0.299, 0.587, 0.114));
    float shadowAnchor = mix(0.55, 1.12, smoothstep(0.05, 0.65, bakedLuma));
    vec3 finalLin = (directLit + ambientLit) * shadowAnchor;

    // Radiant HDR emissive boost for magic spells, High Alch sparkles, runes, torches, and fires
    if (emissive > 0.01) {
      float magicBoost = (realismPreset == 3) ? 2.45 : 1.75;
      vec3 radiant = linAlbedo * magicBoost + linAlbedo * vec3(0.45);
      finalLin = mix(finalLin, radiant, emissive);
    }

    // Soft shoulder compression before sRGB conversion to preserve bright highlights for filmic bloom
    finalLin = finalLin / (1.0 + finalLin * 0.16);
    c.rgb = pow(clamp(finalLin, 0.0, 1.0), vec3(1.0 / 2.2));
  }

  // Blend with atmosphere-matched edge fog
  vec3 edgeFog = fogColor.rgb;
  float fogBright = max(edgeFog.r, max(edgeFog.g, edgeFog.b));
  if (fogBright > 0.035) {
    if (realismPreset == 0) {
      edgeFog = mix(edgeFog, vec3(0.64, 0.78, 0.92), 0.55);
    } else if (realismPreset == 1) {
      edgeFog = mix(edgeFog, vec3(0.86, 0.58, 0.38), 0.62);
    } else if (realismPreset == 2) {
      edgeFog = mix(edgeFog, vec3(0.50, 0.57, 0.63), 0.65);
    } else {
      edgeFog = mix(edgeFog, vec3(0.07, 0.12, 0.24), 0.78);
    }
  }
  c.rgb = mix(c.rgb, edgeFog, fFogAmount);

#if COLORBLIND_MODE > 0
  c.rgb = colorblind(c.rgb);
#endif

  FragColor = c;
}
