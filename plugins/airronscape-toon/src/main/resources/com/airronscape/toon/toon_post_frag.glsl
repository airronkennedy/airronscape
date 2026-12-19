#version 330

uniform sampler2D sceneColor;
uniform sampler2D sceneDepth;

uniform vec2 texelSize;
uniform int toonPreset;
uniform float outlineStrength;
uniform float outlineThickness;
uniform float saturation;
uniform float contrast;
uniform int stylizedSky;
uniform float cameraPitch;

in vec2 TexCoord;

out vec4 FragColor;

float linearLogDepth(float rawDepth) {
  // RuneLite uses Reverse-Z: depth = 100 / z, cleared to 0.0 for sky
  float z = (rawDepth <= 0.00001) ? 10000.0 : min(100.0 / rawDepth, 10000.0);
  return log2(max(z, 1.0));
}

float luma(vec3 c) {
  return dot(c, vec3(0.299, 0.587, 0.114));
}

vec3 computeStylizedSky(vec3 baseSky, vec2 uv, int preset, float pitch) {
  float skyBrightness = max(baseSky.r, max(baseSky.g, baseSky.b));
  // Keep underground caves / dark interiors dark
  if (skyBrightness < 0.035) {
    return baseSky;
  }

  float t = clamp(uv.y * 1.12 + (pitch - 0.35) * 0.32, 0.0, 1.0);
  // Subtle cel-banded sky gradient
  float steppedT = mix(t, floor(t * 5.0 + 0.5) / 5.0, (preset == 2) ? 0.20 : 0.35);

  vec3 horizon;
  vec3 mid;
  vec3 zenith;
  if (preset == 0) {
    // Comic / Borderlands: bold vivid graphic sky
    horizon = vec3(0.56, 0.85, 0.98);
    mid     = vec3(0.20, 0.56, 0.93);
    zenith  = vec3(0.10, 0.29, 0.70);
  } else if (preset == 1) {
    // Wind Waker: bright cerulean-to-turquoise ocean sky
    horizon = vec3(0.62, 0.96, 0.95);
    mid     = vec3(0.18, 0.74, 0.95);
    zenith  = vec3(0.07, 0.46, 0.88);
  } else {
    // Cozy Storybook: warm golden-hour pastel sky
    horizon = vec3(0.99, 0.83, 0.64);
    mid     = vec3(0.78, 0.82, 0.93);
    zenith  = vec3(0.45, 0.55, 0.80);
  }

  vec3 skyCol = (steppedT < 0.48)
    ? mix(horizon, mid, steppedT / 0.48)
    : mix(mid, zenith, (steppedT - 0.48) / 0.52);

  float blend = smoothstep(0.035, 0.16, skyBrightness) * 0.82;
  return mix(baseSky, skyCol, blend);
}

vec3 applyPresetColorGrade(vec3 col, int preset, float userSat, float userContrast) {
  vec3 c = col;

  if (preset == 0) {
    // Comic / Borderlands: punchy graphic contrast + rich darks
    c = (c - 0.5) * 1.12 + 0.5;
    float l = luma(c);
    c = mix(vec3(l), c, 1.12);
  } else if (preset == 1) {
    // Wind Waker: vivid turquoise sea, bright emerald grass, lifted sunlit tones
    c = pow(max(c, 0.0), vec3(0.95, 0.94, 0.93));
    float greenBoost = clamp((c.g - max(c.r, c.b)) * 1.6, 0.0, 1.0);
    float blueBoost = clamp((c.b - c.r) * 1.4, 0.0, 1.0);
    c += vec3(-0.02, 0.05, 0.01) * greenBoost;
    c += vec3(-0.02, 0.05, 0.06) * blueBoost;
    float l = luma(c);
    c = mix(vec3(l), c, 1.18);
  } else {
    // Cozy Storybook: golden-hour warmth & soft pastel highlights
    c = c * vec3(1.06, 1.01, 0.92) + vec3(0.025, 0.015, 0.005);
    c = mix(c, smoothstep(0.0, 1.0, c), 0.18);
    float l = luma(c);
    c = mix(vec3(l), c, 0.98);
  }

  // User saturation and contrast sliders
  float lum = luma(c);
  c = mix(vec3(lum), c, userSat);
  c = (c - 0.5) * userContrast + 0.5;

  return clamp(c, 0.0, 1.0);
}

