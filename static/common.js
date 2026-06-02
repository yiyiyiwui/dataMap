/* ============================================================
   common.js — 数据/照片/地理数据 客户端
   后端：Flask + SQLite，照片走 /msg/，GeoJSON 走 /api/geo/
   ============================================================ */

const LEVEL_NAMES = ['国', '省', '市', '区/县', '村/镇', '子项', '子项', '子项', '子项'];
const LEVEL_CHILD_LABELS = ['省', '市', '区/县', '村/镇', '', '', '', '', ''];

const _state = {
  DATA: null,    // { '100000': root }
};

/* ----------------- 数据加载（树） ----------------- */
async function loadDataAsync() {
  const r = await fetch('/api/tree', { cache: 'no-store' });
  if (!r.ok) throw new Error('加载数据失败');
  _state.DATA = await r.json();
  return _state.DATA;
}

function loadData() {
  // 同步返回缓存（调用前必须先 await loadDataAsync 一次）
  return _state.DATA || {};
}

/* ----------------- 节点 CRUD ----------------- */
async function saveNode(payload) {
  // 带 _origAdcode → 更新（用 _origAdcode 定位旧记录，payload.adcode 可以是新值）
  // 不带 _origAdcode → 新建
  const isUpdate = !!payload._origAdcode;
  const url = isUpdate
    ? '/api/node/' + encodeURIComponent(payload._origAdcode)
    : '/api/node';
  const r = await fetch(url, {
    method: isUpdate ? 'PUT' : 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  const j = await r.json();
  if (!r.ok) throw new Error(j.error || '保存失败');
  return j;
}

async function deleteNode(adcode) {
  const r = await fetch('/api/node/' + encodeURIComponent(adcode), { method: 'DELETE' });
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(j.error || '删除失败');
  return j;
}

/* ----------------- GeoJSON ----------------- */
const _geoCache = {};
async function loadGeoJson(adcode) {
  if (_geoCache[adcode]) return _geoCache[adcode];
  const r = await fetch('/api/geo/' + encodeURIComponent(adcode));
  if (!r.ok) throw new Error('GeoJSON 加载失败: ' + adcode);
  const j = await r.json();
  _geoCache[adcode] = j;
  return j;
}

/* ----------------- 树/路径 工具 ----------------- */
function getNodeByPath(data, path) {
  if (!path.length) return null;
  let node = data[path[0]];
  for (let i = 1; i < path.length && node; i++) {
    node = node.children && node.children[path[i]];
  }
  return node;
}

function findUserNodeByAdcode(data, adcode) {
  const root = data['100000']; if (!root) return null;
  function walk(n) {
    if (String(n.adcode) === String(adcode)) return n;
    if (n.children) for (const k in n.children) {
      const r = walk(n.children[k]); if (r) return r;
    }
    return null;
  }
  return walk(root);
}

/* ----------------- 照片 ----------------- */
async function uploadPhoto(file) {
  const fd = new FormData();
  fd.append('file', file, file.name);
  const r = await fetch('/api/photo', { method: 'POST', body: fd });
  const j = await r.json();
  if (!r.ok) throw new Error(j.error || '上传失败');
  // 返回引用对象（保存到节点）
  return {
    filename: j.filename,
    name: j.original_name,
    size: j.size,
    type: j.mime,
    storage: 'fs'
  };
}

function photoUrl(ref) {
  if (!ref) return '';
  const fn = (typeof ref === 'string') ? ref : (ref.filename || ref.id || '');
  return fn ? '/msg/' + encodeURIComponent(fn) : '';
}

async function deletePhotoFile(ref) {
  const fn = (typeof ref === 'string') ? ref : (ref && ref.filename);
  if (!fn) return;
  await fetch('/api/photo/' + encodeURIComponent(fn), { method: 'DELETE' });
}

/* ----------------- seed 进度 ----------------- */
async function seedStatus() {
  const r = await fetch('/api/seed/status');
  return await r.json();
}

async function seedRefresh() {
  const r = await fetch('/api/seed/refresh', { method: 'POST' });
  return await r.json();
}

/* ----------------- 工具 ----------------- */
function escapeHtml(s) {
  return String(s == null ? '' : s).replace(/[&<>"']/g, c =>
    ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));
}
function escapeAttr(s) { return escapeHtml(s); }

window.AppData = {
  LEVEL_NAMES, LEVEL_CHILD_LABELS,
  loadData, loadDataAsync,
  saveNode, deleteNode, loadGeoJson,
  getNodeByPath, findUserNodeByAdcode,
  seedStatus, seedRefresh,
};
window.AppPhotos = {
  upload: uploadPhoto,
  photoUrl,
  delete: deletePhotoFile,
};
window.U = { escapeHtml, escapeAttr };
