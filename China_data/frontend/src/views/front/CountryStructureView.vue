<template>
  <div class="cs">
    <header class="top-bar glass-panel">
      <div class="seg">
        <button
          v-for="t in types"
          :key="t.code"
          class="seg-btn"
          :class="{ active: treeType === t.code }"
          @click="switchType(t.code)"
        >{{ t.icon }} {{ t.name }}</button>
      </div>

      <div class="path">
        <span class="p-label">路径:</span>
        <template v-for="(b, i) in breadcrumb" :key="b.id ?? i">
          <span
            class="p-crumb"
            :class="{ current: i === breadcrumb.length - 1 }"
            @click="i < breadcrumb.length - 1 && jumpToBread(i)"
          >{{ b.icon ? b.icon + ' ' : '' }}{{ b.name }}</span>
          <span class="sep" v-if="i < breadcrumb.length - 1">›</span>
        </template>
      </div>

      <el-button v-if="breadcrumb.length > 1 || mode === 'list'"
                 size="default" plain @click="goBack">← 返回上级</el-button>
    </header>

    <section class="stage glass-panel">
      <!-- 思维导图视图(点击 label = 下钻进入;节点的 +/- 控制展开收起) -->
      <template v-if="mode === 'mindmap'">
        <MindMap
          v-if="mindmapData"
          :data="mindmapData"
          orient="TB"
          :collapsible="true"
          :initial-depth="2"
          @select="onSelectMindNode"
        />
        <div class="empty-tip" v-else>
          <div class="ico">🌐</div>
          <div>加载中…</div>
        </div>
      </template>

      <!-- 节点详情页(点击任意节点后进入,统一显示) -->
      <UnitListView
        v-else-if="mode === 'list' && provinceNode"
        :province-node="provinceNode"
        @back="exitList"
        @show-persons="openPersons"
        @show-detail="enterByChild"
        @goto-map="gotoMap"
      />
    </section>

    <PersonMindMapDialog
      v-model="personDialogVisible"
      :unit-node="activeUnit"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import MindMap from '@/components/MindMap.vue';
import UnitListView from '@/components/UnitListView.vue';
import PersonMindMapDialog from '@/components/PersonMindMapDialog.vue';
import { fetchOrgTree, fetchOrgTreeTypes, nodesOnly,
         type OrgNode, type OrgTreeType } from '@/api/org';
import { onDataUpdate } from '@/utils/broadcast';

const router = useRouter();

/** 架构类型 — 启动后从后端动态加载 */
const types = ref<OrgTreeType[]>([
  { code: 'gov',    name: '国家架构', icon: '🏛️' },
  { code: 'person', name: '个人架构', icon: '👤' }
]);

const treeType = ref<string>('gov');

interface BreadItem { id: number | null; name: string; icon?: string; }
const breadcrumb = ref<BreadItem[]>([]);

const rootForChart = ref<OrgNode | null>(null);
const fullForest = ref<OrgNode[]>([]);
const mindmapData = computed<OrgNode | null>(() => nodesOnly(rootForChart.value));

const mode = ref<'mindmap' | 'list'>('mindmap');
const provinceNode = ref<OrgNode | null>(null);

const personDialogVisible = ref(false);
const activeUnit = ref<OrgNode | null>(null);

/** 从详情页点击下属时,把那个子节点也当作"下钻进入" */
function enterByChild(unit: OrgNode) {
  const local = findInForest(unit.id);
  if (local) enterList(local);
}

async function switchType(t: string) {
  if (treeType.value === t) return;
  treeType.value = t;
  mode.value = 'mindmap';
  provinceNode.value = null;
  await loadInitial();
}

async function loadTreeTypes() {
  try {
    const list = await fetchOrgTreeTypes();
    if (list?.length) types.value = list;
    if (!types.value.some(x => x.code === treeType.value)) {
      treeType.value = types.value[0]?.code || 'gov';
    }
  } catch { /* 后端没起来时静默,用内置默认 */ }
}

async function loadInitial() {
  fullForest.value = await fetchOrgTree(treeType.value);
  if (!fullForest.value.length) {
    rootForChart.value = null;
    breadcrumb.value = [];
    return;
  }
  const root = fullForest.value[0];
  rootForChart.value = root;
  breadcrumb.value = [{ id: root.id, name: root.name, icon: root.icon }];
}

function findInForest(id: number): OrgNode | null {
  const walk = (n: OrgNode): OrgNode | null => {
    if (n.id === id) return n;
    if (n.children) for (const c of n.children) {
      const r = walk(c); if (r) return r;
    }
    return null;
  };
  for (const r of fullForest.value) { const f = walk(r); if (f) return f; }
  return null;
}

