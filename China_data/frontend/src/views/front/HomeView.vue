<template>
  <div class="home">
    <div class="left-col">
      <div class="glass-panel panel">
        <h3>{{ statTitle }}</h3>
        <div class="stat-grid">
          <div class="stat-card" v-for="(s, i) in statCards" :key="i">
            <span class="num">{{ s.num }}</span>
            <div class="label">{{ s.label }}</div>
          </div>
        </div>
      </div>
      <div class="glass-panel panel fill">
        <h3>当前区域信息</h3>
        <ul class="info-list">
          <li v-for="(r, i) in infoRows" :key="i">
            <span class="k">{{ r.k }}</span><span class="v">{{ r.v }}</span>
          </li>
          <li class="empty" v-if="!infoRows.length">尚未填写自定义信息</li>
        </ul>
      </div>
    </div>

    <div class="center-col">
      <nav class="breadcrumb">
        <template v-for="(name, idx) in pathNames" :key="idx">
          <span
            class="crumb"
            :class="{ current: idx === pathNames.length - 1 }"
            @click="idx < pathNames.length - 1 && jumpTo(idx)"
          >{{ name }}</span>
          <span class="sep" v-if="idx < pathNames.length - 1">›</span>
        </template>
        <span class="back-btn" :class="{ disabled: path.length <= 1 }" @click="goBack">← 返回上级</span>
      </nav>

      <div class="stage" ref="stageEl">
        <div v-show="!isLeaf" class="chart-host" ref="chartHostEl"></div>
        <div v-show="isLeaf" class="leaflet-host" ref="leafletHostEl">
          <div v-if="leafletEmpty" class="map-empty">
            <div class="ico">📍</div>
            <div>暂无该位置经纬度</div>
            <div class="hint">可在后台为节点填写经纬度后查看实景</div>
          </div>
        </div>
        <div v-if="loading" class="loading">加载中</div>
      </div>
    </div>

    <div class="right-col">
      <div class="glass-panel panel children-panel">
        <h3>下级区域 <small>共 {{ children.length }}</small></h3>
        <ul class="rank-list scroll">
          <li v-for="(c, i) in children" :key="c.adcode" @click="drillTo(c.adcode, c.name)">
            <span class="rank-no">{{ i + 1 }}</span>
            <span class="rank-name">{{ c.name }}</span>
            <span class="rank-val" :style="{ color: c.recorded ? '#7CFC00' : '#5a87b8' }">
              {{ c.recorded ? '已录入' : (c.fromGeo ? '未录入' : '▸ 进入') }}
            </span>
          </li>
          <li v-if="!children.length" class="empty">无下级区域</li>
        </ul>
      </div>
      <div class="glass-panel panel fill weather-panel">
        <h3>
          实时天气
          <small class="live"><i /> LIVE · {{ liveCountdown }}s</small>
        </h3>

        <!-- 当前节点的天气大卡 -->
        <div class="weather-current" v-if="weatherCurrent">
          <div class="wc-main">
            <div class="wc-icon" :data-icon="weatherCurrent.icon">{{ weatherCurrent.icon }}</div>
            <div class="wc-meta">
              <div class="wc-city">{{ weatherCurrent.city }}</div>
              <div class="wc-weather">{{ weatherCurrent.weather }}</div>
            </div>
            <div class="wc-temp">
              <b>{{ Math.round(weatherCurrent.temp) }}</b><em>°C</em>
            </div>
          </div>
          <div class="wc-extra">
            <span title="体感"><i class="dot" />体感 {{ Math.round(weatherCurrent.feelsLike ?? weatherCurrent.temp) }}°</span>
            <span title="湿度"><i class="dot" />湿度 {{ weatherCurrent.humidity ?? '—' }}%</span>
            <span title="风" v-if="weatherCurrent.windDir || weatherCurrent.windSpeed">
              <i class="dot" />{{ weatherCurrent.windDir || '风' }} {{ weatherCurrent.windSpeed?.toFixed(1) || '—' }} m/s
            </span>
          </div>
        </div>

        <!-- 全国主要省份天气列表 -->
        <div class="weather-list-title" v-if="weatherList.length">全国主要省份</div>
        <ul class="weather-list scroll" v-if="weatherList.length">
          <li v-for="w in weatherList" :key="w.adcode" @click="drillTo(w.adcode, w.city)">
            <span class="w-ico">{{ w.icon }}</span>
            <span class="w-city">{{ w.city }}</span>
            <span class="w-desc">{{ w.weather }}</span>
            <span class="w-temp">{{ Math.round(w.temp) }}°</span>
          </li>
        </ul>
        <div class="empty" v-if="!weatherCurrent">天气数据加载中...</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import * as echarts from 'echarts';
