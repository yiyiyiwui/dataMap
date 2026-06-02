<template>
  <el-container class="admin-shell" style="height:100vh;">
    <el-aside width="220px" class="aside">
      <div class="brand">
        <span class="logo">⚙</span>
        <div>
          <div class="t">管理后台</div>
          <div class="s">China Data Admin</div>
        </div>
      </div>
      <el-menu
        :default-active="route.path"
        router
        :unique-opened="true"
        background-color="transparent"
        text-color="#d4c4eb"
        active-text-color="#f0abfc">
        <el-menu-item index="/admin/dashboard"><el-icon><i class="ico">📊</i></el-icon><span>概览</span></el-menu-item>
        <el-menu-item index="/admin/nodes"><el-icon><i class="ico">🗂️</i></el-icon><span>区域节点</span></el-menu-item>
        <el-menu-item index="/admin/org"><el-icon><i class="ico">🏛️</i></el-icon><span>组织架构</span></el-menu-item>
        <el-menu-item index="/admin/ranking"><el-icon><i class="ico">🏆</i></el-icon><span>排行榜</span></el-menu-item>
        <el-menu-item index="/admin/history"><el-icon><i class="ico">📜</i></el-icon><span>历史沿革</span></el-menu-item>
      </el-menu>
      <div class="user-bar">
        <span>{{ auth.user?.displayName || auth.user?.username || '管理员' }}</span>
        <el-button link type="primary" @click="onLogout">注销</el-button>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="title">{{ route.meta.title || '管理后台' }}</div>
        <div class="actions">
          <a href="/" target="_blank">↗ 前台首页</a>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

onMounted(async () => { await auth.fetchMe(); });

function onLogout() {
  auth.logout();
  router.replace('/admin/login');
}
</script>

<style scoped lang="scss">
.admin-shell {
  background: var(--c-bg);
  color: var(--c-text);
}
.aside {
  background: #082040;
  border-right: 1px solid var(--c-border);
  color: var(--c-text); display: flex; flex-direction: column;
}

.brand {
  display: flex; align-items: center; gap: 12px;
  padding: 18px 18px;
  background: #0a2a55;
  border-bottom: 1px solid var(--c-border);
  .logo { font-size: 26px; color: var(--c-primary); }
  .t {
    font-size: 15px; font-weight: 600; letter-spacing: 1px;
    color: #fff;
  }
  .s { font-size: 11px; color: var(--c-text-soft); }
}

:deep(.el-menu) {
  border-right: 0; flex: 1;
  background: transparent !important;
}
:deep(.el-menu-item) {
  color: var(--c-text-soft) !important;
  height: 46px; line-height: 46px;
  &:hover { background: rgba(0, 240, 255, .05) !important;
    color: var(--c-primary) !important; }
  &.is-active {
    background: linear-gradient(90deg, rgba(0, 240, 255, .1), transparent) !important;
    border-right: 2px solid var(--c-primary);
    color: var(--c-primary) !important;
    box-shadow: inset 0 0 16px rgba(0, 240, 255, .08);
    text-shadow: 0 0 8px var(--c-primary-glow);
  }
  .ico { font-style: normal; font-size: 16px; margin-right: 6px; }
}

.user-bar {
  border-top: 1px solid var(--c-divider);
  padding: 12px 16px; display: flex; justify-content: space-between; align-items: center;
  font-size: 13px; color: var(--c-text-soft);
}

.header {
  background: #082040;
  border-bottom: 1px solid var(--c-border);
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 24px; height: 56px;
  .title {
    font-size: 17px; font-weight: 600; color: var(--c-primary);
    letter-spacing: 2px;
  }
  .actions a { color: var(--c-primary-light); text-decoration: none; font-size: 13px;
    &:hover { text-decoration: underline; color: var(--c-primary); } }
}

.main { padding: 18px 24px; }
</style>