/** 节点点击 — 一律下钻到节点"详情页":显示节点本身的全部信息 + 下属列表(如有)。
 *  MindMap 内部把"点击 +/- 标记 = 折叠"分离开,不会与下钻冲突。 */
function onSelectMindNode(node: any) {
  if (!node?.id) return;
  const local = findInForest(node.id);
  if (!local) return;
  enterList(local);
}

function enterList(node: OrgNode) {
  provinceNode.value = node;
  mode.value = 'list';
  breadcrumb.value.push({ id: node.id, name: node.name, icon: node.icon });
}

function exitList() {
  mode.value = 'mindmap';
  provinceNode.value = null;
  // 弹出面包屑末项(具体省份)
  if (breadcrumb.value.length > 1) breadcrumb.value.pop();
}

function jumpToBread(idx: number) {
  if (idx === breadcrumb.value.length - 1) return;
  breadcrumb.value = breadcrumb.value.slice(0, idx + 1);
  mode.value = 'mindmap';
  provinceNode.value = null;
  // 回到顶层根
  if (fullForest.value.length) {
    rootForChart.value = fullForest.value[0];
  }
}

function goBack() {
  if (mode.value === 'list') { exitList(); return; }
  if (breadcrumb.value.length > 1) {
    breadcrumb.value.pop();
  }
}

function openPersons(unit: OrgNode) {
  activeUnit.value = unit;
  personDialogVisible.value = true;
}

function gotoMap(adcode: string) {
  router.push({ path: '/', query: { goto: adcode } });
}

/* 实时同步 */
let _offUpdate: (() => void) | null = null;
onMounted(async () => {
  await loadTreeTypes();
  await loadInitial();
  _offUpdate = onDataUpdate(['org'], async () => {
    await loadTreeTypes();
    fullForest.value = await fetchOrgTree(treeType.value);
    // 回到根
    if (fullForest.value.length) rootForChart.value = fullForest.value[0];
    // 列表视图中:刷新 provinceNode
    if (mode.value === 'list' && provinceNode.value) {
      const f = findInForest(provinceNode.value.id);
      if (f) provinceNode.value = f; else exitList();
    }
    // 人员对话框中:刷新 activeUnit
    if (personDialogVisible.value && activeUnit.value) {
      const f = findInForest(activeUnit.value.id);
      if (f) activeUnit.value = f;
    }
  });
});
onBeforeUnmount(() => { _offUpdate?.(); });
</script>

<style scoped lang="scss">
.cs {
  height: 100%;
  display: flex; flex-direction: column;
  gap: 12px; padding: 12px 16px;
  min-height: 0;
}

.top-bar {
  flex-shrink: 0;
  display: flex; align-items: center; gap: 16px;
  padding: 10px 16px;
}
.seg { display: flex; gap: 6px; }
.seg-btn {
  padding: 8px 20px; cursor: pointer;
  background: rgba(0, 60, 120, .35); color: var(--c-text-soft); font-size: 13px;
  border: 1px solid var(--c-border); border-radius: 4px;
  letter-spacing: 1px;
  transition: all .2s;
  &:hover { background: rgba(0, 240, 255, .08); color: var(--c-primary-light);
    border-color: var(--c-primary-deep); }
  &.active {
    background: var(--c-primary);
    border-color: var(--c-primary); color: #fff;
    font-weight: 600;
  }
}
.path {
  display: flex; align-items: center; gap: 6px;
  flex: 1; min-width: 0; overflow: hidden;
  font-size: 12px;
  .p-label { color: var(--c-text-soft); flex-shrink: 0; }
  .p-crumb {
    padding: 4px 10px; border-radius: 6px; cursor: pointer;
    background: transparent; color: var(--c-text-soft);
    border: 1px solid var(--c-divider);
    white-space: nowrap; transition: all .15s;
    &:hover { background: var(--c-accent-soft); color: var(--c-text); }
    &.current { background: var(--c-primary-soft); color: var(--c-primary-deep);
      cursor: default; font-weight: 500;
      border-color: var(--c-primary-light); }
  }
  .sep { color: var(--c-text-dim); }
}

.stage {
  flex: 1; min-height: 0;
  padding: 0;
  position: relative; overflow: hidden;
}

:deep(.stage > .mindmap) { width: 100%; height: 100%; }

.empty-tip {
  position: absolute; inset: 0; display: flex; flex-direction: column;
  align-items: center; justify-content: center; color: var(--c-text-soft);
  font-size: 14px; .ico { font-size: 56px; opacity: .4; margin-bottom: 12px; }
}
</style>