import L from 'leaflet';
import { useTreeStore } from '@/stores/tree';
import { fetchGeoJson, LEVEL_NAMES, type NodeDTO } from '@/api/node';
import { fetchWeather, fetchWeatherOverview, type WeatherDTO } from '@/api/weather';
import { onDataUpdate } from '@/utils/broadcast';

const treeStore = useTreeStore();
const route = useRoute();
const router = useRouter();

const path = ref<string[]>(['100000']);
const pathNames = ref<string[]>(['中国']);
const loading = ref(false);

const chartHostEl = ref<HTMLDivElement>();
const leafletHostEl = ref<HTMLDivElement>();
let chart: echarts.ECharts | null = null;
let leafletMap: L.Map | null = null;
let leafletMarker: L.Marker | null = null;

const currentGeo = ref<any>(null);
const isLeaf = ref(false);
const userNode = ref<NodeDTO | null>(null);
const leafletEmpty = ref(false);

const metric = ref('');

/* ============== 天气状态 ============== */
const weatherCurrent = ref<WeatherDTO | null>(null);
const weatherList = ref<WeatherDTO[]>([]);
const liveCountdown = ref(3);
let weatherTimer: number | null = null;
let countdownTimer: number | null = null;
const POLL_MS = 3000;

async function refreshWeather() {
  const ad = path.value[path.value.length - 1];
  try {
    const [cur, all] = await Promise.all([
      fetchWeather(ad),
      fetchWeatherOverview()
    ]);
    weatherCurrent.value = cur;
    weatherList.value = all;
  } catch { /* 静默,下个 tick 重试 */ }
}

function startWeatherLoop() {
  refreshWeather();
  if (weatherTimer) clearInterval(weatherTimer);
  weatherTimer = window.setInterval(refreshWeather, POLL_MS);
  if (countdownTimer) clearInterval(countdownTimer);
  liveCountdown.value = POLL_MS / 1000;
  countdownTimer = window.setInterval(() => {
    liveCountdown.value -= 1;
    if (liveCountdown.value <= 0) liveCountdown.value = POLL_MS / 1000;
  }, 1000);
}

const currentName = computed(() => pathNames.value[pathNames.value.length - 1]);
const currentLevel = computed(() => path.value.length - 1);

/* ============== 数据加载 ============== */
async function loadAll() {
  loading.value = true;
  try {
    if (!treeStore.tree['100000']) await treeStore.refresh();
    await renderAll();
    // 外部跳转:?goto=440000 → 自动钻到该 adcode
    const goto = (route.query.goto as string) || '';
    if (goto && goto !== path.value[path.value.length - 1]) {
      await drillToByAdcode(goto);
      router.replace({ path: '/', query: {} });
    }
  } finally { loading.value = false; }
}

