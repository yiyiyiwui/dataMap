<template>
  <div class="node-mgmt">
    <el-row :gutter="16">
      <el-col :span="9">
        <div class="card">
          <h3>
            区域树
            <el-button type="primary" size="small" @click="reload">刷新</el-button>
          </h3>
          <el-input v-model="filter" placeholder="搜索区域名称" clearable size="small" style="margin-bottom:8px" />
          <el-tree
            ref="treeRef"
            :data="forest"
            node-key="adcode"
            :props="{ label: 'name', children: 'kids' }"
            :filter-node-method="filterNode"
            highlight-current
            @node-click="onSelect"
          >
            <template #default="{ node, data }">
              <span class="t-row">
                <span class="t-name">{{ data.name }}</span>
                <small>{{ data.adcode }}</small>
                <el-button link size="small" type="primary" @click.stop="addChild(data)">+ 子项</el-button>
                <el-button link size="small" type="danger"
                  @click.stop="onDelete(data)"
                  v-if="data.adcode !== '100000'">删</el-button>
              </span>
            </template>
          </el-tree>
        </div>
      </el-col>

      <el-col :span="15">
        <div class="card" v-if="selected">
          <h3>
            编辑节点 · {{ selected.name }}
            <el-tag size="small" type="info">{{ selected.adcode }}</el-tag>
          </h3>
          <el-form :model="form" label-width="110px" size="default">
            <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
            <el-form-item label="行政编码">
              <el-input v-model="form.adcode" :disabled="form.adcode === '100000'" />
            </el-form-item>
            <el-form-item label="父节点"><el-input v-model="form.parentAdcode" disabled /></el-form-item>
            <el-form-item label="层级"><el-input-number v-model="form.level" :min="0" :max="9" /></el-form-item>
            <el-form-item label="经度"><el-input v-model="form.lng" /></el-form-item>
            <el-form-item label="纬度"><el-input v-model="form.lat" /></el-form-item>

            <el-form-item label="自定义字段">
              <div class="kv-edit">
                <div v-for="(row, i) in infoRows" :key="i" class="row">
                  <el-input v-model="row.k" placeholder="字段名" size="small" />
                  <el-input v-model="row.v" placeholder="字段值" size="small" />
                  <el-button link type="danger" size="small" @click="infoRows.splice(i,1)">删</el-button>
                </div>
                <el-button size="small" type="primary" plain @click="infoRows.push({ k:'', v:'' })">+ 添加字段</el-button>
              </div>
            </el-form-item>

            <el-form-item>
              <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
              <el-button @click="reload">放弃</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="card empty" v-else>
          <p>← 在左侧树中选择一个节点开始编辑,或点 <b>+ 子项</b> 新建</p>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useTreeStore } from '@/stores/tree';
import { createNode, deleteNode, updateNode, type NodeDTO } from '@/api/node';

const tree = useTreeStore();
const treeRef = ref<any>();
const filter = ref('');
const selected = ref<NodeDTO | null>(null);
const saving = ref(false);

const form = reactive({
  _isNew: false, _origAdcode: '',
  adcode: '', parentAdcode: '', name: '', level: 1,
  lng: '', lat: ''
});
const infoRows = ref<{ k: string; v: string }[]>([]);

const forest = computed(() => {
  const toArr = (n: NodeDTO): any => ({
    ...n,
    kids: n.children ? Object.values(n.children).map(toArr) : []
  });
  const root = tree.tree['100000'];
  return root ? [toArr(root)] : [];
});

watch(filter, v => treeRef.value?.filter(v));
function filterNode(value: string, data: any) {
  if (!value) return true;
  return data.name?.includes(value) || data.adcode?.includes(value);
}

function fillForm(n: NodeDTO, isNew = false) {
  selected.value = { ...n };
  form._isNew = isNew;
  form._origAdcode = isNew ? '' : n.adcode;
  form.adcode = isNew ? '' : n.adcode;
  form.parentAdcode = n.parentAdcode || '';
  form.name = n.name || '';
  form.level = n.level ?? 1;
  form.lng = n.lng || '';
  form.lat = n.lat || '';
  const info = n.info || {};
  infoRows.value = Object.keys(info).map(k => ({ k, v: String((info as any)[k] ?? '') }));
}

function onSelect(node: NodeDTO) {
  fillForm(node, false);
}

function addChild(parent: NodeDTO) {
  fillForm({
    adcode: '', parentAdcode: parent.adcode, name: '',
    level: (parent.level ?? 0) + 1, lng: '', lat: '',
    info: {}, categories: {}, photos: []
  } as NodeDTO, true);
}

async function onDelete(n: NodeDTO) {
  await ElMessageBox.confirm(`确认删除「${n.name}」及其所有子节点?`, '提示', { type: 'warning' });
  await deleteNode(n.adcode);
  ElMessage.success('已删除');
  await reload();
}

async function onSave() {
  saving.value = true;
  try {
    const info: Record<string, any> = {};
    for (const r of infoRows.value) if (r.k.trim()) info[r.k.trim()] = r.v;
    const payload: Partial<NodeDTO> = {
      adcode: form.adcode.trim() || undefined,
      parentAdcode: form.parentAdcode,
      name: form.name,
      level: form.level,
      lng: form.lng,
      lat: form.lat,
      info
    };
    if (form._isNew) {
      await createNode(payload);
      ElMessage.success('已创建');
    } else {
      await updateNode(form._origAdcode, payload);
      ElMessage.success('已保存');
    }
    await reload();
  } finally { saving.value = false; }
}

async function reload() {
  await tree.refresh();
  if (selected.value) {
    const n = tree.findByAdcode(form._origAdcode || form.adcode);
    if (n) fillForm(n, false); else selected.value = null;
  }
}

onMounted(reload);
</script>

<style scoped lang="scss">
.node-mgmt { height: 100%; }
.card { background: #082040;
  border-radius: 4px; padding: 16px 18px;
  border: 1px solid var(--c-border); backdrop-filter: blur(6px);
  box-shadow: var(--shadow-md);
  min-height: 70vh; }
.card.empty { display: flex; align-items: center; justify-content: center; color: var(--c-text-dim); font-size: 14px; }
h3 { font-size: 15px; color: var(--c-primary); margin-bottom: 14px;
  display: flex; align-items: center; gap: 8px;
  &::before { content: '▎'; color: var(--c-primary-light); }
  .el-button, .el-tag { margin-left: auto; } }

.t-row { display: flex; align-items: center; flex: 1; gap: 8px; min-width: 0;
  .t-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  small { color: var(--c-text-dim); font-size: 11px; font-family: monospace; } }

.kv-edit { width: 100%;
  .row { display: grid; grid-template-columns: 1fr 1fr auto; gap: 8px; margin-bottom: 8px; }
}
</style>
