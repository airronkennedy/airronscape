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
uniform float cameraYaw;
uniform float toonTime;
uniform int comicHalftone;
uniform float halftoneStrength;
uniform int cartoonClouds;
uniform int taperedOutlines;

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

float hash21(vec2 p) {
  p = fract(p * vec2(127.1, 311.7));
  p += dot(p, p + 34.23);
  return fract(p.x * p.y);
}

float cloudNoise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * (3.0 - 2.0 * f);
  float a = hash21(i);
  float b = hash21(i + vec2(1.0, 0.0));
  float c = hash21(i + vec2(0.0, 1.0));
  float d = hash21(i + vec2(1.0, 1.0));
  return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbmClouds(vec2 p) {
  float v = 0.0;
  v += 0.55 * cloudNoise(p);
  v += 0.30 * cloudNoise(p * 2.08 + vec2(17.3, 9.2));
  v += 0.15 * cloudNoise(p * 4.12 - vec2(4.7, 13.5));
  return v;
}

vec3 computeStylizedSky(vec3 baseSky, vec2 uv, int preset, float pitch, float yaw) {
  float skyBrightness = max(baseSky.r, max(baseSky.g, baseSky.b));
  // Keep underground caves / dark interiors dark
  if (skyBrightness < 0.035) {
    return baseSky;
  }

  float t = clamp(uv.y * 1.10 + (pitch - 0.35) * 0.30, 0.0, 1.0);
  // Crisp cel-banded sky gradient
  float steppedT = mix(t, floor(t * 5.0 + 0.5) / 5.0, (preset == 2) ? 0.18 : 0.34);

  vec3 horizon;
  vec3 mid;
  vec3 zenith;
  if (preset == 0) {
    // Comic / Borderlands: bold vivid graphic-novel sky
    horizon = vec3(0.56, 0.87, 0.99);
    mid     = vec3(0.18, 0.54, 0.94);
    zenith  = vec3(0.08, 0.25, 0.68);
  } else if (preset == 1) {
    // Wind Waker: bright cerulean-to-turquoise ocean sky
    horizon = vec3(0.62, 0.98, 0.96);
    mid     = vec3(0.14, 0.74, 0.96);
    zenith  = vec3(0.05, 0.44, 0.89);
  } else {
    // Cozy Storybook: warm golden-hour sunset sky
    horizon = vec3(1.00, 0.81, 0.58);
    mid     = vec3(0.84, 0.78, 0.92);
    zenith  = vec3(0.38, 0.48, 0.78);
  }

  vec3 skyCol = (steppedT < 0.48)
    ? mix(horizon, mid, steppedT / 0.48)
    : mix(mid, zenith, (steppedT - 0.48) / 0.52);

  if (cartoonClouds == 1) {
    // Camera-anchored horizontal azimuth so clouds and sun move naturally as you rotate
    float az = (uv.x - 0.5) * 1.35 + yaw * 0.45;
    float elev = uv.y + (pitch - 0.32) * 0.35;

    // Stylized cartoon sun disc + stepped halo
    float sunAz = 0.78;
    float sunElev = (preset == 2) ? 0.56 : 0.78;
    float dAz = mod(az - sunAz + 3.14159, 6.28318) - 3.14159;
    float sunDist = length(vec2(dAz * 0.85, (elev - sunElev) * 1.35));
    float sunCore = 1.0 - smoothstep(0.058, 0.068, sunDist);
    float sunHalo = (1.0 - smoothstep(0.09, 0.20, sunDist)) * 0.38;
    vec3 sunCol = (preset == 2) ? vec3(1.00, 0.92, 0.70) : vec3(1.00, 0.99, 0.86);
    skyCol = mix(skyCol, sunCol, clamp(sunCore + sunHalo, 0.0, 1.0));

    // Flat-shaded 2-tone cartoon clouds drifting across upper sky
    float cloudBand = smoothstep(0.28, 0.52, uv.y) * (1.0 - smoothstep(0.88, 1.02, uv.y));
    vec2 cloudUv = vec2(az * 2.1 + toonTime * 0.018, elev * 3.4);
    float n = fbmClouds(cloudUv);
    float nShadow = fbmClouds(cloudUv + vec2(0.0, 0.14));
    float cloudMask = smoothstep(0.55, 0.59, n) * cloudBand;
    float cloudLit = smoothstep(0.53, 0.58, nShadow);

    vec3 cloudTop;
    vec3 cloudUnder;
    if (preset == 0) {
      cloudTop   = vec3(0.99, 0.99, 1.00);
      cloudUnder = vec3(0.72, 0.84, 0.98);
    } else if (preset == 1) {
      cloudTop   = vec3(1.00, 1.00, 0.98);
      cloudUnder = vec3(0.74, 0.92, 0.98);
    } else {
      cloudTop   = vec3(1.00, 0.95, 0.86);
      cloudUnder = vec3(0.86, 0.74, 0.82);
    }
    vec3 cloudCol = mix(cloudUnder, cloudTop, cloudLit);
    skyCol = mix(skyCol, cloudCol, cloudMask * 0.92);
  }

  float blend = smoothstep(0.035, 0.15, skyBrightness) * 0.88;
  return mix(baseSky, skyCol, blend);
}