/** 直接钻到任意 adcode(逐级补面包屑) */
async function drillToByAdcode(adcode: string) {
  const node = treeStore.findByAdcode(adcode);
  if (node) {
    // 反推 path
    const chain: { adcode: string; name: string }[] = [];
    let cur: NodeDTO | null = node;
    const findParent = (ad: string): NodeDTO | null => {
      const r = treeStore.tree['100000'];
      if (!r) return null;
      const walk = (n: NodeDTO): NodeDTO | null => {
        if (!n.children) return null;
        for (const k in n.children) {
          if (k === ad) return n;
          const got = walk(n.children[k]);
          if (got) return got;
        }
        return null;
      };
      return walk(r);
    };
    while (cur && cur.adcode !== '100000') {
      chain.unshift({ adcode: cur.adcode, name: cur.name });
      cur = findParent(cur.adcode);
    }
    path.value = ['100000', ...chain.map(c => c.adcode)];
    pathNames.value = ['中国', ...chain.map(c => c.name)];
    await renderAll();
  } else {
    // 用户树没记录:直接附在国家级后面尝试
    path.value = ['100000', adcode];
    pathNames.value = ['中国', adcode];
    await renderAll();
  }
}

async function renderAll() {
  const adcode = path.value[path.value.length - 1];
  let geo: any = null;
  let leaf = false;
  try {
    geo = await fetchGeoJson(adcode);
  } catch {
    if (path.value.length >= 2) {
      try {
        const parentGeo = await fetchGeoJson(path.value[path.value.length - 2]);
        const f = (parentGeo.features || []).find((x: any) =>
          String(x.properties.adcode) === String(adcode));
        if (f) { geo = { type: 'FeatureCollection', features: [f] }; leaf = true; }
        else { leaf = true; geo = null; }
      } catch { leaf = true; geo = null; }
    } else { leaf = true; geo = null; }
  }
  currentGeo.value = geo;
  isLeaf.value = leaf;
  userNode.value = treeStore.findByAdcode(adcode);

  await nextTick();
  if (leaf) renderLeaflet(adcode, userNode.value);
  else renderEcharts(geo);
}

/* ============== ECharts 行政地图 ============== */
function renderEcharts(geo: any) {
  if (!chartHostEl.value) return;
  if (!chart) {
    chart = echarts.init(chartHostEl.value);
    chart.on('click', (params: any) => {
      const adcode = params.data?.adcode;
      const name = params.data?.name || params.name;
      if (adcode) drillTo(adcode, name);
    });
    window.addEventListener('resize', onResize);
  }
  const mapName = 'm_' + path.value[path.value.length - 1];
  echarts.registerMap(mapName, geo);
  const features = geo?.features || [];
  const data = features.map((f: any) => {
    const ad = String(f.properties.adcode);
    const child = treeStore.findByAdcode(ad);
    let value: number | null = null;
    if (metric.value && child?.info) {
      const v = parseFloat(String((child.info as any)[metric.value]));
      if (!isNaN(v)) value = v;
    }
    return { name: f.properties.name, adcode: ad, value, hasUser: !!child };
  });
  const values = data.map((d: any) => d.value).filter((v: any) => v != null);

  chart!.setOption({
    backgroundColor: 'transparent',
    animation: false,
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(8, 28, 60, .92)',
      borderColor: '#00f0ff',
      textStyle: { color: '#c8e6ff' },
      extraCssText: 'box-shadow: 0 6px 26px rgba(0, 240, 255, .25); backdrop-filter: blur(4px);',
      formatter: (p: any) => {
        const tag = p.data?.hasUser
          ? '<span style="color:#7CFC00">●</span> 已录入'
          : '<span style="color:#7fb8e8">○</span> 未录入';
        const val = (p.value != null && !isNaN(p.value) && metric.value)
          ? `<br/>${metric.value}: ${p.value}` : '';
        return `<b style="color:#00f0ff">${p.name}</b><br/>${tag}${val}`;
      }
    },
    visualMap: values.length ? {
      left: 20, bottom: 30, min: Math.min(...values), max: Math.max(...values),
      calculable: true, text: ['高', '低'], textStyle: { color: '#7fb8e8' },
      inRange: { color: ['#0a3a6e', '#1976d2', '#00bcd4', '#7fffd4', '#ffe75c'] }
    } : null,
    geo: {
      map: mapName, roam: true, zoom: 1.1,
      itemStyle: {
        areaColor: 'rgba(0, 40, 100, .4)',
        borderColor: 'rgba(0, 200, 255, .5)', borderWidth: 1,
        shadowColor: 'rgba(0, 200, 255, .4)', shadowBlur: 15
      },
      emphasis: {
        itemStyle: { areaColor: 'rgba(0, 200, 255, .45)',
          borderColor: '#fff', shadowBlur: 22, shadowColor: 'rgba(0, 240, 255, .65)' },
        label: { color: '#fff', fontSize: 14, fontWeight: 600,
          textShadowColor: 'rgba(34, 211, 238, .6)', textShadowBlur: 6 }
      },
      label: { show: true, color: '#c8e6ff', fontSize: 11 }
    },
    series: [{ name: '区域', type: 'map', geoIndex: 0, data }]
  }, true);
}

