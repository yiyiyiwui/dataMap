<template>
  <div class="front-shell" :class="{ 'route-home': isHome }">
    <header class="top-bar">
      <div class="left">
        <span class="logo">🇨🇳</span>
        <span class="brand">全国信息查看平台</span>
      </div>
      <nav class="tabs">
        <router-link
          v-for="t in tabs"
          :key="t.path"
          :to="t.path"
          class="tab"
          :class="{ active: route.meta.tab === t.tab }"
        >
          <span class="ico">{{ t.icon }}</span>{{ t.label }}
        </router-link>
      </nav>
      <div class="right">
        <span class="clock">
          <b>{{ time }}</b>
          <em>{{ date }}</em>
        </span>
      </div>
    </header>

    <main class="content">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue';
import { useRoute } from 'vue-router';

const route = useRoute();
const isHome = computed(() => route.meta.tab === 'home');

const tabs = [
  { path: '/',                  tab: 'home',    label: '首页',     icon: '🗺️' },
  { path: '/country-structure', tab: 'country', label: '架构',     icon: '🏛️' },
  { path: '/ranking',           tab: 'ranking', label: '排行榜',    icon: '🏆' },
  { path: '/history',           tab: 'history', label: '历史沿革',  icon: '📜' }
];

const time = ref(''), date = ref('');
let timer = 0;
const pad = (n: number) => String(n).padStart(2, '0');
function tick() {
  const d = new Date();
  time.value = `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
  date.value = `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}`;
}
onMounted(() => { tick(); timer = window.setInterval(tick, 1000); });
onUnmounted(() => clearInterval(timer));
</script>

<style scoped lang="scss">
.front-shell { display: flex; flex-direction: column; height: 100vh; overflow: hidden; }

.top-bar {
  flex-shrink: 0;
  height: 60px;
  display: grid;
  grid-template-columns: 280px 1fr 220px;
  align-items: center;
  padding: 0 28px;
  background: rgba(8, 28, 60, .75);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  border-bottom: 1px solid var(--c-divider);
  position: relative;
  z-index: 50;
}

.left { display: flex; align-items: center; gap: 12px;
  .logo { font-size: 24px; }
  .brand {
    font-size: 18px; letter-spacing: 4px; font-weight: 700;
    background: linear-gradient(180deg, #fff 0%, #5fc8ff 100%);
    -webkit-background-clip: text; background-clip: text; color: transparent;
    text-shadow: 0 0 30px rgba(0, 240, 255, .4);
  }
}

.tabs { display: flex; justify-content: center; gap: 4px; }
.tab {
  position: relative;
  padding: 8px 18px;
  text-decoration: none;
  color: var(--c-text-soft);
  font-size: 13px;
  letter-spacing: 2px;
  border-radius: 4px;
  transition: all .2s;
  display: inline-flex; align-items: center; gap: 6px;
  border: 1px solid transparent;
  .ico { font-size: 14px; opacity: .85; }
  &:hover {
    color: var(--c-text);
    background: rgba(0, 200, 255, .08);
  }
  &.active {
    color: #fff;
    background: linear-gradient(180deg, rgba(0, 200, 255, .25), rgba(0, 200, 255, .05));
    border-color: var(--c-primary-deep);
    box-shadow: 0 0 18px rgba(0, 200, 255, .25);
    text-shadow: 0 0 8px var(--c-primary-glow);
    &::after {
      content: ''; position: absolute; left: 10%; right: 10%; bottom: -1px;
      height: 2px; background: var(--c-primary);
      box-shadow: 0 0 8px var(--c-primary);
    }
  }
}

.right { display: flex; justify-content: flex-end; }
.clock {
  display: inline-flex; flex-direction: column; align-items: flex-end;
  line-height: 1.3;
  b { font-size: 16px; color: var(--c-primary); font-weight: 500;
    font-family: 'Consolas', monospace;
    text-shadow: 0 0 10px var(--c-primary-glow); }
  em { font-style: normal; font-size: 11px; color: var(--c-text-soft); }
}

.content { flex: 1; overflow: hidden; min-height: 0; }

.fade-enter-active, .fade-leave-active { transition: opacity .25s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
