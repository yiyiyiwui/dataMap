<template>
  <div class="unit-list">
    <!-- 顶部标题条 -->
    <div class="title-bar">
      <span class="ico">{{ provinceNode.icon || '·' }}</span>
      <div class="title-meta">
        <div class="name">{{ provinceNode.name }}</div>
        <small v-if="provinceNode.title">{{ provinceNode.title }}</small>
      </div>
      <span class="spacer"></span>
      <el-button v-if="provinceNode.regionAdcode"
                 size="default" type="primary" plain
                 @click="$emit('goto-map', provinceNode.regionAdcode!)">
        📍 在地图中查看
      </el-button>
      <el-button size="default" plain @click="$emit('back')">
        ← 返回架构图
      </el-button>
    </div>

    <!-- 节点自身详情 -->
    <div class="node-detail">
      <div v-if="provinceNode.photo" class="d-photo">
        <img :src="provinceNode.photo" :alt="provinceNode.name" />
      </div>
      <div class="d-info">
        <div class="d-row" v-for="(val, key) in (provinceNode.extras || {})" :key="key">
          <span class="k">{{ key }}</span>
          <span class="v">{{ val || '—' }}</span>
        </div>
        <div class="d-row vert" v-if="provinceNode.description">
          <span class="k">简介</span>
          <span class="v desc">{{ provinceNode.description }}</span>
        </div>
        <div v-if="!Object.keys(provinceNode.extras || {}).length && !provinceNode.description"
             class="d-empty">该节点暂无更多信息</div>
      </div>
    </div>

    <!-- 容器节点才显示分类 + 数据表;普通节点只展示自身信息 -->
    <div class="groups" v-if="provinceNode.hasCategories">
      <div v-for="g in groups" :key="g.id"
           class="group" :class="{ collapsed: !isExpanded(g.id) }">
        <div class="g-head" @click="toggle(g.id)">
          <span class="chevron">▾</span>
          <span class="g-ico">📁</span>
          <span class="g-name">{{ g.name }}</span>
          <span class="g-count" v-if="g.units.length">{{ g.units.length }} 条</span>
          <small v-if="g.description">· {{ g.description }}</small>
        </div>
        <div v-if="isExpanded(g.id)" class="g-body">
          <el-table :data="g.units" size="default" empty-text="该分类下暂无数据"
                    :row-class-name="() => 'tall-row'">
            <el-table-column type="index" label="#" width="60" />
            <el-table-column v-for="f in dynamicFields(g)" :key="f"
                             :label="f" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">
                <span v-if="row.extras && row.extras[f]" class="cell-val">{{ row.extras[f] }}</span>
                <span v-else class="dim">—</span>
              </template>
            </el-table-column>
            <el-table-column label="关系" width="110">
              <template #default="{ row }">
                <el-button size="small" type="primary" link @click="$emit('show-persons', row)">
                  👥 {{ countPersons(row) || 0 }} 人
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <div v-if="!groups.length" class="empty">
        <div class="ico">📭</div>
        <div class="msg">「{{ provinceNode.name }}」还没有分类</div>
        <small>请在后台「组织架构」里给该节点添加分类</small>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import type { OrgNode } from '@/api/org';

const props = defineProps<{
  provinceNode: OrgNode;
  editable?: boolean;
}>();

defineEmits<{
  (e: 'back'): void;
  (e: 'show-persons', unit: OrgNode, fromEdit?: boolean): void;
  (e: 'show-detail', unit: OrgNode): void;
  (e: 'goto-map', adcode: string): void;
}>();

interface GroupVM {
  id: number; name: string; description?: string;
  units: OrgNode[];
  fields: { name: string; hidden?: boolean }[];
  node: OrgNode;
}

