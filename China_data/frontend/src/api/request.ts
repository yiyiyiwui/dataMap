import axios from 'axios';
import { ElMessage } from 'element-plus';
import { broadcastUpdate, moduleFromUrl } from '@/utils/broadcast';

const http = axios.create({
  baseURL: '/',
  timeout: 30_000
});

http.interceptors.request.use(cfg => {
  const t = localStorage.getItem('china_data_token');
  if (t) {
    cfg.headers = cfg.headers ?? {};
    (cfg.headers as any).Authorization = 'Bearer ' + t;
  }
  return cfg;
});

const WRITE_METHODS = new Set(['post', 'put', 'patch', 'delete']);

http.interceptors.response.use(
  resp => {
    // 后台写操作成功 → 广播,前台订阅页自动刷新
    try {
      const cfg = resp.config;
      const method = (cfg?.method || '').toLowerCase();
      const url = cfg?.url || '';
      if (WRITE_METHODS.has(method) && url.includes('/api/admin/')) {
        broadcastUpdate(moduleFromUrl(url));
      }
    } catch { /* 静默 */ }

    const { data } = resp;
    // 后端返回 { code, message, data } 或 直接对象
    if (data && typeof data === 'object' && 'code' in data && 'data' in data) {
      if (data.code === 0) return data.data;
      ElMessage.error(data.message || `请求失败 (${data.code})`);
      return Promise.reject(new Error(data.message || `code ${data.code}`));
    }
    return data;
  },
  err => {
    const status = err.response?.status;
    const msg = err.response?.data?.message || err.message;
    const silent = (err.config as any)?.silent === true;
    if (status === 401) {
      if (!silent) ElMessage.error('登录已过期,请重新登录');
      localStorage.removeItem('china_data_token');
      if (!location.pathname.startsWith('/admin/login')) {
        const redir = encodeURIComponent(location.pathname + location.search);
        location.href = '/admin/login?redirect=' + redir;
      }
    } else if (!silent) {
      ElMessage.error(msg || '网络异常');
    }
    return Promise.reject(err);
  }
);

export default http;
