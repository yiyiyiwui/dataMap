import http from './request';

export interface FieldDef {
  name: string;
  hidden?: boolean;
}

export interface OrgNode {
  id: number;
  treeType: string;
  parentId?: number | null;
  name: string;
  title?: string;
  description?: string;
  /** node = 普通树节点;category = 容器节点下的分类;data = 分类里的数据行 */
  nodeType?: 'node' | 'category' | 'data' | string;
  photo?: string;
  /** true = 该节点是容器节点,它的子是 category */
  hasCategories?: boolean;
  /** data 行的字段 KV(key 必须匹配 category.fields[].name) */
  extras?: Record<string, string>;
  /** category 节点专用:字段定义 */
  fields?: FieldDef[];
  sortOrder?: number;
  children?: OrgNode[];

  /* --- 兼容老组件读取的字段,新模型已不会写入 --- */
  icon?: string;
  regionAdcode?: string;
  linkUrl?: string;
  birthDate?: string;
  phone?: string;
  email?: string;
}

/* ============ 架构类型(可自定义增减) ============ */
export interface OrgTreeType {
  code: string;
  name: string;
  icon?: string;
  description?: string;
  sortOrder?: number;
}

export async function fetchOrgTreeTypes(): Promise<OrgTreeType[]> {
  return await http.get('/api/org/trees');
}

export async function saveOrgTreeType(t: OrgTreeType): Promise<OrgTreeType> {
  return await http.post('/api/admin/org/tree', t);
}

export async function deleteOrgTreeType(code: string): Promise<any> {
  return await http.delete('/api/admin/org/tree/' + encodeURIComponent(code));
}

export async function fetchOrgTree(type: string): Promise<OrgNode[]> {
  return await http.get('/api/org/tree', { params: { type } });
}

export async function fetchOrgSubtree(rootId: number): Promise<OrgNode> {
  return await http.get('/api/org/tree', { params: { rootId } });
}

export async function fetchOrgNode(id: number): Promise<OrgNode> {
  return await http.get('/api/org/node/' + id);
}

export async function createOrgNode(node: Partial<OrgNode>): Promise<any> {
  return await http.post('/api/admin/org/node', node);
}

export async function updateOrgNode(id: number, node: Partial<OrgNode>): Promise<any> {
  return await http.put('/api/admin/org/node/' + id, node);
}

export async function deleteOrgNode(id: number): Promise<any> {
  return await http.delete('/api/admin/org/node/' + id);
}

/** 过滤掉 category / data 节点 — 只保留"普通节点"用于思维导图展示 */
export function nodesOnly(n: OrgNode | null): OrgNode | null {
  if (!n) return null;
  if (n.nodeType === 'category' || n.nodeType === 'data') return null;
  const kids = (n.children || [])
    .map(c => nodesOnly(c))
    .filter((c): c is OrgNode => c !== null);
  return { ...n, children: kids };
}
