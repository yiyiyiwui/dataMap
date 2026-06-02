<template>
  <el-dialog
    v-model="visibleModel"
    width="640px"
    :destroy-on-close="true"
    align-center
    class="unit-detail-dialog"
  >
    <template #header>
      <span class="dlg-title">
        {{ node?.icon || '🏛️' }} {{ node?.name || '单位详情' }}
      </span>
    </template>

    <div class="body" v-if="node">
      <div v-if="node.photo" class="photo-wrap">
        <img :src="node.photo" :alt="node.name" />
      </div>
      <div class="row"><span class="k">名称</span><span class="v">{{ node.name }}</span></div>
      <div class="row" v-if="node.title"><span class="k">标签</span><span class="v">{{ node.title }}</span></div>
      <!-- 自定义字段 -->
      <div class="row" v-for="(val, key) in (node.extras || {})" :key="key">
        <span class="k">{{ key }}</span>
        <span class="v">{{ val || '—' }}</span>
      </div>
      <div class="row vert" v-if="node.description">
        <span class="k">简介</span>
        <span class="v desc">{{ node.description }}</span>
      </div>
    </div>

    <template #footer>
      <el-button @click="visibleModel = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { OrgNode } from '@/api/org';

const props = defineProps<{
  modelValue: boolean;
  node: OrgNode | null;
}>();
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void }>();

const visibleModel = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v)
});
</script>

<style scoped lang="scss">
.dlg-title {
  color: #fff; font-size: 16px; font-weight: 600; letter-spacing: 1px;
}

.body { padding: 8px 4px; display: flex; flex-direction: column; }
.photo-wrap {
  display: flex; justify-content: center; padding: 8px 0 14px;
  img {
    width: 120px; height: 120px; border-radius: 8px; object-fit: cover;
    border: 1px solid var(--c-border);
    box-shadow: 0 4px 16px rgba(0, 0, 0, .35);
  }
}
.row {
  display: flex; padding: 10px 8px;
  border-bottom: 1px dashed var(--c-divider);
  font-size: 13px; gap: 12px;
  &.vert { flex-direction: column; gap: 6px; }
  &:last-child { border-bottom: 0; }
  .k { color: var(--c-text-soft); flex-shrink: 0; min-width: 100px; }
  .v {
    color: #fff; flex: 1; word-break: break-all;
    &.desc { line-height: 1.7; white-space: pre-wrap; color: var(--c-text); }
    a { color: var(--c-primary); text-decoration: none;
      &:hover { text-decoration: underline; color: var(--c-primary-light); } }
  }
}
</style>
