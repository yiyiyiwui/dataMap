<template>
  <div class="person-mindmap">
    <MindMap
      v-if="treeData"
      :data="treeData"
      orient="TB"
      :collapsible="true"
      :initial-depth="-1"
      :show-title="true"
      @select="onSelect"
    />
    <div class="empty" v-else>
      <div class="ico">👤</div>
      <div>该单位暂无人员信息</div>
      <small>{{ editable ? '可点击"+ 添加子节点"添加局长/秘书长等' : '管理员可在后台维护' }}</small>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import MindMap from './MindMap.vue';
import type { OrgNode } from '@/api/org';

const props = defineProps<{
  unitNode: OrgNode | null;
  editable?: boolean;
}>();
const emit = defineEmits<{
  (e: 'select-person', node: OrgNode): void;
}>();

const treeData = computed<OrgNode | null>(() => {
  if (!props.unitNode) return null;
  if (!props.unitNode.children || props.unitNode.children.length === 0) return null;
  return props.unitNode;
});

function onSelect(node: any) { emit('select-person', node); }
</script>

<style scoped lang="scss">
.person-mindmap {
  position: relative;
  width: 100%; height: 100%;
  min-height: 380px;
}
.empty {
  position: absolute; inset: 0; display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  color: #5a87b8;
  .ico { font-size: 56px; margin-bottom: 12px; opacity: .55; }
  small { font-size: 12px; margin-top: 6px; opacity: .85; }
}
</style>