void main() {
  vec3 baseColor = texture(sceneColor, TexCoord).rgb;
  float rawDepth = texture(sceneDepth, TexCoord).r;
  bool isSky = rawDepth <= 0.00001;

  vec3 col = baseColor;
  if (isSky && stylizedSky == 1) {
    col = computeStylizedSky(baseColor, TexCoord, toonPreset, cameraPitch);
  }

  // Apply color grading before ink outlines so ink stays pure & crisp
  col = applyPresetColorGrade(col, toonPreset, saturation, contrast);

  if (outlineStrength > 0.001) {
    vec2 off = texelSize * outlineThickness;

    // 3x3 Depth Sobel (scale-invariant log-depth)
    float dTL = linearLogDepth(texture(sceneDepth, TexCoord + vec2(-off.x,  off.y)).r);
    float dTC = linearLogDepth(texture(sceneDepth, TexCoord + vec2(   0.0,  off.y)).r);
    float dTR = linearLogDepth(texture(sceneDepth, TexCoord + vec2( off.x,  off.y)).r);
    float dML = linearLogDepth(texture(sceneDepth, TexCoord + vec2(-off.x,    0.0)).r);
    float dMR = linearLogDepth(texture(sceneDepth, TexCoord + vec2( off.x,    0.0)).r);
    float dBL = linearLogDepth(texture(sceneDepth, TexCoord + vec2(-off.x, -off.y)).r);
    float dBC = linearLogDepth(texture(sceneDepth, TexCoord + vec2(   0.0, -off.y)).r);
    float dBR = linearLogDepth(texture(sceneDepth, TexCoord + vec2( off.x, -off.y)).r);

    float gxD = -dTL - 2.0 * dML - dBL + dTR + 2.0 * dMR + dBR;
    float gyD = -dTL - 2.0 * dTC - dTR + dBL + 2.0 * dBC + dBR;
    float depthGrad = sqrt(gxD * gxD + gyD * gyD);

    // 3x3 Color Sobel for interior comic details (skipped on pure sky pixels)
    float colorGrad = 0.0;
    if (!isSky) {
      vec3 cTL = texture(sceneColor, TexCoord + vec2(-off.x,  off.y)).rgb;
      vec3 cTC = texture(sceneColor, TexCoord + vec2(   0.0,  off.y)).rgb;
      vec3 cTR = texture(sceneColor, TexCoord + vec2( off.x,  off.y)).rgb;
      vec3 cML = texture(sceneColor, TexCoord + vec2(-off.x,    0.0)).rgb;
      vec3 cMR = texture(sceneColor, TexCoord + vec2( off.x,    0.0)).rgb;
      vec3 cBL = texture(sceneColor, TexCoord + vec2(-off.x, -off.y)).rgb;
      vec3 cBC = texture(sceneColor, TexCoord + vec2(   0.0, -off.y)).rgb;
      vec3 cBR = texture(sceneColor, TexCoord + vec2( off.x, -off.y)).rgb;

      vec3 gxC = -cTL - 2.0 * cML - cBL + cTR + 2.0 * cMR + cBR;
      vec3 gyC = -cTL - 2.0 * cTC - cTR + cBL + 2.0 * cBC + cBR;
      colorGrad = length(gxC) + length(gyC);
    }

    // Distance attenuation so fogged far scenery does not clutter with black lines
    float centerZ = isSky ? 10000.0 : min(100.0 / rawDepth, 10000.0);
    float distFade = isSky ? 1.0 : (1.0 - smoothstep(4200.0, 8800.0, centerZ));

    float depthEdge;
    float colorEdge;
    vec3 inkColor;

    if (toonPreset == 0) {
      // Comic / Borderlands: bold crisp black ink on silhouettes + strong interior lines
      depthEdge = smoothstep(0.32, 0.92, depthGrad);
      colorEdge = smoothstep(0.55, 1.35, colorGrad) * 0.72 * distFade;
      inkColor = vec3(0.05, 0.04, 0.06);
    } else if (toonPreset == 1) {
      // Wind Waker: crisp clean silhouettes, lighter interior detail lines
      depthEdge = smoothstep(0.38, 1.05, depthGrad) * 0.90;
      colorEdge = smoothstep(0.75, 1.65, colorGrad) * 0.42 * distFade;
      inkColor = vec3(0.08, 0.13, 0.20);
    } else {
      // Cozy Storybook: warm sepia hand-inked outlines
      depthEdge = smoothstep(0.42, 1.15, depthGrad) * 0.80;
      colorEdge = smoothstep(0.72, 1.60, colorGrad) * 0.45 * distFade;
      inkColor = vec3(0.24, 0.16, 0.12);
    }

    float edge = clamp(max(depthEdge, colorEdge), 0.0, 1.0) * outlineStrength;
    col = mix(col, inkColor, edge);
  }

  FragColor = vec4(col, 1.0);
}
