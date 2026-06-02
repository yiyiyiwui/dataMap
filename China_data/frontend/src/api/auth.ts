import http from './request';
import type { UserInfo } from '@/stores/auth';

export interface LoginResp { token: string; user: UserInfo; }

export async function loginApi(username: string, password: string): Promise<LoginResp> {
  return await http.post('/api/auth/login', { username, password });
}

export async function meApi(): Promise<UserInfo> {
  return await http.get('/api/auth/me');
}