const groups = computed<GroupVM[]>(() => {
  const out: GroupVM[] = [];
  for (const g of (props.provinceNode.children || [])) {
    if (g.nodeType !== 'category') continue;
    out.push({
      id: g.id, name: g.name, description: g.description,
      units: g.children || [],
      fields: (g.fields || []).filter(f => !f.hidden && f.name),
      node: g
    });
  }
  return out;
});

function dynamicFields(g: GroupVM): string[] {
  if (g.fields && g.fields.length) return g.fields.map(f => f.name);
  const set: string[] = [];
  for (const u of g.units) {
    for (const k of Object.keys(u.extras || {})) {
      if (!set.includes(k)) set.push(k);
    }
  }
  return set;
}

function countPersons(unit: OrgNode): number {
  let c = 0;
  const walk = (n: OrgNode) => {
    if (n.children) for (const x of n.children) { c++; walk(x); }
  };
  walk(unit);
  return c;
}

/* ---- 折叠状态(默认展开第一个) ---- */
const expanded = ref<Set<number>>(new Set());
function toggle(id: number) {
  if (expanded.value.has(id)) expanded.value.delete(id);
  else expanded.value.add(id);
  expanded.value = new Set(expanded.value);
}
function isExpanded(id: number): boolean {
  return expanded.value.has(id);
}
watch(() => props.provinceNode?.id, () => { expanded.value = new Set(); });
watch(groups, (rows) => {
  if (!rows.length) return;
  if (expanded.value.size === 0) {
    expanded.value = new Set([rows[0].id]);
  }
}, { immediate: true });
</script>

<style scoped lang="scss">
.unit-list {
  padding: 20px 24px;
  height: 100%;
  overflow-y: auto;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

/* ===== 顶部标题条 ===== */
.title-bar {
  display: flex; align-items: center; gap: 14px;
  padding: 18px 22px; margin-bottom: 18px;
  background: linear-gradient(90deg, rgba(8, 50, 100, .65) 0%, rgba(8, 32, 64, .35) 100%);
  border: 1px solid rgba(56, 189, 248, .35);
  border-radius: 10px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, .3);
  .ico {
    font-size: 32px;
    width: 52px; height: 52px;
    display: flex; align-items: center; justify-content: center;
    background: rgba(56, 189, 248, .15); border-radius: 50%;
    border: 1px solid rgba(56, 189, 248, .4);
  }
  .title-meta {
    display: flex; flex-direction: column; gap: 2px;
    .name {
      font-size: 22px; color: #fff; font-weight: 600;
      letter-spacing: .5px;
    }
    small {
      color: #93c5fd; font-size: 12px;
      padding: 2px 10px;
      background: rgba(56, 189, 248, .1);
      border-radius: 10px; width: fit-content;
    }
  }
  .spacer { flex: 1; }
}

/* ===== 节点信息卡 ===== */
.node-detail {
  display: flex; gap: 22px;
  padding: 20px 22px; margin-bottom: 18px;
  background: linear-gradient(180deg, rgba(8, 32, 64, .85) 0%, rgba(8, 28, 56, .65) 100%);
  border: 1px solid rgba(56, 189, 248, .25);
  border-radius: 10px;
  box-shadow: 0 4px 18px rgba(0, 0, 0, .25);
  .d-photo {
    flex-shrink: 0;
    img {
      width: 160px; height: 160px; object-fit: cover;
      border-radius: 10px;
      border: 1px solid rgba(56, 189, 248, .35);
      box-shadow: 0 4px 20px rgba(0, 0, 0, .4);
    }
  }
  .d-info { flex: 1; display: flex; flex-direction: column; gap: 4px; }
  .d-row {
    display: flex; gap: 16px;
    padding: 10px 0;
    border-bottom: 1px dashed rgba(56, 189, 248, .15);
    font-size: 14px;
    &.vert { flex-direction: column; gap: 6px; }
    &:last-child { border-bottom: 0; }
    .k {
      color: #93c5fd; min-width: 110px; flex-shrink: 0;
      font-weight: 500; letter-spacing: .3px;
    }
    .v {
      color: #e6f3ff; flex: 1; word-break: break-all;
      &.desc { white-space: pre-wrap; line-height: 1.8; color: #cbd5e1; }
    }
  }
  .d-empty { color: var(--c-text-dim); font-size: 13px; padding: 12px 0; font-style: italic; }
}

/* ===== 分类列表 ===== */
.groups { display: flex; flex-direction: column; gap: 16px; }

.group {
  background: linear-gradient(180deg, rgba(8, 32, 64, .9) 0%, rgba(8, 28, 56, .7) 100%);
  border: 1px solid rgba(56, 189, 248, .25);
  border-radius: 10px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, .25);
  transition: border-color .15s ease;
  overflow: hidden;
  &:hover { border-color: rgba(56, 189, 248, .5); }
  &.collapsed .g-head { border-bottom-color: transparent; }
}