vec3 applyPresetColorGrade(vec3 col, int preset, float userSat, float userContrast) {
  vec3 c = col;

  if (preset == 0) {
    // Comic / Borderlands: bold graphic-novel contrast + vibrant comic primaries
    c = (c - 0.5) * 1.18 + 0.5;
    float l = luma(c);
    c = mix(vec3(l), c, 1.24);
  } else if (preset == 1) {
    // Wind Waker: bright sunlit Nintendo cel-shaded vibrancy
    c = pow(max(c, 0.0), vec3(0.94, 0.93, 0.92));
    float greenBoost = clamp((c.g - max(c.r, c.b)) * 1.6, 0.0, 1.0);
    float blueBoost = clamp((c.b - c.r) * 1.4, 0.0, 1.0);
    c += vec3(-0.02, 0.06, 0.01) * greenBoost;
    c += vec3(-0.02, 0.06, 0.07) * blueBoost;
    float l = luma(c);
    c = mix(vec3(l), c, 1.22);
  } else {
    // Cozy Storybook: golden-hour sunlit warmth + soft pastel glow
    c = c * vec3(1.08, 1.01, 0.90) + vec3(0.028, 0.016, 0.006);
    c = mix(c, smoothstep(0.0, 1.0, c), 0.16);
    float l = luma(c);
    c = mix(vec3(l), c, 1.04);
  }

  float lum = luma(c);
  c = mix(vec3(lum), c, userSat);
  c = (c - 0.5) * userContrast + 0.5;

  return clamp(c, 0.0, 1.0);
}

float comicShadowMask(vec3 c) {
  float l = luma(c);
  return 1.0 - smoothstep(0.14, 0.38, l);
}

float hatchLine(float v, float width) {
  float d = abs(fract(v) - 0.5);
  float aa = fwidth(v) * 0.75 + 0.001;
  return 1.0 - smoothstep(width - aa, width + aa, d);
}

vec3 applyComicHalftone(vec3 col, float strength, float distFade) {
  float shadow = comicShadowMask(col);
  if (shadow <= 0.001 || strength <= 0.001) {
    return col;
  }
  vec2 px = gl_FragCoord.xy;
  float spacing = 5.5;
  float h1 = hatchLine((px.x + px.y) / spacing, 0.15);
  float h2 = hatchLine((px.x - px.y) / spacing, 0.15);
  float deep = 1.0 - smoothstep(0.08, 0.24, luma(col));
  float hatch = max(h1, h2 * deep);

  float cs = 0.7071;
  vec2 r = vec2(px.x * cs - px.y * cs, px.x * cs + px.y * cs) / 6.5;
  vec2 cell = fract(r) - 0.5;
  float radius = mix(0.14, 0.32, shadow);
  float dotAa = fwidth(r.x) * 0.9 + 0.01;
  float dots = 1.0 - smoothstep(radius - dotAa, radius + dotAa, length(cell));

  float pattern = clamp(max(hatch, dots * 0.80), 0.0, 1.0);
  float ink = pattern * shadow * strength * mix(0.35, 1.0, distFade);
  return mix(col, col * 0.14 + vec3(0.01, 0.01, 0.02), ink);
}