function onResize() {
  chart?.resize();
  leafletMap?.invalidateSize();
}

/* ============== Leaflet 实景 ============== */
function renderLeaflet(adcode: string, node: NodeDTO | null) {
  if (!leafletHostEl.value) return;
  if (!leafletMap) {
    leafletMap = L.map(leafletHostEl.value, { zoomControl: true, attributionControl: true, preferCanvas: true });
    L.tileLayer(
      'https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}',
      { subdomains: '1234', maxZoom: 18, minZoom: 4, attribution: '© 高德地图' }
    ).addTo(leafletMap);
  }
  if (leafletMarker) { leafletMap.removeLayer(leafletMarker); leafletMarker = null; }

  let lng = node?.lng ? parseFloat(node.lng) : NaN;
  let lat = node?.lat ? parseFloat(node.lat) : NaN;
  if ((isNaN(lng) || isNaN(lat)) && currentGeo.value?.features) {
    const self = currentGeo.value.features.find((f: any) =>
      String(f.properties.adcode) === String(adcode));
    if (self?.properties.center) { lng = self.properties.center[0]; lat = self.properties.center[1]; }
  }
  if (isNaN(lng) || isNaN(lat)) {
    leafletEmpty.value = true;
    leafletMap.setView([35, 105], 4);
  } else {
    leafletEmpty.value = false;
    const icon = L.divIcon({
      className: 'pin-marker',
      html: '<div class="pin-body"></div><div class="pin-dot"></div>',
      iconSize: [36, 36], iconAnchor: [18, 30]
    });
    leafletMarker = L.marker([lat, lng], { icon }).addTo(leafletMap);
    leafletMarker.bindPopup(
      `<div style="text-align:center;color:#001;font-weight:600">${currentName.value}</div>` +
      `<div style="font-size:11px;color:#666;text-align:center;margin-top:4px">${lng.toFixed(6)}, ${lat.toFixed(6)}</div>`
    ).openPopup();
    leafletMap.setView([lat, lng], 14);
  }
  setTimeout(() => leafletMap?.invalidateSize(), 80);
}

/* ============== 派生 / 计算 ============== */
const statTitle = computed(() => {
  if (currentLevel.value === 0) return '全国区域概览';
  return `${currentName.value} · 下属概览`;
});

const statCards = computed(() => {
  const ad = path.value[path.value.length - 1];
  const lv = currentLevel.value;

  // 直接下级:优先用 GeoJSON 的 features.length(权威);否则回退到 user 树
  const geoChildCount = currentGeo.value?.features?.length || 0;
  const userNodeRef = treeStore.findByAdcode(ad);

  const userCounts = [0, 0, 0, 0, 0, 0, 0, 0];
  function walk(n: NodeDTO | null, depth: number) {
    if (!n || !n.children) return;
    for (const k in n.children) {
      if (depth <= 7) userCounts[depth]++;
      walk(n.children[k], depth + 1);
    }
  }
  walk(userNodeRef, 1);

  const c1 = Math.max(geoChildCount, userCounts[1]);
  const c2 = userCounts[2];
  const c3 = userCounts[3];
  const c4 = userCounts[4] + userCounts[5] + userCounts[6];

  return [
    { num: c1, label: LEVEL_NAMES[lv + 1] || '子项' },
    { num: c2, label: LEVEL_NAMES[lv + 2] || '子项' },
    { num: c3, label: LEVEL_NAMES[lv + 3] || '子项' },
    { num: c4, label: (LEVEL_NAMES[lv + 4] || '子项') + (userCounts[5] || userCounts[6] ? '及以下' : '') }
  ];
});

