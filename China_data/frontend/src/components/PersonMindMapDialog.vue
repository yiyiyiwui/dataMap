<template>
  <el-dialog
    v-model="visibleModel"
    :title="title"
    width="80%"
    :destroy-on-close="true"
    align-center
    class="person-dialog"
  >
    <div class="map-wrap">
      <MindMap
        v-if="treeData"
        :data="treeData"
        orient="TB"
        :collapsible="false"
        :initial-depth="-1"
        :show-title="true"
        @select="onSelect"
      />
      <div class="empty" v-else>
        <div class="ico">👤</div>
        <div>该单位暂无人员信息</div>
        <small>管理员可在后台"组织架构"中维护</small>
      </div>
    </div>

    <template #footer>
      <el-button @click="visibleModel = false">关闭</el-button>
    </template>
  </el-dialog>

  <PersonDetailDialog v-model="detailVisible" :node="detailNode" />
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import MindMap from './MindMap.vue';
import PersonDetailDialog from './PersonDetailDialog.vue';
import type { OrgNode } from '@/api/org';

const props = defineProps<{
  modelValue: boolean;
  unitNode: OrgNode | null;
}>();
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void }>();

const visibleModel = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v)
});

const title = computed(() =>
  props.unitNode ? `${props.unitNode.icon ?? '🏛️'} ${props.unitNode.name} · 人员关系` : '人员关系');

/** 树根:单位本身 + 它的人员 children */
const treeData = computed<OrgNode | null>(() => {
  if (!props.unitNode) return null;
  if (!props.unitNode.children || props.unitNode.children.length === 0) return null;
  return props.unitNode;
});

const detailVisible = ref(false);
const detailNode = ref<OrgNode | null>(null);

function onSelect(node: any) {
  // 点头像/节点 → 弹个人详情
  detailNode.value = node;
  detailVisible.value = true;
}
</script>

<style scoped lang="scss">
.map-wrap {
  position: relative;
  height: 70vh; min-height: 460px;
  background: rgba(0, 30, 80, .35);
  border: 1px solid var(--c-border);
  border-radius: 4px;
}
.empty {
  position: absolute; inset: 0; display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  color: var(--c-text-dim);
  .ico { font-size: 56px; margin-bottom: 12px; opacity: .55; }
  small { font-size: 12px; margin-top: 6px; opacity: .85; }
}
</style>