void main() {
  vec3 baseColor = texture(sceneColor, TexCoord).rgb;
  float rawDepth = texture(sceneDepth, TexCoord).r;
  bool isSky = rawDepth <= 0.00001;

  float centerZ = isSky ? 10000.0 : min(100.0 / rawDepth, 10000.0);
  float distFade = isSky ? 1.0 : (1.0 - smoothstep(3200.0, 7600.0, centerZ));

  vec3 col = baseColor;
  if (isSky && stylizedSky == 1) {
    col = computeStylizedSky(baseColor, TexCoord, toonPreset, cameraPitch, cameraYaw);
  }

  col = applyPresetColorGrade(col, toonPreset, saturation, contrast);

  if (comicHalftone == 1 && toonPreset == 0 && !isSky) {
    col = applyComicHalftone(col, halftoneStrength, distFade);
  }

  if (outlineStrength > 0.001) {
    // Distance-aware ink tapering keeps close silhouettes bold and far horizons clean
    float taper = (taperedOutlines == 1 && !isSky)
      ? mix(1.0, 0.38, smoothstep(900.0, 4400.0, centerZ))
      : 1.0;
    float effThickness = max(0.85, outlineThickness * taper);
    vec2 off = texelSize * effThickness;

    // 3x3 Scale-Invariant Log-Depth Sobel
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

    // 3x3 Interior Color/Crease Sobel (skipped on pure sky, tapered smoothly with distance)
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

    float depthEdge;
    float colorEdge;
    vec3 inkColor;

    if (toonPreset == 0) {
      // Comic / Borderlands: bold, ultra-clean black ink silhouettes + crisp interior creases
      depthEdge = smoothstep(0.18, 0.56, depthGrad);
      colorEdge = smoothstep(0.42, 1.10, colorGrad) * 0.85 * distFade;

      // Clean near-side silhouette dilation for thick hand-inked outer contours
      float dCenter = linearLogDepth(rawDepth);
      float dilate = 0.0;
      for (int k = 0; k < 8; ++k) {
        float ang = float(k) * 0.785398;
        vec2 d = vec2(cos(ang), sin(ang)) * off;
        float nd = linearLogDepth(texture(sceneDepth, TexCoord + d).r);
        dilate = max(dilate, smoothstep(0.24, 0.62, dCenter - nd));
      }
      if (effThickness > 1.5) {
        for (int k = 0; k < 8; ++k) {
          float ang = float(k) * 0.785398 + 0.3927;
          vec2 d = vec2(cos(ang), sin(ang)) * off * 0.5;
          float nd = linearLogDepth(texture(sceneDepth, TexCoord + d).r);
          dilate = max(dilate, smoothstep(0.24, 0.62, dCenter - nd));
        }
      }
      depthEdge = max(depthEdge, dilate);
      inkColor = vec3(0.015, 0.012, 0.02);
    } else if (toonPreset == 1) {
      // Wind Waker: crisp clean deep-navy silhouettes, subtle interior lines
      depthEdge = smoothstep(0.28, 0.82, depthGrad) * 0.92;
      colorEdge = smoothstep(0.68, 1.55, colorGrad) * 0.40 * distFade;
      inkColor = vec3(0.06, 0.11, 0.19);
    } else {
      // Cozy Storybook: warm sepia hand-inked outlines
      depthEdge = smoothstep(0.32, 0.92, depthGrad) * 0.82;
      colorEdge = smoothstep(0.62, 1.48, colorGrad) * 0.44 * distFade;
      inkColor = vec3(0.22, 0.14, 0.10);
    }

    // Gently fade extreme-distance outlines into stylized fog so horizon stays clean
    float horizonFade = isSky ? 1.0 : mix(0.28, 1.0, distFade);
    float edge = clamp(max(depthEdge, colorEdge), 0.0, 1.0) * outlineStrength * horizonFade;
    col = mix(col, inkColor, edge);
  }

  FragColor = vec4(col, 1.0);
}
