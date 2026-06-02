<template>
  <div class="mindmap" ref="hostEl"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';
import * as echarts from 'echarts';

interface MindNode {
  name: string;
  title?: string;
  description?: string;
  photo?: string;
  icon?: string;
  children?: MindNode[];
  [k: string]: any;
}

const props = withDefaults(defineProps<{
  data: MindNode | null;
  /** 'TB' 上→下,'LR' 左→右 */
  orient?: 'LR' | 'TB';
  /** 是否显示 +/- 折叠控制,默认 true */
  collapsible?: boolean;
  /** 初始展开深度(从根算)。例如 2 = 根 + 第一层子,后面默认折叠。-1 全展开 */
  initialDepth?: number;
  /** label 是否在 name 后追加 (title) */
  showTitle?: boolean;
}>(), {
  orient: 'TB',
  collapsible: true,
  initialDepth: 2,
  showTitle: false
});

const emit = defineEmits<{ (e: 'select', node: MindNode): void }>();

const hostEl = ref<HTMLDivElement>();
let chart: echarts.ECharts | null = null;
let ro: ResizeObserver | null = null;

/** 用户手动折叠/展开的节点 key 集合(覆盖 initialDepth 的默认) */
const userCollapsed = ref<Set<any>>(new Set());
const userExpanded = ref<Set<any>>(new Set());

function nodeKey(n: MindNode): any {
  return (n as any).id ?? n.name;
}

/** 给定节点和它的深度,决定是否应该"折叠"它(隐藏子) */
function isCollapsed(n: MindNode, depth: number): boolean {
  const k = nodeKey(n);
  if (userCollapsed.value.has(k)) return true;
  if (userExpanded.value.has(k)) return false;
  // initialDepth: -1 全展开;否则展示 depth <= initialDepth-1 的节点的子
  if (props.initialDepth < 0) return false;
  return depth >= props.initialDepth;
}

/** 把节点数据转换为 ECharts tree 的数据 */
function adapt(node: MindNode, depth: number): any {
  const r: any = { ...node };
  const hasKids = !!(node.children && node.children.length);

  // 节点 symbol —— 一律放在 label 下方(由 series.label.position = 'top' / 'left' 保证)
  if (node.photo) {
    r.symbol = 'image://' + encodeURI(node.photo);
    r.symbolSize = 56;
    r._sym = 'photo';
  } else if (hasKids && props.collapsible) {
    const collapsed = isCollapsed(node, depth);
    // 画一个圆 + 内含 +/-,作为可点击的折叠按钮
    r.symbol = collapsed ? PLUS_PATH : MINUS_PATH;
    r.symbolSize = 30;    // 加大 → 点击更准
    r._sym = collapsed ? 'plus' : 'minus';
    r.itemStyle = {
      color: collapsed ? '#0c4a6e' : '#082040',
      borderColor: '#38bdf8',
      borderWidth: 2,
      shadowColor: 'rgba(56, 189, 248, .55)',
      shadowBlur: 10
    };
  } else {
    r.symbol = 'emptyCircle';
    r.symbolSize = 12;
    r._sym = 'leaf';
  }

  // 标记是否还有(被折叠隐藏的)子,用于点击时判定
  r._hasKids = hasKids;
  r._key = nodeKey(node);

  // 折叠的节点不展示 children
  if (hasKids && !isCollapsed(node, depth)) {
    r.children = node.children!.map(c => adapt(c, depth + 1));
  } else {
    r.children = undefined;
  }
  return r;
}

/** SVG path:画一个圆 + 内置 +/- 形状。viewbox 内坐标 0..20 */
const PLUS_PATH =
  'path://M10 1 a9 9 0 1 0 0.0001 0 Z M5 10 L15 10 M10 5 L10 15';
const MINUS_PATH =
  'path://M10 1 a9 9 0 1 0 0.0001 0 Z M5 10 L15 10';

