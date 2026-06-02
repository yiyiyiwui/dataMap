<template>
  <div class="person-tree" v-if="rootNode && hasChildren">
    <!-- el-tree 自带 +/- 展开图标控制,点击节点行触发自定义槽里的点击 -->
    <el-tree
      :data="treeData"
      node-key="id"
      :props="{ label: 'name', children: 'children' }"
      :default-expanded-keys="defaultExpanded"
      :expand-on-click-node="false"
      :draggable="editable"
      :allow-drop="allowDrop"
      :allow-drag="allowDrag"
      @node-drop="onNodeDrop"
      highlight-current
    >
      <template #default="{ data }">
        <div class="row">
          <!-- 头像(点击 → 弹详情) -->
          <div class="avatar" @click.stop="$emit('show-detail', data)">
            <img v-if="data.photo" :src="data.photo" alt="" />
            <span v-else class="emoji">{{ data.icon || '👤' }}</span>
          </div>
          <!-- 姓名 + (职位)(也可点击 → 弹详情) -->
          <div class="meta" @click.stop="$emit('show-detail', data)">
            <span class="name">{{ data.name }}</span>
            <span class="title" v-if="data.title">({{ data.title }})</span>
          </div>
          <!-- 后台模式:编辑/添加子项/删除 -->
          <div class="ops" v-if="editable">
            <el-button link size="small" type="primary"
                       @click.stop="$emit('edit', data)">编辑</el-button>
            <el-button link size="small" type="primary"
                       @click.stop="$emit('add-child', data)">+ 子项</el-button>
            <el-button link size="small" type="danger"
                       @click.stop="$emit('delete', data)">删</el-button>
          </div>
        </div>
      </template>
    </el-tree>
  </div>
  <div v-else class="empty">
    <div class="ico">👤</div>
    <div>该单位暂无人员信息</div>
    <small v-if="editable">可在右侧 + 添加人员</small>
    <small v-else>管理员可在后台维护</small>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { OrgNode } from '@/api/org';

const props = defineProps<{
  /** 单位节点(包含 children 人员树) */
  rootNode: OrgNode | null;
  /** 后台模式:展示编辑/添加/删除按钮 */
  editable?: boolean;
}>();

const emit = defineEmits<{
  (e: 'show-detail', node: OrgNode): void;
  (e: 'edit', node: OrgNode): void;
  (e: 'add-child', node: OrgNode): void;
  (e: 'delete', node: OrgNode): void;
  /** 拖拽改父:把 node.id 移到 parentId 下 */
  (e: 'reorder', payload: { nodeId: number; newParentId: number | null }): void;
}>();

/** 允许拖任何节点 */
function allowDrag() { return true; }

/**
 * 允许放置位置:
 * - inner: 当作子节点(允许)
 * - prev / next: 同级排序(暂不支持,改父更直观)
 */
function allowDrop(_draggingNode: any, _dropNode: any, type: 'prev' | 'inner' | 'next') {
  return type === 'inner';
}

function onNodeDrop(dragNode: any, dropNode: any, dropType: 'before' | 'after' | 'inner') {
  if (dropType !== 'inner') return;
  const movedId = dragNode.data?.id;
  const newParentId = dropNode.data?.id;
  if (!movedId || !newParentId || movedId === newParentId) return;
  emit('reorder', { nodeId: movedId, newParentId });
}

const hasChildren = computed(() =>
  !!props.rootNode?.children && props.rootNode.children.length > 0);

/** 把单位的 children 作为 el-tree 的顶层数据;不显示单位本身 */
const treeData = computed<OrgNode[]>(() => props.rootNode?.children || []);

/** 默认展开第一层(头目级,例如厅长) */
const defaultExpanded = computed<number[]>(() =>
  (treeData.value || []).map(n => n.id));
</script>

<style scoped lang="scss">
.person-tree {
  width: 100%; height: 100%;
  overflow: auto;
  padding: 12px 16px;
}

:deep(.el-tree) {
  background: transparent !important;
  color: var(--c-text);
}
:deep(.el-tree-node__content) {
  height: auto !important;
  padding: 6px 0;
  &:hover { background: rgba(0, 200, 255, .08) !important; }
}
:deep(.el-tree-node__expand-icon) {
  color: var(--c-primary);
  font-size: 16px;
  padding: 8px;
  &:hover { color: var(--c-primary-light); }
  &.is-leaf { color: transparent; }
}

.row {
  display: flex; align-items: center; gap: 12px;
  flex: 1; min-width: 0;
  padding: 4px 8px;
  border-radius: 4px;
  transition: background .15s;
}

.avatar {
  width: 36px; height: 36px; flex-shrink: 0;
  border-radius: 50%;
  overflow: hidden;
  border: 1px solid var(--c-border);
  background: rgba(0, 200, 255, .12);
  display: flex; align-items: center; justify-content: center;
  cursor: pointer;
  transition: all .15s;
  &:hover {
    border-color: var(--c-primary);
    box-shadow: 0 0 12px var(--c-primary-glow);
    transform: scale(1.08);
  }
  img { width: 100%; height: 100%; object-fit: cover; }
  .emoji { font-size: 20px; }
}

.meta {
  flex: 1; min-width: 0; cursor: pointer;
  display: flex; align-items: baseline; gap: 6px;
  .name { color: #fff; font-size: 14px; font-weight: 500; }
  .title { color: var(--c-text-soft); font-size: 12px; }
  &:hover .name { color: var(--c-primary); }
}

.ops {
  display: flex; gap: 4px; flex-shrink: 0;
}

.empty {
  width: 100%; height: 100%; min-height: 360px;
  display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  color: var(--c-text-dim);
  .ico { font-size: 56px; margin-bottom: 12px; opacity: .55; }
  small { font-size: 12px; margin-top: 6px; opacity: .85; }
}
</style>
