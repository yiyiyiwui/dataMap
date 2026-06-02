import { defineStore } from 'pinia';
import { ref } from 'vue';
import { fetchTree } from '@/api/node';
import type { NodeDTO } from '@/api/node';

export const useTreeStore = defineStore('tree', () => {
  const tree = ref<Record<string, NodeDTO>>({});
  const loading = ref(false);

  async function refresh() {
    loading.value = true;
    try { tree.value = await fetchTree(); }
    finally { loading.value = false; }
  }

  function findByAdcode(adcode: string): NodeDTO | null {
    const root = tree.value['100000'];
    if (!root) return null;
    const walk = (n: NodeDTO): NodeDTO | null => {
      if (String(n.adcode) === String(adcode)) return n;
      if (n.children) for (const k in n.children) {
        const r = walk(n.children[k]);
        if (r) return r;
      }
      return null;
    };
    return walk(root);
  }

  return { tree, loading, refresh, findByAdcode };
});
