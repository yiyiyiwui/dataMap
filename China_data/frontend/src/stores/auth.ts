import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import { loginApi, meApi } from '@/api/auth';

export interface UserInfo { id: number; username: string; displayName?: string; role?: string; }

const TOKEN_KEY = 'china_data_token';

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '');
  const user  = ref<UserInfo | null>(null);

  const isLoggedIn = computed(() => !!token.value);

  function setToken(t: string) {
    token.value = t;
    if (t) localStorage.setItem(TOKEN_KEY, t);
    else   localStorage.removeItem(TOKEN_KEY);
  }

  async function login(username: string, password: string) {
    const r = await loginApi(username, password);
    setToken(r.token);
    user.value = r.user;
  }

  async function fetchMe() {
    if (!token.value) return null;
    try { user.value = await meApi(); return user.value; }
    catch { setToken(''); user.value = null; return null; }
  }

  function logout() {
    setToken('');
    user.value = null;
  }

  return { token, user, isLoggedIn, setToken, login, fetchMe, logout };
});
