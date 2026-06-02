<template>
  <div class="dashboard">
    <el-row :gutter="16">
      <el-col :span="6" v-for="c in cards" :key="c.key">
        <div class="card">
          <div class="ico">{{ c.icon }}</div>
          <div class="meta">
            <div class="num">{{ c.value }}</div>
            <div class="label">{{ c.label }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px;">
      <el-col :span="12">
        <div class="card panel">
          <h3>快捷入口</h3>
          <div class="links">
            <router-link to="/admin/nodes">🗂️ 维护区域节点</router-link>
            <router-link to="/admin/org">🏛️ 维护组织架构</router-link>
            <router-link to="/admin/ranking">🏆 维护排行榜</router-link>
            <router-link to="/admin/history">📜 维护历史沿革</router-link>
          </div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="card panel">
          <h3>系统信息</h3>
          <ul class="info">
            <li><span>当前用户</span><b>{{ auth.user?.displayName || auth.user?.username || '—' }}</b></li>
            <li><span>角色</span><b>{{ auth.user?.role || '—' }}</b></li>
            <li><span>后端版本</span><b>Spring Boot 3 + JDK 21</b></li>
            <li><span>数据库</span><b>SQLite(./data/china_data.db)</b></li>
          </ul>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useAuthStore } from '@/stores/auth';
import { useTreeStore } from '@/stores/tree';
import { fetchCategories } from '@/api/ranking';
import { fetchOrgTree } from '@/api/org';

const auth = useAuthStore();
const tree = useTreeStore();

const cards = ref([
  { key: 'nodes',    icon: '🗂️', label: '区域节点',  value: '-' },
  { key: 'org',      icon: '🏛️', label: '组织节点',  value: '-' },
  { key: 'ranks',    icon: '🏆', label: '排行维度',  value: '-' },
  { key: 'history',  icon: '📜', label: '历史事件',  value: '0' }
]);

function countTree(roots: any[]): number {
  let c = 0;
  function walk(n: any) {
    c++;
    if (n.children) (Array.isArray(n.children) ? n.children : Object.values(n.children)).forEach(walk);
  }
  roots.forEach(walk);
  return c;
}

onMounted(async () => {
  await Promise.all([
    (async () => { await tree.refresh().catch(() => {}); cards.value[0].value = String(countTree(Object.values(tree.tree))); })(),
    (async () => {
      const [gov, person] = await Promise.all([fetchOrgTree('gov'), fetchOrgTree('person')]);
      cards.value[1].value = String(countTree(gov) + countTree(person));
    })(),
    (async () => { cards.value[2].value = String((await fetchCategories()).length); })()
  ]);
});
</script>

<style scoped lang="scss">
.dashboard { padding: 8px; }
.card {
  background: #082040;
  border-radius: 4px; padding: 20px 24px;
  border: 1px solid var(--c-border); backdrop-filter: blur(6px);
  box-shadow: var(--shadow-md);
  display: flex; align-items: center; gap: 16px;
  &.panel { display: block; }
}
.ico { font-size: 36px; }
.meta {
  .num { font-size: 28px; font-weight: 700; color: var(--c-primary); font-family: 'Consolas', monospace; }
  .label { font-size: 13px; color: var(--c-text-soft); margin-top: 4px; }
}
.panel h3 { font-size: 15px; color: var(--c-primary); margin-bottom: 14px;
  &::before { content: '▎'; color: var(--c-primary-light); margin-right: 4px; } }

.links { display: grid; grid-template-columns: 1fr 1fr; gap: 10px;
  a { padding: 10px 12px; background: rgba(0, 60, 120, .3); border: 1px solid #e9d5ff;
    border-radius: 4px; color: var(--c-primary); text-decoration: none; font-size: 13px;
    transition: all .2s; &:hover { background: #ede9fe; border-color: var(--c-primary-light); } }
}
.info { list-style: none; padding: 0; margin: 0;
  li { display: flex; justify-content: space-between; padding: 9px 4px;
    border-bottom: 1px dashed var(--c-divider); font-size: 13px;
    span { color: var(--c-text-soft); } b { color: var(--c-text); font-weight: 500; } }
}
</style>