.g-head {
  display: flex; align-items: center; gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid rgba(56, 189, 248, .15);
  cursor: pointer;
  user-select: none;
  transition: background .15s ease;
  &:hover { background: rgba(56, 189, 248, .06); }
  .chevron {
    color: #38bdf8; font-size: 14px;
    transition: transform .2s ease;
    display: inline-block; width: 14px; text-align: center;
  }
  .g-ico { font-size: 20px; }
  .g-name {
    color: #f0f9ff; font-size: 16px; font-weight: 600;
    letter-spacing: .3px;
  }
  .g-count {
    color: #38bdf8; font-size: 12px;
    padding: 2px 10px;
    background: rgba(56, 189, 248, .15);
    border-radius: 10px;
    font-weight: 500;
  }
  small { color: var(--c-text-dim); font-size: 12px; }
}
.group.collapsed .chevron { transform: rotate(-90deg); }
.g-body { padding: 6px 16px 18px; }

/* ===== 空状态 ===== */
.empty {
  text-align: center;
  color: #cbd5e1;
  padding: 60px 20px;
  background: rgba(8, 32, 64, .5);
  border: 1px dashed rgba(56, 189, 248, .3);
  border-radius: 10px;
  .ico { font-size: 56px; opacity: .55; margin-bottom: 14px; }
  .msg { font-size: 15px; color: #e6f3ff; margin-bottom: 8px; }
  small { display: block; font-size: 12px; opacity: .75; }
}

/* ===== 表格深色覆盖 ===== */
.cell-val { color: #e6f3ff; font-weight: 500; }
.dim { color: var(--c-text-dim); font-style: italic; }

:deep(.el-table) {
  background: transparent !important;
  --el-table-border-color: rgba(56, 189, 248, .15);
  --el-table-tr-bg-color: transparent;
  --el-table-bg-color: transparent;
  --el-table-header-bg-color: rgba(56, 189, 248, .1);
  --el-table-row-hover-bg-color: rgba(56, 189, 248, .12);
  --el-fill-color-light: rgba(56, 189, 248, .12);
  --el-fill-color-lighter: rgba(56, 189, 248, .06);
  th.el-table__cell {
    color: #93c5fd !important;
    font-weight: 600 !important;
    letter-spacing: .3px;
    background-color: rgba(56, 189, 248, .1) !important;
    font-size: 13px;
  }
  td.el-table__cell {
    color: #e6f3ff !important;
    font-size: 14px;
  }
  tr:hover > td.el-table__cell {
    background-color: rgba(56, 189, 248, .12) !important;
    color: #fff !important;
  }
  .el-table__empty-text { color: var(--c-text-dim); }
  .el-table__fixed-right tr:hover > td.el-table__cell,
  .el-table__fixed tr:hover > td.el-table__cell {
    background-color: rgba(56, 189, 248, .12) !important;
  }
}

/* 让行更舒展 */
:deep(.tall-row td) {
  padding: 12px 0 !important;
  height: 48px !important;
}
</style>
