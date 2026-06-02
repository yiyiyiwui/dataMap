<template>
  <div class="org-tree-view">
    <el-tree
      v-if="treeData.length"
      :data="treeData"
      node-key="id"
      :props="{ label: 'name', children: 'children' }"
      :expand-on-click-node="false"
      :default-expanded-keys="defaultExpanded"
      :draggable="draggable"
      :allow-drop="allowDrop"
      :allow-drag="() => true"
      @node-drop="onNodeDrop"
      @node-click="onNodeClick"
      highlight-current
    >
      <template #default="{ data }">
        <span class="row">
          <span class="ico">{{ data.icon || iconFor(data) }}</span>
          <span class="name">{{ data.name }}</span>
          <span class="title" v-if="data.title">({{ data.title }})</span>
          <span class="badge" v-if="data.children?.length">
            {{ data.children.length }}
          </span>
        </span>
      </template>
    </el-tree>
    <div v-else class="empty">
      <slot name="empty">
        <div class="ico">🌳</div>
        <div>暂无数据</div>
      </slot>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { OrgNode } from '@/api/org';

const props = withDefaults(defineProps<{
  /** 顶层节点列表 */
  data: OrgNode[];
  /** 后台模式才支持拖拽 */
  draggable?: boolean;
  /** 是否默认展开根 */
  defaultExpandRoot?: boolean;
}>(), {
  draggable: false,
  defaultExpandRoot: true
});

const emit = defineEmits<{
  /** 点击节点行 — 父组件处理"下钻进入" */
  (e: 'select', node: OrgNode): void;
  /** 拖拽改父 */
  (e: 'reorder', payload: { nodeId: number; newParentId: number | null }): void;
}>();

const treeData = computed<OrgNode[]>(() => props.data || []);

const defaultExpanded = computed<number[]>(() =>
  props.defaultExpandRoot ? treeData.value.map(n => n.id) : []);

function iconFor(n: OrgNode): string {
  if (n.photo) return '';                // photo 在 DOM 里没用,这里用 emoji 兜底
  if (n.nodeType === 'entity') return '·';
  return '📁';
}

function onNodeClick(data: OrgNode) {
  emit('select', data);
}

function allowDrop(_dragNode: any, _dropNode: any, type: 'prev' | 'inner' | 'next') {
  return type === 'inner';
}

function onNodeDrop(dragNode: any, dropNode: any, dropType: 'before' | 'after' | 'inner') {
  if (dropType !== 'inner') return;
  const movedId = dragNode.data?.id;
  const newParentId = dropNode.data?.id;
  if (!movedId || !newParentId || movedId === newParentId) return;
  emit('reorder', { nodeId: movedId, newParentId });
}
</script>

<style scoped lang="scss">
.org-tree-view {
  width: 100%; height: 100%;
  overflow: auto;
  padding: 12px;
}

:deep(.el-tree) {
  background: transparent !important;
  color: var(--c-text);
  font-size: 14px;
}
:deep(.el-tree-node__content) {
  height: 40px !important;
  border-radius: 4px;
  margin: 2px 0;
  &:hover { background: rgba(0, 200, 255, .08) !important; }
}
:deep(.el-tree--highlight-current .el-tree-node.is-current > .el-tree-node__content) {
  background: rgba(0, 240, 255, .18) !important;
}
:deep(.el-tree-node__expand-icon) {
  /* 把展开三角变大一点,做成 +/- 视觉 */
  color: var(--c-primary);
  font-size: 18px;
  padding: 8px;
  transform-origin: center;
  &::before {
    content: '+';
    font-weight: 700;
    font-family: 'Consolas', monospace;
  }
  &.expanded::before { content: '−'; }
  /* 隐藏默认箭头 svg */
  svg { display: none; }
  &.is-leaf::before { content: ''; }
}

.row {
  display: inline-flex; align-items: center; gap: 8px;
  flex: 1; min-width: 0;
  .ico { font-size: 18px; flex-shrink: 0; }
  .name { color: #fff; font-weight: 500; }
  .title { color: var(--c-text-soft); font-size: 12px; }
  .badge {
    margin-left: auto; padding: 0 8px;
    background: rgba(0, 200, 255, .15);
    color: var(--c-primary);
    border-radius: 10px;
    font-size: 11px; line-height: 18px;
    font-family: 'Consolas', monospace;
  }
}

.empty {
  display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  padding: 60px 20px; color: var(--c-text-dim);
  .ico { font-size: 48px; opacity: .5; margin-bottom: 10px; }
}
</style>
