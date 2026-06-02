/**
 * 跨页签数据更新广播。
 *
 * 后台保存接口成功后,会自动 broadcast 一条消息,前台页面订阅对应 module
 * 即可实现 "后台改 → 前台立刻刷" 的体验,无需手动刷新页面。
 *
 * 实现:优先用 BroadcastChannel(同源 tab 间);兜底 localStorage 'storage' 事件。
 */

const CHANNEL_NAME = 'china-data-updates';

export type UpdateModule =
  | 'org'        // 组织架构 / 成员
  | 'node'       // 行政区节点
  | 'ranking'    // 排行榜维度 / 条目
  | 'history'    // 历史沿革
  | 'photo'      // 照片
  | '*';         // 通配:任意写操作

export interface UpdateMsg {
  module: UpdateModule | string;
  ts: number;
}

let _bc: BroadcastChannel | null = null;
function channel(): BroadcastChannel | null {
  if (_bc !== null) return _bc;
  if (typeof BroadcastChannel === 'undefined') return null;
  try { _bc = new BroadcastChannel(CHANNEL_NAME); } catch { _bc = null; }
  return _bc;
}

const STORAGE_KEY = 'china-data:last-update';

/** 后台写操作完成后调用 */
export function broadcastUpdate(module: UpdateModule | string) {
  const msg: UpdateMsg = { module, ts: Date.now() };
  try { channel()?.postMessage(msg); } catch {}
  // localStorage 兜底:支持没有 BroadcastChannel 的环境,以及同窗口下的另一 tab
  try { localStorage.setItem(STORAGE_KEY, JSON.stringify(msg)); } catch {}
}

/**
 * 订阅指定 module(或多个)的更新。返回 dispose 函数。
 *
 * @example
 * const off = onDataUpdate(['org'], () => reload());
 * onBeforeUnmount(off);
 */
export function onDataUpdate(modules: (UpdateModule | string)[], cb: (msg: UpdateMsg) => void): () => void {
  const set = new Set(modules);
  const wantAll = set.has('*');

  const onMsg = (ev: MessageEvent<UpdateMsg>) => {
    const d = ev.data;
    if (!d || typeof d !== 'object') return;
    if (wantAll || set.has(d.module) || d.module === '*') cb(d);
  };
  const bc = channel();
  bc?.addEventListener('message', onMsg);

  const onStorage = (ev: StorageEvent) => {
    if (ev.key !== STORAGE_KEY || !ev.newValue) return;
    try {
      const d = JSON.parse(ev.newValue) as UpdateMsg;
      if (wantAll || set.has(d.module) || d.module === '*') cb(d);
    } catch {}
  };
  window.addEventListener('storage', onStorage);

  return () => {
    bc?.removeEventListener('message', onMsg);
    window.removeEventListener('storage', onStorage);
  };
}

/** 从 URL 推断 module 名,如 /api/admin/org/node → 'org' */
export function moduleFromUrl(url: string): UpdateModule | string {
  const m = url.match(/\/api\/admin\/([a-z]+)/i);
  return (m ? m[1] : '*') as UpdateModule;
}
