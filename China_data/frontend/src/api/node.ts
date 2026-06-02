import http from './request';

export interface NodeDTO {
  adcode: string;
  parentAdcode?: string;
  name: string;
  level: number;
  lng?: string;
  lat?: string;
  info?: Record<string, any>;
  categories?: Record<string, Array<Record<string, any>>>;
  photos?: Array<Record<string, any>>;
  sortOrder?: number;
  children?: Record<string, NodeDTO>;
}

const _geoCache: Record<string, any> = {};

export async function fetchTree(): Promise<Record<string, NodeDTO>> {
  return await http.get('/api/tree');
}

export async function fetchNode(adcode: string): Promise<NodeDTO> {
  return await http.get('/api/node/' + encodeURIComponent(adcode));
}

export async function fetchGeoJson(adcode: string): Promise<any> {
  if (_geoCache[adcode]) return _geoCache[adcode];
  const r = await http.get('/api/geo/' + encodeURIComponent(adcode), {
    responseType: 'text' as any,
    // 末级节点拉不到 GeoJSON 是正常情况(村/镇/自定义节点),不要弹 toast
    silent: true
  } as any);
  const j = typeof r === 'string' ? JSON.parse(r) : r;
  _geoCache[adcode] = j;
  return j;
}

export async function createNode(payload: Partial<NodeDTO>): Promise<any> {
  return await http.post('/api/admin/node', payload);
}

export async function updateNode(adcode: string, payload: Partial<NodeDTO>): Promise<any> {
  return await http.put('/api/admin/node/' + encodeURIComponent(adcode), payload);
}

export async function deleteNode(adcode: string): Promise<any> {
  return await http.delete('/api/admin/node/' + encodeURIComponent(adcode));
}

export async function uploadPhoto(file: File): Promise<any> {
  const fd = new FormData();
  fd.append('file', file, file.name);
  return await http.post('/api/admin/photo', fd);
}

export async function deletePhoto(filename: string): Promise<any> {
  return await http.delete('/api/admin/photo/' + encodeURIComponent(filename));
}

export const LEVEL_NAMES = ['国', '省', '市', '区/县', '村/镇', '子项', '子项', '子项'];