const infoRows = computed(() => {
  const ad = path.value[path.value.length - 1];
  const rows: { k: string; v: string }[] = [
    { k: '名称', v: currentName.value },
    { k: '行政编码', v: ad },
    { k: '层级', v: LEVEL_NAMES[currentLevel.value] || ('级 ' + currentLevel.value) }
  ];
  const node = userNode.value;
  if (node?.lng && node?.lat) rows.push({ k: '经纬度', v: `${node.lng}, ${node.lat}` });
  if (node?.info) {
    for (const k in node.info) {
      const v = (node.info as any)[k];
      if (v != null && String(v).length) rows.push({ k, v: String(v) });
    }
  }
  return rows;
});

const children = computed(() => {
  if (isLeaf.value) {
    const node = userNode.value;
    const kids = node?.children ? Object.values(node.children) : [];
    return kids.map(v => ({ adcode: v.adcode, name: v.name, recorded: false, fromGeo: false }));
  }
  const feats = currentGeo.value?.features || [];
  return feats.map((f: any) => {
    const ad = String(f.properties.adcode);
    return {
      adcode: ad,
      name: f.properties.name,
      recorded: !!treeStore.findByAdcode(ad),
      fromGeo: true
    };
  });
});

const metricKeys = computed(() => {
  const set = new Set<string>();
  const collect = (node: NodeDTO | null) => {
    if (!node?.info) return;
    for (const k in node.info) {
      if (!isNaN(parseFloat(String((node.info as any)[k])))) set.add(k);
    }
  };
  if (isLeaf.value) {
    const node = userNode.value;
    if (node?.children) Object.values(node.children).forEach(collect);
  } else {
    (currentGeo.value?.features || []).forEach((f: any) => {
      const child = treeStore.findByAdcode(String(f.properties.adcode));
      collect(child);
    });
  }
  return [...set];
});

const rankList = computed(() => {
  if (!metric.value) return [];
  const list: any[] = [];
  if (isLeaf.value) {
    const kids = userNode.value?.children ? Object.values(userNode.value.children) : [];
    kids.forEach((v: any) => {
      const x = parseFloat(v.info?.[metric.value]);
      if (!isNaN(x)) list.push({ name: v.name, value: x, raw: v.info[metric.value], adcode: v.adcode });
    });
  } else {
    (currentGeo.value?.features || []).forEach((f: any) => {
      const ad = String(f.properties.adcode);
      const child = treeStore.findByAdcode(ad);
      if (child?.info && !isNaN(parseFloat(String((child.info as any)[metric.value])))) {
        list.push({
          name: f.properties.name,
          value: parseFloat(String((child.info as any)[metric.value])),
          raw: (child.info as any)[metric.value],
          adcode: ad
        });
      }
    });
  }
  list.sort((a, b) => b.value - a.value);
  return list.slice(0, 10);
});

/* ============== 钻取 ============== */
function drillTo(adcode: string, name?: string) {
  if (!adcode) return;
  if (path.value[path.value.length - 1] === adcode) return;
  path.value.push(adcode);
  pathNames.value.push(name || adcode);
  renderAll();
}
function jumpTo(idx: number) {
  path.value = path.value.slice(0, idx + 1);
  pathNames.value = pathNames.value.slice(0, idx + 1);
  renderAll();
}
function goBack() {
  if (path.value.length <= 1) return;
  path.value.pop();
  pathNames.value.pop();
  renderAll();
}

watch(metric, () => {
  if (!isLeaf.value && currentGeo.value) renderEcharts(currentGeo.value);
});

