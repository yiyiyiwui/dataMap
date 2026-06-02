<template>
  <div class="login-bg">
    <div class="card">
      <div class="brand">
        <span class="logo">🇨🇳</span>
        <div>
          <div class="title">全国信息查看平台</div>
          <div class="sub">管理后台</div>
        </div>
      </div>
      <el-form :model="form" @submit.prevent="onSubmit" label-width="0" class="form">
        <el-form-item>
          <el-input v-model="form.username" placeholder="用户名" size="large" :prefix-icon="UserIcon" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" placeholder="密码" type="password" show-password size="large" :prefix-icon="LockIcon" @keyup.enter="onSubmit" />
        </el-form-item>
        <el-button type="primary" size="large" class="btn" :loading="submitting" @click="onSubmit">登 录</el-button>
        <div class="hint">默认账号:admin / admin123</div>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { h, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const form = reactive({ username: '', password: '' });
const submitting = ref(false);

const UserIcon = () => h('span', { style: 'font-size:16px' }, '👤');
const LockIcon = () => h('span', { style: 'font-size:16px' }, '🔒');

async function onSubmit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码');
    return;
  }
  submitting.value = true;
  try {
    await auth.login(form.username, form.password);
    ElMessage.success('登录成功');
    const redir = (route.query.redirect as string) || '/admin/dashboard';
    router.replace(redir);
  } catch {
    /* request 拦截器已弹错 */
  } finally {
    submitting.value = false;
  }
}
</script>

<style scoped lang="scss">
.login-bg {
  width: 100%; height: 100vh; display: flex; align-items: center; justify-content: center;
  background:
    radial-gradient(ellipse at 20% 10%,  rgba(0, 240, 255, .15), transparent 70%),
    radial-gradient(ellipse at 80% 90%,  rgba(0, 240, 255, .15), transparent 70%),
    radial-gradient(ellipse 80% 60% at 50% 50%, rgba(8, 47, 73, .5), transparent 80%),
    linear-gradient(180deg, #082040 0%, #04122b 60%, #04122b 100%);
  position: relative;
  /* 网格背景 */
  &::before {
    content: ''; position: absolute; inset: 0; pointer-events: none;
    background-image:
      linear-gradient(rgba(0, 240, 255, .04) 1px, transparent 1px),
      linear-gradient(90deg, rgba(0, 240, 255, .04) 1px, transparent 1px);
    background-size: 50px 50px;
    mask-image: radial-gradient(ellipse at center, #000 30%, transparent 80%);
    -webkit-mask-image: radial-gradient(ellipse at center, #000 30%, transparent 80%);
  }
}
.card {
  width: 380px; padding: 40px 32px;
  background: rgba(8, 28, 60, .92);
  border: 1px solid var(--c-divider);
  border-radius: 14px;
  box-shadow: var(--shadow-lg);
  backdrop-filter: blur(14px);
  position: relative; z-index: 2;
}
.brand {
  display: flex; align-items: center; gap: 14px; margin-bottom: 28px;
  .logo { font-size: 42px; }
  .title {
    font-size: 18px; font-weight: 600; letter-spacing: 1px;
    color: var(--c-text);
  }
  .sub { font-size: 12px; color: var(--c-text-dim); margin-top: 2px; }
}
.form .btn {
  width: 100%; letter-spacing: 2px;
  background: var(--c-primary) !important;
  border-color: var(--c-primary) !important;
  color: #fff !important;
  font-weight: 600 !important;
}
.hint { color: var(--c-text-dim); font-size: 12px; text-align: center;
  margin-top: 16px; }
</style>
