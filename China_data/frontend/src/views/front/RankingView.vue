<template>
  <div class="rk">
    <header class="head glass-panel">
      <div class="region">
        <label>区域</label>
        <el-select v-model="region" placeholder="全国" clearable size="default" @change="loadItems">
          <el-option label="全国" :value="''" />
          <el-option v-for="r in regionOptions" :key="r.adcode" :label="r.name" :value="r.adcode" />
        </el-select>
      </div>
      <div class="cats">
        <div
          v-for="c in categories"
          :key="c.code"
          class="cat-card"
          :class="{ active: activeCode === c.code }"
          @click="activeCode = c.code; loadItems()"
        >
          <span class="ico">{{ c.icon || '🏆' }}</span>
          <span class="name">{{ c.name }}</span>
        </div>
        <div class="cat-card placeholder" v-if="!categories.length">暂无维度,请到后台添加</div>
      </div>
    </header>

    <main class="content">
      <section class="list glass-panel">
        <h3>
          <span>{{ activeCategory?.name || '排行' }} TOP {{ items.length }}</span>
          <small v-if="region">{{ regionName }}</small>
          <small v-else>全国</small>
        </h3>
        <ul class="rank-list">
          <li v-for="(it, i) in items" :key="it.id" @click="onClickItem(it)">
            <span class="rk-no">{{ it.rankNo || i + 1 }}</span>
            <div class="rk-meta">
              <div class="rk-name">{{ it.name }}</div>
              <div class="rk-desc" v-if="it.description">{{ it.description }}</div>
            </div>
            <div class="rk-score">
              <b>{{ it.score ?? '—' }}</b>
              <em v-if="it.unit">{{ it.unit }}</em>
            </div>
          </li>
          <li v-if="!items.length" class="empty">
            <div class="ico">🏆</div>
            <div>暂无 {{ activeCategory?.name || '该维度' }} 的排行数据</div>
            <small>可由管理员在后台添加</small>
          </li>
        </ul>
      </section>

      <section class="chart glass-panel">
        <h3>柱状对比</h3>
        <div class="chart-host" ref="chartHostEl"></div>
        <div v-if="!items.length" class="placeholder">无数据</div>
      </section>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import * as echarts from 'echarts';
import { useRouter } from 'vue-router';
import { fetchCategories, fetchItems, type RankingCategory, type RankingItem } from '@/api/ranking';
import { useTreeStore } from '@/stores/tree';
import { onDataUpdate } from '@/utils/broadcast';

const router = useRouter();
const tree = useTreeStore();

const categories = ref<RankingCategory[]>([]);
const items = ref<RankingItem[]>([]);
const activeCode = ref('');
const region = ref('');

const activeCategory = computed(() => categories.value.find(c => c.code === activeCode.value));

const regionOptions = computed(() => {
  const root = tree.tree['100000'];
  if (!root?.children) return [] as { adcode: string; name: string }[];
  return Object.values(root.children).map(p => ({ adcode: p.adcode, name: p.name }));
});

const regionName = computed(() => {
  if (!region.value) return '';
  return regionOptions.value.find(r => r.adcode === region.value)?.name || region.value;
});

const chartHostEl = ref<HTMLDivElement>();
let chart: echarts.ECharts | null = null;

async function loadCategories() {
  categories.value = await fetchCategories();
  if (!activeCode.value && categories.value.length) {
    activeCode.value = categories.value[0].code;
  }
}

async function loadItems() {
  if (!activeCode.value) { items.value = []; return; }
  items.value = await fetchItems(activeCode.value, region.value || undefined);
  await nextTick();
  renderChart();
}

function renderChart() {
  if (!chartHostEl.value) return;
  if (!chart) {
    chart = echarts.init(chartHostEl.value);
    window.addEventListener('resize', onResize);
  }
  const data = items.value.slice().reverse();
  chart.setOption({
    backgroundColor: 'transparent',
    grid: { left: 100, right: 20, top: 20, bottom: 20 },
    tooltip: { trigger: 'item',
      backgroundColor: 'rgba(8, 28, 60, .92)', borderColor: '#00f0ff',
      textStyle: { color: '#c8e6ff' },
      extraCssText: 'box-shadow: 0 6px 26px rgba(0, 240, 255, .25); backdrop-filter: blur(4px);' },
    xAxis: { type: 'value',
      axisLine: { lineStyle: { color: 'rgba(0, 240, 255, .12)' } },
      axisLabel: { color: '#7fb8e8' },
      splitLine: { lineStyle: { color: 'rgba(0, 240, 255, .05)' } } },
    yAxis: { type: 'category', data: data.map(d => d.name),
      axisLine: { lineStyle: { color: 'rgba(0, 240, 255, .12)' } },
      axisLabel: { color: '#c8e6ff' } },
    series: [{
      type: 'bar',
      data: data.map(d => d.score || 0),
      itemStyle: {
        borderRadius: [0, 6, 6, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
          { offset: 0, color: 'rgba(0, 240, 255, .15)' },
          { offset: 1, color: '#00f0ff' }
        ]),
        shadowColor: 'rgba(0, 240, 255, .35)', shadowBlur: 12
      },
      label: { show: true, position: 'right', color: '#00f0ff', fontWeight: 600,
        textShadowColor: 'rgba(34, 211, 238, .6)', textShadowBlur: 4 }
    }]
  }, true);
}
function onResize() { chart?.resize(); }