/** 切换节点后,若可选字段含 GDP / 人口 / 面积 等常用项,自动选中(优先 GDP) */
const PREFERRED_METRICS = ['GDP', '人口', '面积'];
watch(metricKeys, keys => {
  if (metric.value && keys.includes(metric.value)) return;
  for (const k of PREFERRED_METRICS) {
    if (keys.includes(k)) { metric.value = k; return; }
  }
  // 否则保留空(用户手动选)
});

/* ============== 生命周期 ============== */
let _offUpdate: (() => void) | null = null;
onMounted(async () => {
  await loadAll();
  // 启动 3s 天气轮询
  startWeatherLoop();
  // 后台改节点 / 照片 → 重新拉树并重渲染
  _offUpdate = onDataUpdate(['node', 'photo'], async () => {
    await treeStore.refresh();
    await renderAll();
  });
});
onBeforeUnmount(() => {
  _offUpdate?.();
  if (weatherTimer) clearInterval(weatherTimer);
  if (countdownTimer) clearInterval(countdownTimer);
  window.removeEventListener('resize', onResize);
  chart?.dispose(); chart = null;
  leafletMap?.remove(); leafletMap = null;
});

// 当路径变化(钻取)时,重新拉一次天气
watch(() => path.value.join(','), () => { refreshWeather(); });
</script>

