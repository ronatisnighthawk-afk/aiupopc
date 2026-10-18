<template>
  <!-- 科技园区天际线：研发楼宇、数据中心、通信塔、风机与绿植，单色绘制，颜色取 currentColor -->
  <svg class="xa-skyline" viewBox="0 0 1440 240" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
    <defs>
      <linearGradient id="xa-sun-fill" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#1b4fd0" />
        <stop offset="100%" stop-color="#12c2a0" />
      </linearGradient>
    </defs>

    <path
      v-if="hills"
      class="xa-hills"
      d="M0 200 C120 170 230 184 350 162 C470 140 560 170 690 150 C820 130 910 166 1040 146 C1170 126 1260 160 1370 142 C1405 136 1425 136 1440 136 L1440 240 L0 240 Z"
    />

    <circle v-if="sun" class="xa-sun" cx="880" cy="88" r="38" />

    <!-- 天空中的数据连线 -->
    <g v-if="birds" fill="none" stroke="currentColor" stroke-width="1.6" opacity="0.55">
      <path d="M520 58 L600 34 L690 62 L770 30" />
      <path d="M980 50 L1060 76 L1150 42" />
      <g fill="currentColor" stroke="none">
        <circle cx="520" cy="58" r="4" />
        <circle cx="600" cy="34" r="4" />
        <circle cx="690" cy="62" r="4" />
        <circle cx="770" cy="30" r="4" />
        <circle cx="980" cy="50" r="4" />
        <circle cx="1060" cy="76" r="4" />
        <circle cx="1150" cy="42" r="4" />
      </g>
    </g>

    <g fill="currentColor">
      <!-- 风机 -->
      <rect x="86" y="120" width="4" height="116" />
      <polygon points="88,118 84,70 92,70" />
      <polygon points="88,118 128,140 124,146" />
      <polygon points="88,118 50,142 46,136" />
      <circle cx="88" cy="118" r="5" />

      <!-- 研发楼群 -->
      <rect x="140" y="150" width="44" height="86" fill-opacity="0.75" />
      <rect x="190" y="110" width="52" height="126" />
      <rect x="248" y="166" width="36" height="70" fill-opacity="0.7" />
      <path d="M292 236 V128 L330 112 L368 128 V236 Z" fill-opacity="0.9" />

      <!-- 数据中心 -->
      <rect x="390" y="186" width="120" height="50" fill-opacity="0.85" />
      <rect x="402" y="174" width="18" height="12" />
      <rect x="430" y="174" width="18" height="12" />
      <rect x="458" y="174" width="18" height="12" />

      <!-- 双子塔 -->
      <rect x="532" y="92" width="40" height="144" />
      <rect x="580" y="74" width="40" height="162" fill-opacity="0.9" />
      <rect x="566" y="128" width="20" height="8" />
      <rect x="598" y="52" width="4" height="22" />

      <rect x="632" y="150" width="34" height="86" fill-opacity="0.7" />

      <!-- 地标楼：斜切顶 -->
      <path d="M690 236 V96 L740 60 V236 Z" />
      <rect x="744" y="132" width="40" height="104" fill-opacity="0.8" />

      <!-- 通信塔 -->
      <polygon points="822,236 830,92 838,92 846,236" />
      <rect x="818" y="128" width="32" height="6" />
      <rect x="822" y="162" width="24" height="5" />
      <rect x="833" y="52" width="2" height="40" />
      <circle cx="834" cy="50" r="4" />

      <!-- 展览中心：弧形屋面 -->
      <path d="M880 236 V196 Q960 140 1040 196 V236 Z" fill-opacity="0.85" />

      <rect x="1060" y="122" width="44" height="114" />
      <rect x="1110" y="160" width="32" height="76" fill-opacity="0.7" />
      <rect x="1148" y="98" width="46" height="138" fill-opacity="0.9" />
      <rect x="1168" y="76" width="6" height="22" />
      <rect x="1200" y="170" width="40" height="66" fill-opacity="0.75" />

      <!-- 孵化器：阶梯楼 -->
      <path d="M1258 236 V200 H1290 V172 H1322 V144 H1354 V236 Z" fill-opacity="0.85" />

      <!-- 绿植 -->
      <circle cx="30" cy="224" r="14" />
      <circle cx="122" cy="226" r="10" />
      <circle cx="378" cy="224" r="12" />
      <circle cx="522" cy="226" r="9" />
      <circle cx="676" cy="224" r="11" />
      <circle cx="804" cy="226" r="9" />
      <circle cx="862" cy="222" r="13" />
      <circle cx="1050" cy="226" r="10" />
      <circle cx="1250" cy="224" r="12" />
      <circle cx="1376" cy="222" r="15" />
      <circle cx="1410" cy="226" r="11" />

      <rect x="0" y="234" width="1440" height="6" />
    </g>
  </svg>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ sun?: boolean; birds?: boolean; hills?: boolean }>(), {
  sun: true,
  birds: true,
  hills: true
});
</script>

<style scoped>
.xa-skyline {
  display: block;
  width: 100%;
}

.xa-hills {
  fill: currentColor;
  opacity: 0.12;
}

.xa-sun {
  fill: url(#xa-sun-fill);
  opacity: 0.85;
}
</style>