function onClickItem(it: RankingItem) {
  if (it.linkAdcode) router.push({ path: '/', query: { goto: it.linkAdcode } });
}

watch(() => activeCode.value, loadItems);

let _offUpdate: (() => void) | null = null;

onMounted(async () => {
  await tree.refresh().catch(() => {});
  await loadCategories();
  await loadItems();
  // 后台改了 ranking → 自动重拉
  _offUpdate = onDataUpdate(['ranking'], async () => {
    await loadCategories();
    await loadItems();
  });
});
onBeforeUnmount(() => {
  _offUpdate?.();
  window.removeEventListener('resize', onResize);
  chart?.dispose(); chart = null;
});
</script>

<style scoped lang="scss">
.rk { height: 100%; display: flex; flex-direction: column; padding: 16px; gap: 16px; min-height: 0; }
.head { padding: 16px; display: flex; align-items: center; gap: 20px; flex-shrink: 0; }
.region { display: flex; align-items: center; gap: 8px;
  label { color: var(--c-text-soft); font-size: 13px; } }
:deep(.el-select) { width: 140px; }

.cats { display: flex; flex: 1; flex-wrap: wrap; gap: 10px; }
.cat-card {
  padding: 10px 16px; cursor: pointer; display: inline-flex; align-items: center; gap: 8px;
  background: rgba(0, 60, 120, .35); color: var(--c-text-soft); font-size: 14px; letter-spacing: 1px;
  border: 1px solid var(--c-border); border-radius: 4px;
  transition: all .2s;
  .ico { font-size: 18px; }
  &:hover { background: rgba(0, 240, 255, .08); color: var(--c-primary-light);
    border-color: var(--c-primary-deep); }
  &.active {
    background: var(--c-primary);
    border-color: var(--c-primary); color: #fff;
    font-weight: 600;
  }
  &.placeholder { cursor: default; opacity: .55; }
}

.content { flex: 1; display: grid; grid-template-columns: 1fr 1fr; gap: 16px; min-height: 0; }
.list, .chart { padding: 16px; display: flex; flex-direction: column; min-height: 0; }
h3 {
  font-size: 13px; padding-bottom: 12px; margin-bottom: 14px;
  color: var(--c-text); letter-spacing: 0; font-weight: 600;
  border-bottom: 1px solid var(--c-divider);
  display: flex; align-items: center; gap: 8px;
  small { color: var(--c-text-soft); font-weight: normal; font-size: 12px; margin-left: auto; }
  &::before {
    content: ''; display: inline-block; width: 3px; height: 14px;
    background: var(--c-primary);
    border-radius: 2px; margin-right: 4px;
    box-shadow: 0 0 8px var(--c-primary-glow);
  }
}

.rank-list { list-style: none; margin: 0; padding: 0; flex: 1; overflow-y: auto; }
.rank-list li {
  display: flex; align-items: center; padding: 12px 8px; gap: 14px;
  border-bottom: 1px dashed var(--c-divider); cursor: pointer; transition: all .15s;
  &:hover { background: rgba(0, 240, 255, .05); }
  .rk-no {
    width: 32px; height: 32px; line-height: 32px; text-align: center; flex-shrink: 0;
    background: rgba(0, 240, 255, .08); color: var(--c-primary); border-radius: 4px;
    font-size: 14px; font-weight: 700;
  }
  &:nth-child(1) .rk-no { background: linear-gradient(135deg, #ff5a7e, #f43f5e); color: #fff;
    box-shadow: 0 4px 12px rgba(244,63,94,.5); }
  &:nth-child(2) .rk-no { background: linear-gradient(135deg, #fb923c, #f97316); color: #fff; }
  &:nth-child(3) .rk-no { background: linear-gradient(135deg, #fbbf24, #f59e0b); color: #fff; }
  .rk-meta { flex: 1; min-width: 0;
    .rk-name { color: #c8e6ff; font-size: 14px; font-weight: 600; }
    .rk-desc { color: var(--c-text-soft); font-size: 12px; margin-top: 3px;
      overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  }
  .rk-score { text-align: right; font-family: 'Consolas', monospace;
    b { color: var(--c-primary); font-size: 18px;
      text-shadow: 0 0 10px var(--c-primary-glow); }
    em { color: var(--c-text-soft); font-size: 11px; font-style: normal; margin-left: 4px; }
  }
}
.empty {
  flex-direction: column; gap: 6px; color: var(--c-text-soft);
  cursor: default; padding: 60px 20px;
  &:hover { background: transparent; }
  .ico { font-size: 56px; opacity: .35; margin-bottom: 6px; }
  small { font-size: 12px; opacity: .8; }
}

.chart { position: relative; }
.chart-host { flex: 1; min-height: 320px; }
.placeholder { position: absolute; inset: 60px 16px 16px; display: flex;
  align-items: center; justify-content: center; color: var(--c-text-dim);
  font-size: 13px; font-style: italic; }
</style>