function render() {
  if (!hostEl.value || !props.data) return;
  if (!chart) {
    chart = echarts.init(hostEl.value);
    chart.on('click', onChartClick);
    window.addEventListener('resize', onResize);
  }

  const isTB = props.orient === 'TB';
  // 文字一律在符号上方 / 符号一律在文字下方 —— 不再区分叶子 / 非叶子
  const labelPos     = isTB ? 'top' : 'right';
  const leafLabelPos = labelPos;
  const labelAlign   = isTB ? 'center' : 'left';

  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'item', triggerOn: 'mousemove',
      backgroundColor: 'rgba(8, 28, 60, .92)',
      borderColor: '#00f0ff',
      borderWidth: 1,
      textStyle: { color: '#c8e6ff' },
      extraCssText: 'box-shadow: 0 6px 26px rgba(0, 240, 255, .25); backdrop-filter: blur(4px);',
      formatter: (p: any) => {
        const d = p.data || {};
        return [
          `<b style="color:#00f0ff">${d.icon || ''} ${d.name || ''}</b>`,
          d.title ? `<br/><span style="color:#7fb8e8">${d.title}</span>` : '',
          d.description ? `<br/><span style="color:#c8e6ff">${d.description}</span>` : ''
        ].join('');
      }
    },
    series: [{
      type: 'tree',
      data: [adapt(props.data, 0)],
      top: isTB ? '12%' : '6%',
      bottom: isTB ? '18%' : '6%',
      left: isTB ? '5%' : '8%',
      right: isTB ? '5%' : '15%',
      orient: props.orient,
      expandAndCollapse: false,   // 我们自己管(点击 +/- 切换)
      initialTreeDepth: -1,       // adapt 已经按照 initialDepth 处理过隐藏
      animationDurationUpdate: 350,
      layout: 'orthogonal',
      lineStyle: { color: 'rgba(56, 189, 248, .45)', width: 1.4, curveness: 0.5 },
      label: {
        position: labelPos,
        verticalAlign: 'middle',
        align: labelAlign,
        color: '#e6f3ff',
        fontSize: 13,
        fontWeight: 500,
        backgroundColor: 'rgba(8, 28, 60, .85)',
        borderColor: 'rgba(56, 189, 248, .55)',
        borderWidth: 1, borderRadius: 6,
        padding: [8, 14],
        distance: 14,
        shadowColor: 'rgba(56, 189, 248, .25)',
        shadowBlur: 10,
        formatter: (p: any) => {
          const d = p.data || {};
          const ico = d.icon ? d.icon + ' ' : '';
          const name = d.name || '';
          const showT = props.showTitle && d.title
            && d.title !== name
            && !name.includes('(') && !name.includes('(');
          return ico + name + (showT ? ` (${d.title})` : '');
        }
      },
      leaves: {
        label: {
          position: leafLabelPos,
          verticalAlign: 'middle',
          align: labelAlign,
          distance: 10
        }
      },
      emphasis: { focus: 'descendant',
        label: { backgroundColor: 'rgba(56, 189, 248, .25)',
                 borderColor: '#38bdf8', color: '#fff',
                 shadowBlur: 16, shadowColor: 'rgba(56, 189, 248, .65)' }
      },
      itemStyle: {
        color: '#38bdf8',
        borderColor: '#04122b', borderWidth: 2,
        shadowColor: 'rgba(56, 189, 248, .5)', shadowBlur: 12
      },
      roam: true,
      zoom: 1
    }]
  }, true);
}

/** 点击事件分流:
 *  - 点中 +/- 符号本身(SVG path) → 折叠/展开
 *  - 其他位置(标签文字 / 标签背景 / 头像 / 真叶子小圆点 / 空白) → 下钻进入节点
 */
function onChartClick(params: any) {
  if (!params?.data) return;
  const tgt: any = params.event?.target;
  const sym = params.data._sym;
  const key = params.data._key;
  const hasKids = !!params.data._hasKids;

  // 只有点击 +/- 那条 SVG path 才认为是"折叠按钮"点击
  const isPlusMinusClick =
    props.collapsible
    && hasKids
    && (sym === 'plus' || sym === 'minus')
    && tgt && tgt.type === 'path';

  if (isPlusMinusClick) {
    if (sym === 'plus') {
      userCollapsed.value.delete(key);
      userExpanded.value.add(key);
    } else {
      userExpanded.value.delete(key);
      userCollapsed.value.add(key);
    }
    render();
    return;
  }

  emit('select', params.data);
}

function onResize() { chart?.resize(); }

watch(() => props.data, () => {
  // 数据变了重置用户的折叠状态(避免脏 key)
  userCollapsed.value.clear();
  userExpanded.value.clear();
  render();
}, { deep: true });
watch(() => props.orient, render);
watch(() => props.collapsible, render);
watch(() => props.initialDepth, render);
watch(() => props.showTitle, render);

onMounted(() => {
  render();
  if (hostEl.value && typeof ResizeObserver !== 'undefined') {
    ro = new ResizeObserver(() => chart?.resize());
    ro.observe(hostEl.value);
  }
});
onBeforeUnmount(() => {
  ro?.disconnect(); ro = null;
  window.removeEventListener('resize', onResize);
  chart?.dispose(); chart = null;
});
</script>

<style scoped>
.mindmap { width: 100%; height: 100%; min-height: 360px; }
</style>
