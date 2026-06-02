<template>
  <div class="hist">
    <div class="glass-panel card">
      <div class="ico">📜</div>
      <h2>历史沿革</h2>
      <p class="hint">该模块正在建设中,敬请期待。</p>
      <ul class="plan">
        <li>📌 朝代年表(秦汉至明清的政区演变)</li>
        <li>📌 行政区划变更(撤县设市、行政区合并)</li>
        <li>📌 重大历史事件时间线</li>
        <li>📌 与节点关联:点击某区域,查看其历史沿革</li>
      </ul>
      <p class="status">
        <span class="dot" /> 数据模型已就绪 ·
        <span class="dot dim" /> 前端页面规划中 ·
        <span class="dot dim" /> 内容采集进行中
      </p>
    </div>
  </div>
</template>

<script setup lang="ts"></script>

<style scoped lang="scss">
.hist {
  height: 100%; display: flex; align-items: center; justify-content: center;
  padding: 16px;
}
.card {
  width: 640px; max-width: 92vw; padding: 56px 48px;
  text-align: center;
  .ico { font-size: 80px; margin-bottom: 16px;
    filter: drop-shadow(0 8px 24px rgba(139,92,246,.25)); }
  h2 {
    font-size: 28px; letter-spacing: 8px; font-weight: 700; margin-bottom: 12px;
    background: linear-gradient(120deg, var(--c-primary-deep), var(--c-accent));
    -webkit-background-clip: text; background-clip: text; color: transparent;
  }
  .hint { color: var(--c-text-soft); font-size: 14px; letter-spacing: 2px; margin-bottom: 28px; }
  .plan { list-style: none; padding: 0; margin: 0 auto 28px; text-align: left; max-width: 460px;
    li { padding: 10px 14px; margin: 6px 0; font-size: 13px; color: var(--c-text);
      background: var(--c-primary-soft); border: 1px solid var(--c-border);
      border-radius: 6px; letter-spacing: 1px;
    }
  }
  .status {
    font-size: 12px; color: var(--c-text-soft); letter-spacing: 1px;
    .dot {
      display: inline-block; width: 8px; height: 8px; border-radius: 50%;
      margin-right: 4px; background: var(--c-primary);
      box-shadow: 0 0 6px var(--c-primary-glow);
      &.dim { background: var(--c-text-dim); box-shadow: none; }
    }
  }
}
</style>
