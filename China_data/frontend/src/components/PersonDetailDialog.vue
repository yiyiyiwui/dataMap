<template>
  <el-dialog
    v-model="visibleModel"
    width="640px"
    :destroy-on-close="true"
    :show-close="true"
    align-center
    class="person-detail-dialog"
  >
    <template #header>
      <span class="dlg-title">个人详情</span>
    </template>

    <div class="body" v-if="node">
      <!-- 左:头像 -->
      <div class="left">
        <div class="avatar-wrap">
          <img v-if="node.photo" :src="node.photo" alt="avatar" />
          <span v-else class="emoji">{{ node.icon || '👤' }}</span>
        </div>
        <div class="left-name">{{ node.name }}</div>
        <div class="left-title" v-if="node.title">{{ node.title }}</div>
      </div>

      <!-- 右:详细信息 -->
      <div class="right">
        <div class="kv">
          <span class="k">姓名</span>
          <span class="v">{{ node.name || '—' }}</span>
        </div>
        <div class="kv" v-if="node.title">
          <span class="k">职位</span>
          <span class="v">{{ node.title }}</span>
        </div>
        <div class="kv">
          <span class="k">出生年月</span>
          <span class="v">{{ node.birthDate || '—' }}</span>
        </div>
        <div class="kv">
          <span class="k">联系方式</span>
          <span class="v">{{ node.phone || '—' }}</span>
        </div>
        <div class="kv">
          <span class="k">邮箱</span>
          <span class="v">
            <a v-if="node.email" :href="`mailto:${node.email}`">{{ node.email }}</a>
            <span v-else>—</span>
          </span>
        </div>
        <div class="kv" v-if="node.linkUrl">
          <span class="k">外部链接</span>
          <span class="v">
            <a :href="node.linkUrl" target="_blank" rel="noopener">{{ node.linkUrl }}</a>
          </span>
        </div>
        <!-- 自定义字段 -->
        <div class="kv" v-for="(val, key) in (node.extras || {})" :key="key">
          <span class="k">{{ key }}</span>
          <span class="v">{{ val || '—' }}</span>
        </div>
        <div class="kv vert" v-if="node.description">
          <span class="k">简介</span>
          <span class="v desc">{{ node.description }}</span>
        </div>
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
  color: #fff; font-size: 16px; font-weight: 600; letter-spacing: 2px;
}

.body {
  display: grid; grid-template-columns: 200px 1fr;
  gap: 24px; padding: 10px 6px;
}

.left {
  display: flex; flex-direction: column; align-items: center;
  padding: 16px 8px; gap: 10px;
  background: rgba(0, 60, 120, .25);
  border: 1px solid var(--c-border);
  border-radius: 6px;
  .avatar-wrap {
    width: 140px; height: 140px; border-radius: 50%;
    overflow: hidden;
    border: 2px solid var(--c-primary);
    box-shadow: 0 0 24px var(--c-primary-glow);
    background: rgba(0, 200, 255, .12);
    display: flex; align-items: center; justify-content: center;
    img { width: 100%; height: 100%; object-fit: cover; }
    .emoji { font-size: 72px; }
  }
  .left-name {
    color: #fff; font-size: 16px; font-weight: 600;
    margin-top: 6px; letter-spacing: 1px;
  }
  .left-title {
    color: var(--c-primary); font-size: 12px;
    padding: 2px 10px;
    background: rgba(0, 200, 255, .12);
    border: 1px solid var(--c-border);
    border-radius: 10px;
  }
}

.right {
  display: flex; flex-direction: column; gap: 4px;
}
.kv {
  display: flex; padding: 10px 8px;
  border-bottom: 1px dashed var(--c-divider);
  font-size: 13px;
  gap: 12px;
  &.vert { flex-direction: column; gap: 6px; }
  .k {
    color: var(--c-text-soft); flex-shrink: 0;
    min-width: 80px;
  }
  .v {
    color: #fff; flex: 1; word-break: break-all;
    &.desc { line-height: 1.7; white-space: pre-wrap; }
    a { color: var(--c-primary); text-decoration: none;
      &:hover { text-decoration: underline; color: var(--c-primary-light); } }
  }
}
.kv:last-child { border-bottom: 0; }
</style>
