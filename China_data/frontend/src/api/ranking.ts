import http from './request';

export interface RankingCategory {
  id: number;
  code: string;
  name: string;
  icon?: string;
  description?: string;
  sortOrder?: number;
}

export interface RankingItem {
  id?: number;
  categoryId: number;
  regionAdcode?: string;
  rankNo?: number;
  name: string;
  score?: number;
  unit?: string;
  description?: string;
  linkAdcode?: string;
  sortOrder?: number;
}

export async function fetchCategories(): Promise<RankingCategory[]> {
  return await http.get('/api/ranking/categories');
}

export async function fetchItems(categoryCode: string, region?: string): Promise<RankingItem[]> {
  return await http.get('/api/ranking/items', { params: { categoryCode, region } });
}

export async function saveCategory(c: Partial<RankingCategory>): Promise<any> {
  return await http.post('/api/admin/ranking/category', c);
}

export async function deleteCategory(id: number): Promise<any> {
  return await http.delete('/api/admin/ranking/category/' + id);
}

export async function saveItem(it: Partial<RankingItem>): Promise<any> {
  return await http.post('/api/admin/ranking/item', it);
}

export async function deleteItem(id: number): Promise<any> {
  return await http.delete('/api/admin/ranking/item/' + id);
}
