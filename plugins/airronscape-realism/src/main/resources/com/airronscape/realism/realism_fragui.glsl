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

#include sampling_mode
#include colorblind_mode

#define SAMPLING_NEAREST 0
#define SAMPLING_LINEAR 1
#define SAMPLING_MITCHELL 2
#define SAMPLING_CATROM 3
#define SAMPLING_XBR 4
#define SAMPLING_HYBRID 5

uniform sampler2D tex;

uniform ivec2 sourceDimensions;
uniform ivec2 targetDimensions;
uniform vec4 alphaOverlay;
uniform int keepUiCrisp;
uniform int realismPreset;
uniform int uiTheme;
uniform ivec4 uiMenuRect;

#if COLORBLIND_MODE > 0
#include "colorblind.glsl"
#endif

in vec2 TexCoord;
#if SAMPLING_MODE == SAMPLING_MITCHELL || SAMPLING_MODE == SAMPLING_CATROM
#include "scale/bicubic.glsl"
#elif SAMPLING_MODE == SAMPLING_XBR
#include "scale/xbr_lv2_frag.glsl"

in XBRTable xbrTable;
#elif SAMPLING_MODE == SAMPLING_HYBRID
#include "scale/hybrid.glsl"
#endif

out vec4 FragColor;

vec4 alphaBlend(vec4 src, vec4 dst) {
  return vec4(src.rgb + dst.rgb * (1.0f - src.a), src.a + dst.a * (1.0f - src.a));
}

void main() {
  vec4 c;

#if SAMPLING_MODE == SAMPLING_MITCHELL || SAMPLING_MODE == SAMPLING_CATROM
  c = textureCubic(tex, TexCoord);
#elif SAMPLING_MODE == SAMPLING_XBR
  c = textureXBR(tex, TexCoord, xbrTable, ceil(1.0 * targetDimensions.x / sourceDimensions.x));
#elif SAMPLING_MODE == SAMPLING_HYBRID
  c = textureHybrid(tex, TexCoord);
#else
  c = texture(tex, TexCoord);
#endif

  c = alphaBlend(c, alphaOverlay);

  // Surgical right-click context menu restyling (only inside open menu bounds, preserving 100% of menu text)
  if (uiTheme > 0 && uiMenuRect.z > 0 && uiMenuRect.w > 0 && c.a > 0.05) {
    vec2 srcPx = TexCoord * vec2(sourceDimensions);
    float rx = srcPx.x - float(uiMenuRect.x);
    float ry = srcPx.y - float(uiMenuRect.y);
    float mw = float(uiMenuRect.z);
    float mh = float(uiMenuRect.w);

    if (rx >= 0.0 && rx < mw && ry >= 0.0 && ry < mh) {
      vec3 unpremul = c.rgb / c.a;
      bool onOuterBorder = (rx < 1.5 || rx >= mw - 1.5 || ry < 1.5 || ry >= mh - 1.5);
      bool onHeaderDivider = (ry >= 17.5 && ry <= 19.5 && rx >= 2.0 && rx < mw - 2.0);
      // Classic OSRS menu background is #5D5447 (0.365, 0.329, 0.278) and header fill is near-black
      float dBrown = length(unpremul - vec3(0.365, 0.329, 0.278));
      float dDarkHeader = length(unpremul);

      if (onOuterBorder || onHeaderDivider) {
        vec3 trim = (uiTheme == 1) ? vec3(0.79, 0.64, 0.36) : vec3(0.29, 0.56, 0.72);
        c.rgb = trim * c.a;
      } else if (dBrown < 0.075) {
        float grad = clamp(ry / max(mh, 1.0), 0.0, 1.0);
        vec3 bgTop = (uiTheme == 1) ? vec3(0.065, 0.082, 0.145) : vec3(0.075, 0.110, 0.165);
        vec3 bgBot = (uiTheme == 1) ? vec3(0.105, 0.130, 0.215) : vec3(0.115, 0.165, 0.240);
        c.rgb = mix(bgTop, bgBot, grad) * c.a;
      } else if (ry < 18.0 && dDarkHeader < 0.06) {
        vec3 hdr = (uiTheme == 1) ? vec3(0.045, 0.055, 0.100) : vec3(0.055, 0.085, 0.130);
        c.rgb = hdr * c.a;
      }
    }
  }

  if (keepUiCrisp == 0 && c.a > 0.01) {
    vec3 unpremul = c.rgb / c.a;
    if (realismPreset == 1) {
      unpremul = clamp(unpremul * vec3(1.04, 1.00, 0.94), 0.0, 1.0);
    } else if (realismPreset == 2) {
      unpremul = clamp(unpremul * vec3(0.96, 1.00, 1.04), 0.0, 1.0);
    } else if (realismPreset == 3) {
      unpremul = clamp(unpremul * vec3(0.90, 0.95, 1.05), 0.0, 1.0);
    }
    c.rgb = unpremul * c.a;
  }

#if COLORBLIND_MODE > 0
  c.rgb = colorblind(c.rgb);
#endif

  FragColor = c;
}
