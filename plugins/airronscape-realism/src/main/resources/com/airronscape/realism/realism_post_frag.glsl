#version 330

uniform sampler2D sceneColor;
uniform sampler2D sceneDepth;

uniform vec2 texelSize;
uniform int realismPreset;
uniform int enableSsao;
uniform float ssaoStrength;
uniform int enableBloom;
uniform float bloomStrength;
uniform int atmosphericSky;
uniform float atmosphericHaze;
uniform float cameraPitch;
uniform float cameraYaw;
uniform float realismTime;

in vec2 TexCoord;

out vec4 FragColor;

// RuneLite uses Reverse-Z: depth = 100 / z, cleared to 0.0 for sky
float linearZ(float rawDepth) {
  return (rawDepth <= 0.00001) ? 16000.0 : min(100.0 / rawDepth, 16000.0);
}

float luma(vec3 c) {
  return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

float hash21(vec2 p) {
  p = fract(p * vec2(127.1, 311.7));
  p += dot(p, p + 34.23);
  return fract(p.x * p.y);
}

float hash31(vec3 p) {
  p = fract(p * vec3(127.1, 311.7, 74.7));
  p += dot(p, p.yzx + 19.19);
  return fract((p.x + p.y) * p.z);
}

float interleavedGradientNoise(vec2 pos) {
  vec3 magic = vec3(0.06711056, 0.00583715, 52.9829189);
  return fract(magic.z * fract(dot(pos, magic.xy)));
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
  float amp = 0.50;
  mat2 rot = mat2(0.80, 0.60, -0.60, 0.80);
  for (int i = 0; i < 4; ++i) {
    v += amp * valueNoise(p);
    p = rot * p * 2.04 + vec2(11.3, 5.7);
    amp *= 0.50;
  }
  return v;
}

// Narkowicz ACES filmic tone mapping curve
vec3 acesFilm(vec3 x) {
  const float a = 2.51;
  const float b = 0.03;
  const float c = 2.43;
  const float d = 0.59;
  const float e = 0.14;
  return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void getSkyPalette(
    int preset,
    out vec3 horizon,
    out vec3 mid,
    out vec3 zenith,
    out vec3 sunCol,
    out vec3 sunDir3D,
    out vec3 nebulaA,
    out vec3 nebulaB) {
  if (preset == 0) {
    // Realistic Day: sunlit horizon transitioning smoothly into vivid daytime cosmos overhead
    horizon = vec3(0.58, 0.76, 0.94);
    mid     = vec3(0.14, 0.28, 0.58);
    zenith  = vec3(0.03, 0.06, 0.18);
    sunCol  = vec3(1.00, 0.96, 0.86);
    sunDir3D = normalize(vec3(0.55, 0.52, 0.65));
    nebulaA = vec3(0.24, 0.18, 0.62);
    nebulaB = vec3(0.12, 0.48, 0.66);
  } else if (preset == 1) {
    // Golden Hour: amber sunset horizon sweeping up into twilight magenta/indigo cosmos
    horizon = vec3(0.98, 0.58, 0.30);
    mid     = vec3(0.36, 0.22, 0.44);
    zenith  = vec3(0.05, 0.05, 0.16);
    sunCol  = vec3(1.00, 0.80, 0.46);
    sunDir3D = normalize(vec3(0.76, 0.26, 0.59));
    nebulaA = vec3(0.56, 0.22, 0.48);
    nebulaB = vec3(0.20, 0.32, 0.64);
  } else if (preset == 2) {
    // Moody Skyrim: misty Nordic horizon rising into aurora-teal & deep indigo cosmos
    horizon = vec3(0.46, 0.54, 0.62);
    mid     = vec3(0.14, 0.22, 0.34);
    zenith  = vec3(0.03, 0.06, 0.13);
    sunCol  = vec3(0.86, 0.92, 0.98);
    sunDir3D = normalize(vec3(0.45, 0.58, 0.68));
    nebulaA = vec3(0.14, 0.48, 0.52);
    nebulaB = vec3(0.24, 0.22, 0.56);
  } else {
    // Moonlit Night: crystal-clear deep space zenith & glowing sapphire horizon
    horizon = vec3(0.07, 0.13, 0.28);
    mid     = vec3(0.025, 0.045, 0.13);
    zenith  = vec3(0.008, 0.014, 0.045);
    sunCol  = vec3(0.78, 0.88, 1.00);
    sunDir3D = normalize(vec3(-0.48, 0.54, 0.69));
    nebulaA = vec3(0.32, 0.18, 0.68);
    nebulaB = vec3(0.12, 0.46, 0.72);
  }
}

// Construct true 3D camera-anchored sky ray from screen UV + cameraYaw + cameraPitch (Y-up sky dome)
vec3 computeSkyRay(vec2 uv, float pitch, float yaw) {
  // Clamp pitch into comfortable horizon-to-sky dome range
  float p = clamp((pitch - 0.18) * 0.72, -0.15, 0.85);
  vec3 camFwd = normalize(vec3(sin(yaw) * cos(p), sin(p), cos(yaw) * cos(p)));
  vec3 camRight = normalize(vec3(cos(yaw), 0.0, -sin(yaw)));
  vec3 camUp = normalize(cross(camRight, camFwd));
  vec2 ndc = uv * 2.0 - 1.0;
  return normalize(camFwd + camRight * (ndc.x * 0.88) + camUp * (ndc.y * 0.58));
}

// Render a 3D-shaded planet sphere (and optional tilted multi-band planetary rings) along rayDir
vec4 renderPlanetWithRings(
    vec3 rayDir,
    vec3 planetDir,
    float radius,
    vec3 sunDir,
    vec3 sunCol,
    int style,
    bool hasRings,
    vec3 ringAxis) {
  // Place sphere center at unit distance along planetDir
  float b = dot(rayDir, planetDir);
  float c = 1.0 - radius * radius;
  float disc = b * b - c;
  bool hitSphere = (b > 0.0 && disc > 0.0);
  float tSphere = hitSphere ? (b - sqrt(max(disc, 0.0))) : 100.0;

  vec3 sphereCol = vec3(0.0);
  float sphereAlpha = 0.0;

  if (hitSphere) {
    vec3 hitPos = rayDir * tSphere;
    vec3 N = normalize(hitPos - planetDir);

    // Local planet coordinates for banded clouds / continents / craters
    vec3 upAxis = normalize(ringAxis);
    vec3 refX = normalize(cross(upAxis, vec3(0.0, 0.0, 1.0) + vec3(0.17, 0.0, 0.0)));
    vec3 refZ = cross(upAxis, refX);
    float lat = asin(clamp(dot(N, upAxis), -1.0, 1.0));
    float lon = atan(dot(N, refZ), dot(N, refX));

    vec3 surfCol;
    vec3 atmoCol;
    if (style == 0) {
      // Saturn-style Ringed Gas Giant: rich swirled cream, ochre, caramel & slate bands
      float swirl = fbm2(vec2(lon * 2.2 + lat * 1.4, lat * 4.5));
      float band = sin(lat * 14.0 + swirl * 3.8) * 0.5 + 0.5;
      float band2 = sin(lat * 26.0 - swirl * 2.2) * 0.5 + 0.5;
      vec3 c1 = vec3(0.88, 0.78, 0.62);
      vec3 c2 = vec3(0.66, 0.48, 0.34);
      vec3 c3 = vec3(0.42, 0.38, 0.48);
      surfCol = mix(mix(c2, c1, band), c3, band2 * 0.28);
      atmoCol = vec3(0.76, 0.68, 0.94);
    } else if (style == 1) {
      // Vivid Ocean / Nebula World: deep cerulean oceans, emerald basins, swirling white clouds
      float cont = fbm2(vec2(lon * 2.0 + 1.4, lat * 2.6 + 0.5));
      float clouds = fbm2(vec2(lon * 3.4 - 0.8, lat * 4.2 + cont * 1.3));
      vec3 ocean = mix(vec3(0.05, 0.24, 0.58), vec3(0.08, 0.46, 0.56), smoothstep(0.30, 0.62, cont));
      vec3 land = vec3(0.16, 0.48, 0.38);
      surfCol = mix(ocean, land, smoothstep(0.56, 0.68, cont) * 0.55);
      surfCol = mix(surfCol, vec3(0.92, 0.96, 1.00), smoothstep(0.54, 0.74, clouds) * 0.72);
      atmoCol = vec3(0.32, 0.74, 1.00);
    } else {
      // Warm Mars / Crescent Moon World: terracotta, dusty ochre & subtle cratered highlands
      float terrain = fbm2(vec2(lon * 2.8 + 4.1, lat * 3.0 - 1.2));
      float craters = valueNoise(vec2(lon * 9.0, lat * 9.0));
      surfCol = mix(vec3(0.54, 0.25, 0.16), vec3(0.86, 0.56, 0.34), terrain);
      surfCol *= mix(0.82, 1.12, craters);
      atmoCol = vec3(0.96, 0.60, 0.38);
    }

    float NdotL = dot(N, sunDir);
    float diff = smoothstep(-0.18, 0.75, NdotL);
    float rim = pow(clamp(1.0 - max(dot(N, -rayDir), 0.0), 0.0, 1.0), 3.0);
    float litRim = rim * smoothstep(-0.25, 0.45, NdotL);

    // Dark side blends smoothly into cosmic sky so crescent planets look photorealistic (like the real Moon!)
    sphereCol = surfCol * sunCol * (diff * 1.18 + 0.05) + atmoCol * litRim * 0.85;
    // Soft anti-aliased limb edge
    float edgeMask = smoothstep(0.0, 0.018, sqrt(max(disc, 0.0)) / radius);
    sphereAlpha = clamp(mix(0.35, 1.0, diff) + rim * 0.35, 0.0, 1.0) * edgeMask;
  }

  // Optional 3D tilted translucent planetary rings with planet-shadow & proper front/back depth sorting
  vec3 ringCol = vec3(0.0);
  float ringAlpha = 0.0;
  float tRing = 100.0;

  if (hasRings) {
    vec3 rN = normalize(ringAxis);
    float denom = dot(rayDir, rN);
    if (abs(denom) > 0.001) {
      tRing = dot(planetDir, rN) / denom;
      if (tRing > 0.0) {
        vec3 rHit = rayDir * tRing;
        vec3 rel = rHit - planetDir;
        float dist = length(rel);
        float rInner = radius * 1.36;
        float rOuter = radius * 2.38;
        if (dist > rInner && dist < rOuter) {
          float u = (dist - rInner) / (rOuter - rInner);
          // Multi-band ring structure + Cassini division gap
          float bands = 0.55 + 0.45 * sin(u * 42.0) * cos(u * 17.0 + 0.6);
          float cassiniGap = 1.0 - smoothstep(0.02, 0.05, abs(u - 0.62)) * 0.0;
          float gapMask = smoothstep(0.57, 0.60, u) * (1.0 - smoothstep(0.64, 0.67, u));
          float density = bands * (1.0 - gapMask * 0.85);
          density *= smoothstep(0.0, 0.08, u) * (1.0 - smoothstep(0.88, 1.0, u));

          // Cast shadow of the planet sphere onto the back portion of the rings
          float proj = dot(rel, sunDir);
          float perpDist = length(rel - sunDir * proj);
          float shadow = (proj < 0.0) ? smoothstep(radius * 0.96, radius * 1.08, perpDist) : 1.0;

          vec3 baseRing = mix(vec3(0.86, 0.78, 0.64), vec3(0.64, 0.68, 0.84), u);
          ringCol = baseRing * sunCol * (0.20 + 0.95 * shadow);
          ringAlpha = clamp(density * 0.78, 0.0, 0.85);
        }
      }
    }
  }

  // Composite ring + sphere in true 3D depth order
  if (ringAlpha > 0.001) {
    if (!hitSphere || tRing < tSphere) {
      // Ring is in front of planet (or outside silhouette)
      vec3 outCol = mix(sphereCol, ringCol, ringAlpha);
      float outA = clamp(sphereAlpha + ringAlpha * (1.0 - sphereAlpha), 0.0, 1.0);
      return vec4(outCol, outA);
    } else {
      // Ring is behind planet
      vec3 outCol = mix(ringCol, sphereCol, sphereAlpha);
      float outA = clamp(ringAlpha + sphereAlpha * (1.0 - ringAlpha), 0.0, 1.0);
      return vec4(outCol, outA);
    }
  }

  return vec4(sphereCol, sphereAlpha);
}

vec3 computeSpacePlanetsSky(vec3 baseSky, vec2 uv, int preset, float pitch, float yaw, float t) {
  float skyBrightness = max(baseSky.r, max(baseSky.g, baseSky.b));
  // Preserve dark underground caves and dungeons completely untouched
  if (skyBrightness < 0.035) {
    return baseSky;
  }

  vec3 horizon;
  vec3 mid;
  vec3 zenith;
  vec3 sunCol;
  vec3 sunDir3D;
  vec3 nebulaA;
  vec3 nebulaB;
  getSkyPalette(preset, horizon, mid, zenith, sunCol, sunDir3D, nebulaA, nebulaB);

  vec3 rayDir = computeSkyRay(uv, pitch, yaw);
  float elev = clamp(rayDir.y * 1.35 + 0.06, 0.0, 1.0);

  // Smooth horizon-to-deep-space gradient
  vec3 skyCol = (elev < 0.36)
    ? mix(horizon, mid, pow(elev / 0.36, 0.80))
    : mix(mid, zenith, pow((elev - 0.36) / 0.64, 0.78));

  // Visibility mask for space elements: subtle near horizon haze, vivid and crisp above
  float spaceVis = smoothstep(0.02, 0.28, elev);
  float presetCosmosGain = (preset == 3) ? 1.18 : ((preset == 1) ? 0.96 : ((preset == 2) ? 0.92 : 0.86));

  // 1. Sweeping Milky Way / Nebula Band across the 3D sky dome
  vec3 galNormal = normalize(vec3(0.32, 0.58, -0.75));
  float galLat = dot(rayDir, galNormal);
  float galBand = exp(-galLat * galLat * 10.5);
  vec2 nebUv = vec2(atan(rayDir.z, rayDir.x) * 1.8, rayDir.y * 3.4);
  float nebNoise1 = fbm2(nebUv + vec2(1.4, -0.8));
  float nebNoise2 = fbm2(nebUv * 2.3 + vec2(-3.1, 2.7));
  float dustLane = smoothstep(0.38, 0.66, nebNoise2);
  vec3 nebCol = mix(nebulaA, nebulaB, nebNoise1) * (0.45 + 0.75 * dustLane);
  skyCol += nebCol * galBand * spaceVis * presetCosmosGain * 0.78;

  // 2. Multi-Layer Crisp Twinkling 3D Starfield
  float starFade = smoothstep(0.04, 0.34, elev) * presetCosmosGain;
  if (starFade > 0.01) {
    // Layer A: Bright hero stars
    vec3 cellA = floor(rayDir * 130.0);
    float rA = hash31(cellA);
    if (rA > 0.985) {
      vec3 localA = fract(rayDir * 130.0) - 0.5;
      float dA = length(localA);
      float twinkle = 0.72 + 0.28 * sin(t * 2.2 + rA * 180.0);
      float starA = smoothstep(0.28, 0.03, dA) * twinkle;
      vec3 starTint = mix(vec3(0.76, 0.86, 1.00), vec3(1.00, 0.90, 0.76), fract(rA * 37.1));
      skyCol += starTint * starA * starFade * 1.35;
    }

    // Layer B: Fine dense background stars (denser along Milky Way band)
    vec3 cellB = floor(rayDir * 240.0);
    float rB = hash31(cellB);
    float thresholdB = mix(0.986, 0.968, galBand);
    if (rB > thresholdB) {
      vec3 localB = fract(rayDir * 240.0) - 0.5;
      float dB = length(localB);
      float starB = smoothstep(0.32, 0.05, dB) * (0.55 + 0.45 * fract(rB * 91.3));
      skyCol += vec3(0.84, 0.90, 1.00) * starB * starFade * 0.72;
    }
  }

  // 3. Sun / Moon Disc + Mie Atmospheric Halo
  float sunCos = max(dot(rayDir, sunDir3D), 0.0);
  float sunAngle = acos(clamp(sunCos, -1.0, 1.0));
  float mieGlow = exp(-sunAngle * 3.8) * ((preset == 1) ? 0.50 : ((preset == 3) ? 0.22 : 0.30));
  float discRadius = (preset == 3) ? 0.036 : 0.042;
  float disc = 1.0 - smoothstep(discRadius * 0.72, discRadius, sunAngle);
  float corona = exp(-sunAngle * 14.0) * 0.50;
  skyCol += sunCol * (mieGlow + corona) + sunCol * disc * ((preset == 3) ? 1.15 : 1.50);

  // 4. Three 3D-Shaded Realistic Planets in the Sky (locked to real 3D sky dome!)
  float planetVis = smoothstep(0.01, 0.16, elev);
  if (planetVis > 0.01) {
    // Planet 1: Huge Saturn-style Ringed Gas Giant
    vec4 p1 = renderPlanetWithRings(
        rayDir,
        normalize(vec3(0.42, 0.33, 0.84)),
        0.145,
        sunDir3D,
        sunCol,
        0,
        true,
        normalize(vec3(0.34, 0.88, -0.33)));
    skyCol = mix(skyCol, skyCol * 0.25 + p1.rgb, p1.a * planetVis * 0.94);

    // Planet 2: Vivid Ocean / Nebula World
    vec4 p2 = renderPlanetWithRings(
        rayDir,
        normalize(vec3(-0.74, 0.36, 0.56)),
        0.088,
        sunDir3D,
        sunCol,
        1,
        false,
        vec3(0.15, 0.96, 0.22));
    skyCol = mix(skyCol, skyCol * 0.25 + p2.rgb, p2.a * planetVis * 0.92);

    // Planet 3: Warm Mars / Crescent World
    vec4 p3 = renderPlanetWithRings(
        rayDir,
        normalize(vec3(-0.18, 0.40, -0.89)),
        0.072,
        sunDir3D,
        sunCol,
        2,
        false,
        vec3(-0.20, 0.95, 0.24));
    skyCol = mix(skyCol, skyCol * 0.25 + p3.rgb, p3.a * planetVis * 0.90);
  }

  // 5. Soft Wispy Lower-Horizon Clouds (subtle so they frame the planets without blocking them!)
  float cloudBand = smoothstep(0.02, 0.18, elev) * (1.0 - smoothstep(0.38, 0.62, elev));
  if (cloudBand > 0.005) {
    vec2 cloudUv = rayDir.xz / (max(rayDir.y, 0.08) + 0.22) * 0.65 + vec2(t * 0.010, t * 0.004);
    float cn = fbm2(cloudUv);
    float cMask = smoothstep(0.56, 0.82, cn) * cloudBand * ((preset == 2) ? 0.52 : 0.36);
    vec3 cloudCol = mix(horizon * 0.85, sunCol, 0.35);
    skyCol = mix(skyCol, cloudCol, cMask);
  }

  float blend = smoothstep(0.035, 0.14, skyBrightness) * 0.94;
  return mix(baseSky, skyCol, blend);
}

// Depth-based radial Screen-Space Ambient Occlusion (Reverse-Z aware)
float computeSsao(vec2 uv, float centerZ) {
  float rotAngle = interleavedGradientNoise(gl_FragCoord.xy) * 6.2831853;
  float ca = cos(rotAngle);
  float sa = sin(rotAngle);
  mat2 rot = mat2(ca, -sa, sa, ca);

  float radiusPx = clamp(260.0 / max(centerZ, 30.0), 2.5, 13.0);
  float maxRange = clamp(centerZ * 0.14, 18.0, 260.0);
  float bias = max(centerZ * 0.0045, 0.65);

  float occ = 0.0;
  float weightSum = 0.0;

  for (int i = 0; i < 8; ++i) {
    float ang = float(i) * 0.78539816;
    vec2 dir = rot * vec2(cos(ang), sin(ang));

    for (int r = 1; r <= 2; ++r) {
      float frac = (r == 1) ? 0.46 : 1.0;
      vec2 sampleUv = clamp(uv + dir * (radiusPx * frac) * texelSize, vec2(0.001), vec2(0.999));
      float sRaw = texture(sceneDepth, sampleUv).r;
      if (sRaw > 0.00001) {
        float sampleZ = linearZ(sRaw);
        float dz = centerZ - sampleZ;
        if (dz > bias) {
          float rangeCheck = smoothstep(maxRange, maxRange * 0.15, dz);
          float contrib = clamp((dz - bias) / (maxRange * 0.45), 0.0, 1.0) * rangeCheck;
          float ringWeight = (r == 1) ? 1.25 : 0.75;
          occ += contrib * ringWeight;
        }
      }
      weightSum += (r == 1) ? 1.25 : 0.75;
    }
  }

  float ao = 1.0 - clamp((occ / max(weightSum, 1.0)) * 2.15, 0.0, 0.85);
  float distFade = 1.0 - smoothstep(1800.0, 4600.0, centerZ);
  return mix(1.0, ao, distFade);
}

// Chroma-aware bright pass so magic spells, High Alch sparkles, runes, and fires glow dramatically
float bloomEnergy(vec3 c, float thresh) {
  float lum = luma(c);
  float maxC = max(c.r, max(c.g, c.b));
  float minC = min(c.r, min(c.g, c.b));
  float chroma = maxC - minC;
  float lumPart = max(lum - thresh, 0.0);
  float magicPart = max(maxC - (thresh - 0.10), 0.0) * smoothstep(0.32, 0.62, chroma) * 1.15;
  return max(lumPart, magicPart);
}

// Soft 3-ring filmic bloom for magic spells, High Alch, torches, water glitter, and sun glare
vec3 computeBloom(vec2 uv, int preset) {
  float thresh = (preset == 3) ? 0.50 : ((preset == 1) ? 0.62 : 0.70);
  vec3 acc = vec3(0.0);
  float totalW = 0.0;

  vec3 c0 = texture(sceneColor, uv).rgb;
  acc += c0 * bloomEnergy(c0, thresh) * 0.24;
  totalW += 0.24;

  for (int i = 0; i < 8; ++i) {
    float ang = float(i) * 0.78539816;
    vec2 dir = vec2(cos(ang), sin(ang));

    vec2 uv1 = clamp(uv + dir * texelSize * 3.0, vec2(0.001), vec2(0.999));
    vec3 s1 = texture(sceneColor, uv1).rgb;
    acc += s1 * bloomEnergy(s1, thresh) * 0.13;
    totalW += 0.13;

    vec2 uv2 = clamp(uv + dir * texelSize * 7.5, vec2(0.001), vec2(0.999));
    vec3 s2 = texture(sceneColor, uv2).rgb;
    acc += s2 * bloomEnergy(s2, thresh) * 0.08;
    totalW += 0.08;

    vec2 uv3 = clamp(uv + dir * texelSize * 14.0, vec2(0.001), vec2(0.999));
    vec3 s3 = texture(sceneColor, uv3).rgb;
    acc += s3 * bloomEnergy(s3, thresh) * 0.04;
    totalW += 0.04;
  }

  return acc / max(totalW, 0.001);
}

void main() {
  vec3 baseCol = texture(sceneColor, TexCoord).rgb;
  float rawDepth = texture(sceneDepth, TexCoord).r;
  bool isSky = (rawDepth <= 0.00001);
  float z = linearZ(rawDepth);

  vec3 col = baseCol;

  // 1. Always-Visible 3D Space & Planets Sky on overworld sky pixels
  if (isSky && atmosphericSky == 1) {
    col = computeSpacePlanetsSky(col, TexCoord, realismPreset, cameraPitch, cameraYaw, realismTime);
  }

  // 2. Screen-Space Ambient Occlusion (SSAO) contact shadows on 3D geometry
  if (!isSky && enableSsao == 1 && ssaoStrength > 0.001) {
    float ao = computeSsao(TexCoord, z);
    float effAo = mix(1.0, ao, clamp(ssaoStrength, 0.0, 1.0));
    vec3 aoTint = mix(vec3(0.76, 0.81, 0.90), vec3(1.0), effAo);
    col *= effAo * aoTint;
  }

  // 3. Atmospheric Aerial Perspective / Rayleigh-Mie Distance Haze
  if (!isSky && atmosphericHaze > 0.001) {
    float sceneLuma = luma(col);
    float outdoorGate = smoothstep(0.015, 0.07, sceneLuma);
    float distFactor = max(0.0, z - 650.0);
    float density = (realismPreset == 2) ? 0.00024 : ((realismPreset == 1) ? 0.00019 : 0.00014);
    float haze = (1.0 - exp(-distFactor * density)) * clamp(atmosphericHaze, 0.0, 1.0) * outdoorGate * 0.62;

    vec3 horizon;
    vec3 mid;
    vec3 zenith;
    vec3 sunCol;
    vec3 sunDir3D;
    vec3 nebulaA;
    vec3 nebulaB;
    getSkyPalette(realismPreset, horizon, mid, zenith, sunCol, sunDir3D, nebulaA, nebulaB);

    vec3 rayDir = computeSkyRay(TexCoord, cameraPitch, cameraYaw);
    float mieInScatter = pow(max(dot(rayDir, sunDir3D), 0.0), 4.0) * ((realismPreset == 1) ? 0.36 : 0.18);
    vec3 hazeCol = mix(horizon, sunCol, mieInScatter);
    col = mix(col, hazeCol, haze);
  }

  // 4. Soft Wide Filmic Bloom (Magic Spells, High Alch, Torches, Water Glitter & Sun Glare)
  if (enableBloom == 1 && bloomStrength > 0.001) {
    vec3 bloom = computeBloom(TexCoord, realismPreset);
    float boost = (realismPreset == 3) ? 1.70 : ((realismPreset == 1) ? 1.25 : 1.05);
    col += bloom * clamp(bloomStrength, 0.0, 1.0) * boost;
  }

  // 5. Filmic ACES Tone Mapping & Preset Color Grading
  vec3 lin = pow(max(col, 0.0), vec3(2.2));

  if (realismPreset == 0) {
    lin *= 1.16;
  } else if (realismPreset == 1) {
    lin *= vec3(1.24, 1.09, 0.94);
  } else if (realismPreset == 2) {
    lin *= vec3(0.98, 1.04, 1.10);
  } else {
    lin *= vec3(0.88, 0.96, 1.14);
  }

  vec3 mapped = acesFilm(lin);
  vec3 graded = pow(clamp(mapped, 0.0, 1.0), vec3(1.0 / 2.2));

  graded = mix(graded, smoothstep(0.0, 1.0, graded), 0.14);
  float gLuma = luma(graded);
  float satMult = (realismPreset == 2) ? 0.92 : ((realismPreset == 3) ? 0.96 : 1.04);
  graded = clamp(mix(vec3(gLuma), graded, satMult), 0.0, 1.0);

  vec2 centered = TexCoord * 2.0 - 1.0;
  float vig = 1.0 - dot(centered, centered) * 0.065;
  graded *= clamp(vig, 0.88, 1.0);

  FragColor = vec4(graded, 1.0);
}