<style scoped lang="scss">
.home {
  display: grid;
  grid-template-columns: 320px 1fr 320px;
  gap: 16px; padding: 16px;
  height: 100%; min-height: 0;
}
.left-col, .right-col, .center-col { display: flex; flex-direction: column; gap: 16px; min-height: 0; }
.panel { padding: 16px; }
.panel.fill { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.panel.fill > ul, .panel.fill > .scroll { flex: 1; overflow-y: auto; min-height: 0; }
.panel.children-panel {
  flex: 0 1 auto; display: flex; flex-direction: column;
  max-height: 42%;
}
.panel.children-panel > ul.scroll { flex: 1; overflow-y: auto; min-height: 0; }

h3 {
  font-size: 13px; padding-bottom: 12px; margin-bottom: 14px;
  color: var(--c-text); letter-spacing: 0; font-weight: 600;
  border-bottom: 1px solid var(--c-divider);
  display: flex; align-items: center; gap: 8px;
  text-transform: uppercase;
  small { margin-left: auto; font-size: 11px; color: var(--c-text-dim); font-weight: 500;
    text-transform: none; letter-spacing: 0; }
}

.stat-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.stat-card {
  padding: 14px; text-align: center; border-radius: 3px;
  background: linear-gradient(135deg, rgba(0, 150, 255, .18), rgba(0, 80, 200, .08));
  border: 1px solid var(--c-border);
  transition: all .2s;
  &:hover { border-color: var(--c-primary); box-shadow: 0 0 14px rgba(0, 200, 255, .2); }
  .num { display: block; font-size: 26px; color: var(--c-primary); font-weight: 600;
    text-shadow: 0 0 10px var(--c-primary-glow);
    font-family: 'Consolas', monospace; line-height: 1.1; }
  .label { font-size: 12px; color: var(--c-text-soft); margin-top: 4px; letter-spacing: 1px; }
}

.info-list, .rank-list { list-style: none; margin: 0; padding: 0; }
.info-list li {
  padding: 8px 4px; border-bottom: 1px dashed var(--c-divider);
  font-size: 13px; display: flex; justify-content: space-between; gap: 12px;
  .k { color: var(--c-text-soft); flex-shrink: 0; }
  .v { color: var(--c-text); text-align: right; word-break: break-all; font-weight: 500; }
}
.info-list li:last-child { border-bottom: 0; }

.metric-select {
  width: 100%; padding: 7px 10px; margin-bottom: 10px;
  background: rgba(8, 28, 60, .8); color: var(--c-primary);
  border: 1px solid var(--c-border); border-radius: 3px;
  outline: none; font-size: 13px;
  &:hover, &:focus { border-color: var(--c-primary); box-shadow: 0 0 10px rgba(0, 240, 255, .1); }
  option { color: #051019; background: #082040; }
}

.rank-list li {
  display: flex; align-items: center; padding: 8px 4px; font-size: 13px;
  border-bottom: 1px dashed var(--c-divider); cursor: pointer; gap: 10px;
  transition: all .15s;
  .rank-no {
    width: 22px; height: 22px; line-height: 22px; text-align: center;
    background: rgba(0, 240, 255, .08); color: var(--c-primary); border-radius: 3px;
    font-size: 12px; font-weight: 700;
  }
  &:nth-child(1) .rank-no { background: linear-gradient(135deg, #ff5a7e, #f43f5e); color: #fff;
    box-shadow: 0 0 10px rgba(244, 63, 94, .5); }
  &:nth-child(2) .rank-no { background: linear-gradient(135deg, #fb923c, #f97316); color: #fff; }
  &:nth-child(3) .rank-no { background: linear-gradient(135deg, #fbbf24, #f59e0b); color: #fff; }
  .rank-name { flex: 1; color: #c8e6ff; }
  .rank-val { color: var(--c-primary); font-family: monospace; font-size: 12px; font-weight: 600; }
  &:hover { background: rgba(0, 240, 255, .05); }
}
.empty {
  color: var(--c-text-dim); text-align: center; padding: 30px 10px;
  font-size: 13px; font-style: italic; display: block;
}

.breadcrumb {
  display: flex; align-items: center; gap: 6px; padding: 10px 16px;
  background: rgba(0, 40, 100, .4); border: 1px solid var(--c-border);
  border-radius: 4px; flex-wrap: wrap; min-height: 44px;
  .crumb {
    padding: 4px 12px; border-radius: 3px; cursor: pointer;
    background: rgba(0, 150, 255, .15); color: var(--c-text); font-size: 13px;
    border: 1px solid var(--c-border); transition: all .2s;
    &:hover { background: rgba(0, 200, 255, .3); color: #fff; }
    &.current { background: rgba(0, 240, 255, .3); color: #fff;
      cursor: default; font-weight: 500;
      box-shadow: 0 0 10px var(--c-primary-glow);
      border-color: var(--c-primary); }
  }
  .sep { color: var(--c-text-dim); }
  .back-btn {
    margin-left: auto; padding: 5px 12px; cursor: pointer;
    background: transparent; color: var(--c-primary); font-size: 13px;
    border: 1px solid var(--c-divider); border-radius: 6px;
    transition: all .15s;
    &:hover { background: var(--c-primary-soft); border-color: var(--c-primary-light); }
    &.disabled { opacity: .35; cursor: not-allowed; }
  }
}

.stage {
  flex: 1; background: rgba(0, 60, 120, .3);
  border: 1px solid var(--c-border); border-radius: 4px;
  position: relative; overflow: hidden; min-height: 0;
  box-shadow: var(--glow-cyan);
}
.chart-host, .leaflet-host { position: absolute; inset: 0; width: 100%; height: 100%; }
.leaflet-host { background: #04122b; }
:deep(.pin-marker) { width: 36px; height: 36px; position: relative;
  .pin-body { width: 30px; height: 30px; border-radius: 50% 50% 50% 0;
    background: linear-gradient(135deg, var(--c-primary), var(--c-accent));
    transform: rotate(-45deg); position: absolute; left: 3px; top: 0;
    box-shadow: 0 0 20px var(--c-primary-glow); border: 2px solid #fff;
  }
  .pin-dot { width: 10px; height: 10px; background: #fff; border-radius: 50%;
    position: absolute; left: 13px; top: 8px; }
}
.map-empty {
  position: absolute; inset: 0; display: flex; flex-direction: column;
  align-items: center; justify-content: center; color: var(--c-text-soft);
  font-size: 14px; letter-spacing: 1px;
  background: rgba(8, 28, 60, .85); z-index: 1000;
  .ico { font-size: 56px; margin-bottom: 14px; opacity: .55; }
  .hint { color: var(--c-text-dim); font-size: 12px; margin-top: 10px; opacity: .9; }
}
.loading {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center;
  background: rgba(255, 255, 255, .65); color: var(--c-primary); font-size: 15px;
  letter-spacing: 2px; z-index: 1500; backdrop-filter: blur(3px);
  &::before {
    content: ''; width: 20px; height: 20px; margin-right: 12px;
    border: 2px solid var(--c-primary); border-top-color: transparent; border-radius: 50%;
    animation: spin 1s linear infinite;
  }
}
@keyframes spin { to { transform: rotate(360deg); } }

/* =================== 天气面板 =================== */
.weather-panel {
  h3 .live {
    display: inline-flex; align-items: center; gap: 4px;
    color: var(--c-primary-deep); font-size: 11px; font-weight: 700;
    letter-spacing: 1px; margin-left: auto;
    i { display: inline-block; width: 8px; height: 8px; border-radius: 50%;
      background: #00f0ff; box-shadow: 0 0 8px var(--c-primary-glow);
      animation: pulse-dot 1.2s ease-in-out infinite; }
  }
}
@keyframes pulse-dot {
  0%, 100% { transform: scale(.85); opacity: .7; }
  50%      { transform: scale(1.2); opacity: 1; }
}

.weather-current {
  padding: 14px 14px 10px;
  background: var(--c-card-soft);
  border: 1px solid var(--c-divider);
  border-radius: 10px;
  margin-bottom: 12px;
  position: relative; overflow: hidden;
  &::before {
    content: ''; position: absolute; right: -20px; top: -20px;
    width: 90px; height: 90px; border-radius: 50%;
    background: radial-gradient(circle, rgba(0, 240, 255, .1), transparent 70%);
    pointer-events: none;
  }
  .wc-main { display: flex; align-items: center; gap: 10px; position: relative; }
  .wc-icon { font-size: 38px; line-height: 1;
    animation: float-y 3s ease-in-out infinite;
    filter: drop-shadow(0 4px 8px var(--c-primary-glow));
  }
  .wc-meta { flex: 1; min-width: 0;
    .wc-city { font-size: 14px; color: var(--c-primary-deep); font-weight: 700;
      overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .wc-weather { font-size: 12px; color: var(--c-text-soft); margin-top: 2px; }
  }
  .wc-temp {
    b { font-size: 32px; color: var(--c-primary-deep); font-weight: 700;
      font-family: 'Consolas', monospace; line-height: 1; }
    em { font-size: 12px; color: var(--c-text-soft); font-style: normal; margin-left: 2px; }
  }
  .wc-extra {
    margin-top: 10px; padding-top: 10px;
    border-top: 1px dashed rgba(0, 240, 255, .12);
    display: flex; flex-wrap: wrap; gap: 12px;
    font-size: 11px; color: var(--c-text-soft);
    span { display: inline-flex; align-items: center; gap: 4px; }
    .dot { width: 5px; height: 5px; border-radius: 50%;
      background: var(--c-primary); display: inline-block; }
  }
}

.weather-list-title {
  font-size: 11px; color: var(--c-text-soft); letter-spacing: 1px;
  margin: 4px 0 6px; padding: 0 4px;
}
.weather-list {
  list-style: none; margin: 0; padding: 0;
  flex: 1; overflow-y: auto; min-height: 0;
  li {
    display: grid;
    grid-template-columns: 26px 1fr auto 44px;
    gap: 8px; align-items: center;
    padding: 6px 4px; font-size: 12px;
    border-bottom: 1px dashed var(--c-divider);
    cursor: pointer; transition: background .15s;
    &:hover { background: var(--c-primary-soft); }
    .w-ico { font-size: 18px; }
    .w-city { color: var(--c-text); font-weight: 500; overflow: hidden;
      text-overflow: ellipsis; white-space: nowrap; }
    .w-desc { color: var(--c-text-dim); font-size: 11px; }
    .w-temp { color: var(--c-primary-deep); font-weight: 700; text-align: right;
      font-family: 'Consolas', monospace; }
  }
}

/* HUD 角落标 */

@keyframes float-y {
  0%, 100% { transform: translateY(0); }
  50%      { transform: translateY(-3px); }
}
</style>
