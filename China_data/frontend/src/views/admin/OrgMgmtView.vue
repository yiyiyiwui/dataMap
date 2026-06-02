<template>
  <div class="org-mgmt">
    <!-- 顶栏 -->
    <div class="bar">
      <el-radio-group v-model="treeType" @change="onTypeChange">
        <el-radio-button v-for="t in treeTypes" :key="t.code" :value="t.code">
          {{ t.icon || '·' }} {{ t.name }}
        </el-radio-button>
      </el-radio-group>
      <div class="bar-right">
        <el-button @click="manageTypesVisible = true">⚙ 管理架构</el-button>
        <el-button v-if="breadcrumb.length > 1" @click="goBack">← 返回上级</el-button>
        <el-button v-if="leftMode === 'mindmap'" type="primary" @click="onAddRoot">
          + 新建根节点
        </el-button>
        <el-button v-if="leftMode === 'container'" type="primary" @click="onAddCategory">
          + 新建分类
        </el-button>
      </div>
    </div>

    <!-- 架构类型管理弹窗 -->
    <el-dialog v-model="manageTypesVisible" title="管理架构" width="640px">
      <el-table :data="treeTypes" size="small">
        <el-table-column prop="code" label="code" width="120" />
        <el-table-column prop="name" label="名称" min-width="140" />
        <el-table-column prop="icon" label="图标" width="80" />
        <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="70" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link type="primary" @click="openTypeEdit(row)">编辑</el-button>
            <el-button size="small" link type="danger"
                       :disabled="row.code === 'gov' || row.code === 'person'"
                       @click="onDelType(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="text-align:right; margin-top: 12px;">
        <el-button type="primary" @click="openTypeEdit()">+ 新建架构</el-button>
      </div>
    </el-dialog>

    <!-- 单个架构类型 编辑/新建 -->
    <el-dialog v-model="typeEditVisible"
               :title="typeForm._isEdit ? '编辑架构' : '新建架构'" width="480px">
      <el-form :model="typeForm" label-width="80px">
        <el-form-item label="code">
          <el-input v-model="typeForm.code" placeholder="英文 key,如 military / company"
                    :disabled="typeForm._isEdit" />
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="typeForm.name" placeholder="如 军队架构" /></el-form-item>
        <el-form-item label="图标"><el-input v-model="typeForm.icon" placeholder="emoji,如 🪖" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="typeForm.description" type="textarea" :autosize="{ minRows: 2 }" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="typeForm.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="typeEditVisible = false">取消</el-button>
        <el-button type="primary" @click="onSaveType">保存</el-button>
      </template>
    </el-dialog>

    <!-- 主区域 -->
    <el-row :gutter="12" class="content">
      <el-col :span="16">
        <div class="card map-card">
          <!-- 路径 -->
          <div class="map-title">
            <span class="path">
              <template v-for="(b, i) in breadcrumb" :key="i">
                <span class="crumb" :class="{ current: i === breadcrumb.length - 1 }"
                      @click="i < breadcrumb.length - 1 && jumpToBread(i)">
                  {{ b.icon ? b.icon + ' ' : '' }}{{ b.name }}
                </span>
                <span class="sep" v-if="i < breadcrumb.length - 1">›</span>
              </template>
            </span>
          </div>

          <!-- 思维导图模式 -->
          <template v-if="leftMode === 'mindmap'">
            <div class="map-host" v-if="mindmapData">
              <MindMap :data="mindmapData" orient="TB"
                       :collapsible="true" :initial-depth="2"
                       @select="onPickNode" />
            </div>
            <div v-else class="empty-arch">
              <div class="ea-ico">🌳</div>
              <div class="ea-title">「{{ currentTreeName }}」架构是空的</div>
              <div class="ea-hint">先建一个根节点开始</div>
              <el-button type="primary" size="large" @click="onAddRoot">
                + 新建根节点
              </el-button>
            </div>
          </template>

          <!-- 容器节点视图:节点信息 + 多张"分类表"内联展示 -->
          <template v-else-if="leftMode === 'container' && contextNode">
            <div class="ctx-info">
              <div v-if="contextNode.photo" class="ctx-photo">
                <img :src="contextNode.photo" :alt="contextNode.name" />
              </div>
              <div class="ctx-meta">
                <h3>{{ contextNode.name }}
                  <small v-if="contextNode.title">{{ contextNode.title }}</small>
                </h3>
                <p v-if="contextNode.description">{{ contextNode.description }}</p>
              </div>
              <el-button size="small" type="primary" plain
                         @click="fillNodeForm(contextNode!, false)">编辑节点</el-button>
            </div>

            <div class="cats-scroll">
              <div v-for="cat in categoryRows" :key="cat.id"
                   class="cat-block" :class="{ collapsed: !isCatExpanded(cat.id) }">
                <div class="cat-head" @click="toggleCat(cat.id)">
                  <span class="chevron">▾</span>
                  <span class="ico">📁</span>
                  <span class="name">{{ cat.name }}</span>
                  <small class="count" v-if="(cat.children?.length || 0) > 0">
                    {{ cat.children!.length }} 条
                  </small>
                  <small class="warn" v-if="!visibleFields(cat).length">
                    无可见字段
                  </small>
                  <span class="grow"></span>
                  <el-button size="small" type="primary" link
                             @click.stop="editCategory(cat)">编辑分类</el-button>
                  <el-button size="small" type="danger" link
                             @click.stop="onDeleteCategory(cat)">删除</el-button>
                  <el-button size="small" type="primary"
                             :disabled="!visibleFields(cat).length"
                             @click.stop="startNewDataRow(cat)">+ 新建数据</el-button>
                </div>
                <div v-if="isCatExpanded(cat.id)" class="cat-body">
                  <el-table :data="cat.children || []" size="small"
                            empty-text="该分类下还没有数据,点上方「+ 新建数据」开始添加"
                            :row-class-name="() => 'tall-row'">
                    <el-table-column type="index" label="#" width="56" />
                    <el-table-column v-for="f in visibleFields(cat)" :key="f.name"
                                     :label="f.name" min-width="140" show-overflow-tooltip>
                      <template #default="{ row }">
                        <span v-if="row.extras && row.extras[f.name]" class="cell-val">{{ row.extras[f.name] }}</span>
                        <span v-else class="dim">—</span>
                      </template>
                    </el-table-column>
                    <el-table-column label="操作" width="200" fixed="right">
                      <template #default="{ row }">
                        <el-button size="small" link type="primary" @click="editDataRow(row, cat)">编辑</el-button>
                        <el-button size="small" link type="primary" @click="openRelations(row)">关系</el-button>
                        <el-button size="small" link type="danger"  @click="onDeleteDataRow(row)">删除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
              </div>

              <div v-if="!categoryRows.length" class="empty-cats">
                <div class="ico">📭</div>
                <div class="msg">「{{ contextNode.name }}」还没有分类</div>
                <el-button type="primary" plain @click="onAddCategory">+ 新建分类</el-button>
              </div>

              <div v-else class="bottom-add">
                <el-button type="primary" plain @click="onAddCategory">+ 新建分类</el-button>
              </div>
            </div>
          </template>
        </div>
      </el-col>

      <el-col :span="8">
        <!-- 节点表单 -->
        <div v-if="formMode === 'node'" class="card edit-card">
          <h3>{{ form._isNew ? '新建节点' : '编辑节点' }}</h3>
          <el-form :model="form" label-width="90px" size="default">
            <el-form-item label="父节点">
              <el-input :model-value="parentName" disabled />
            </el-form-item>
            <el-form-item label="名称">
              <el-input v-model="form.name" placeholder="如 山东省 / 张三 / 学生统计" />
            </el-form-item>
            <el-form-item label="标签">
              <el-input v-model="form.title" placeholder="可选,如 省级 / 总经理" />
            </el-form-item>
            <el-form-item label="照片">
              <div class="photo-line">
                <el-input v-model="form.photo" placeholder="URL,或点旁边上传" />
                <el-upload :auto-upload="true" :show-file-list="false"
                           accept="image/*" :http-request="customUpload">
                  <el-button size="default" type="primary" plain :loading="uploading">上传</el-button>
                </el-upload>
              </div>
              <div v-if="form.photo" class="preview">
                <img :src="form.photo" alt="preview" />
                <el-button size="small" link type="danger" @click="form.photo = ''">移除</el-button>
              </div>
            </el-form-item>
            <el-form-item label="是否添加分类">
              <el-switch v-model="form.hasCategories" />
              <span class="tip">开启后,保存即进入该节点的「分类列表」管理</span>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="onSaveNode">保存</el-button>
              <el-button v-if="!form._isNew" type="primary" plain @click="onAddChild">
                + 添加子节点
              </el-button>
              <el-button v-if="!form._isNew" type="danger" plain @click="onDeleteNode">
                删除
              </el-button>
              <el-button @click="cancelForm">取消</el-button>
            </el-form-item>
          </el-form>
        </div>

        <!-- 分类表单 -->
        <div v-else-if="formMode === 'category'" class="card edit-card">
          <h3>{{ catForm._isNew ? '新建分类' : '编辑分类' }}</h3>
          <el-form :model="catForm" label-width="90px" size="default">
            <el-form-item label="名称">
              <el-input v-model="catForm.name" placeholder="如 学生统计" />
            </el-form-item>
            <el-form-item label="字段">
              <div class="kv-edit">
                <div v-for="(f, i) in catForm.fields" :key="i" class="field-row">
                  <el-input v-model="f.name" placeholder="字段名,如 名字 / 年龄" size="small" />
                  <el-checkbox v-model="f.hidden">隐藏</el-checkbox>
                  <el-button link type="danger" size="small"
                             @click="catForm.fields.splice(i, 1)">删</el-button>
                </div>
                <el-button size="small" type="primary" plain
                           @click="catForm.fields.push({ name: '', hidden: false })">+ 添加字段</el-button>
                <div class="kv-tip">
                  字段 = 这个分类下数据行的"列标题"。<br>
                  勾选"隐藏" → 新增数据时不弹这一列(也不在前台展示)。<br>
                  数据行的"名称"自动取第一个未隐藏字段的值。
                </div>
              </div>
            </el-form-item>
            <el-form-item label="排序">
              <el-input-number v-model="catForm.sortOrder" :min="0" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="onSaveCategory">
                {{ catForm._isNew ? '创建' : '保存' }}
              </el-button>
              <el-button @click="cancelForm">取消</el-button>
            </el-form-item>
          </el-form>
        </div>

        <!-- 数据行表单 -->
        <div v-else-if="formMode === 'data'" class="card edit-card">
          <h3>{{ dataForm._isNew ? '新建数据' : '编辑数据' }}
            <small v-if="dataFormCategory">在 {{ dataFormCategory.name }} 下</small>
          </h3>
          <el-form :model="dataForm" label-width="90px" size="default">
            <el-form-item v-for="f in visibleFields(dataFormCategory)" :key="f.name" :label="f.name">
              <el-input v-model="dataForm.extras[f.name]" :placeholder="`填入 ${f.name}`" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="onSaveDataRow">
                {{ dataForm._isNew ? '创建' : '保存' }}
              </el-button>
              <el-button @click="cancelForm">取消</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div v-else class="card edit-card empty">
          <div class="ico">👆</div>
          <p v-if="leftMode === 'mindmap'">点击左侧思维导图的节点开始编辑,或点「+ 新建根节点」</p>
          <p v-else>点击数据行编辑、点 + 新建数据,或编辑分类</p>
        </div>
      </el-col>
    </el-row>

    <!-- 数据行"关系"弹窗(子级思维导图) -->
    <PersonMindMapDialog v-model="relationsVisible" :unit-node="relationsRoot" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import MindMap from '@/components/MindMap.vue';
import PersonMindMapDialog from '@/components/PersonMindMapDialog.vue';
import {
  createOrgNode, deleteOrgNode, fetchOrgTree, updateOrgNode,
  fetchOrgTreeTypes, saveOrgTreeType, deleteOrgTreeType, nodesOnly,
  type OrgNode, type OrgTreeType, type FieldDef
} from '@/api/org';
import { uploadPhoto } from '@/api/node';
import { onDataUpdate } from '@/utils/broadcast';

/* ============ 架构类型 ============ */
const treeType = ref<string>('gov');
const treeTypes = ref<OrgTreeType[]>([
  { code: 'gov',    name: '国家架构', icon: '🏛️' },
  { code: 'person', name: '个人架构', icon: '👤' }
]);
const currentTreeName = computed(() =>
  treeTypes.value.find(t => t.code === treeType.value)?.name || treeType.value);

const manageTypesVisible = ref(false);
const typeEditVisible = ref(false);
const typeForm = reactive<OrgTreeType & { _isEdit?: boolean }>({
  code: '', name: '', icon: '', description: '', sortOrder: 0, _isEdit: false
});

async function loadTreeTypes() {
  try {
    const list = await fetchOrgTreeTypes();
    if (list?.length) treeTypes.value = list;
    if (!treeTypes.value.some(x => x.code === treeType.value)) {
      treeType.value = treeTypes.value[0]?.code || 'gov';
    }
  } catch {}
}

function openTypeEdit(row?: OrgTreeType) {
  if (row) Object.assign(typeForm, row, { _isEdit: true });
  else     Object.assign(typeForm, { code:'', name:'', icon:'', description:'', sortOrder:0, _isEdit:false });
  typeEditVisible.value = true;
}

async function onSaveType() {
  if (!typeForm.code || !typeForm.name) { ElMessage.warning('code 和 名称 必填'); return; }
  await saveOrgTreeType({
    code: typeForm.code, name: typeForm.name,
    icon: typeForm.icon || undefined,
    description: typeForm.description || undefined,
    sortOrder: typeForm.sortOrder ?? 0
  });
  ElMessage.success('已保存');
  typeEditVisible.value = false;
  await loadTreeTypes();
}

async function onDelType(row: OrgTreeType) {
  await ElMessageBox.confirm(
    `删除架构「${row.name}」会连同该类型下所有节点一起删除,确认?`,
    '提示', { type: 'warning' });
  await deleteOrgTreeType(row.code);
  ElMessage.success('已删除');
  if (treeType.value === row.code) treeType.value = treeTypes.value[0]?.code || 'gov';
  await loadTreeTypes();
  await onTypeChange();
}

/* ============ 数据 ============ */
const fullForest = ref<OrgNode[]>([]);
const rootForChart = ref<OrgNode | null>(null);

interface BreadItem { id: number | null; name: string; icon?: string; }
const breadcrumb = ref<BreadItem[]>([]);

/** 左侧视图模式 */
const leftMode = ref<'mindmap' | 'container'>('mindmap');
/** 当前进入的"容器节点" */
const contextNode = ref<OrgNode | null>(null);
/** data 表单当前服务的分类(用于决定 fields) */
const dataFormCategory = ref<OrgNode | null>(null);

/** 右侧表单模式 */
const formMode = ref<'node' | 'category' | 'data' | null>(null);
const saving = ref(false);
const uploading = ref(false);

/* ---- 节点表单 ---- */
const form = reactive({
  _isNew: false,
  id: 0,
  parentId: null as number | null,
  name: '', title: '', description: '', photo: '',
  hasCategories: false,
  sortOrder: 0
});

/* ---- 分类表单 ---- */
const catForm = reactive({
  _isNew: false,
  id: 0,
  parentId: null as number | null,
  name: '',
  fields: [] as FieldDef[],
  sortOrder: 0
});

/* ---- 数据行表单 ---- */
const dataForm = reactive({
  _isNew: false,
  id: 0,
  parentId: null as number | null,
  extras: {} as Record<string, string>,
  sortOrder: 0
});

/* ---- 关系弹窗 ---- */
const relationsVisible = ref(false);
const relationsRoot = ref<OrgNode | null>(null);

/* ============ 工具 ============ */
function findInForest(id: number): OrgNode | null {
  const walk = (n: OrgNode): OrgNode | null => {
    if (n.id === id) return n;
    if (n.children) for (const c of n.children) {
      const r = walk(c); if (r) return r;
    }
    return null;
  };
  for (const r of fullForest.value) { const f = walk(r); if (f) return f; }
  return null;
}

const parentName = computed(() => {
  if (form.parentId == null) return '(根)';
  return findInForest(form.parentId)?.name || '?';
});

function visibleFields(cat: OrgNode | null): FieldDef[] {
  if (!cat) return [];
  return (cat.fields || []).filter(f => !f.hidden && f.name?.trim());
}

/* ============ 容器节点下的分类列表(每个分类带它的 children 作为数据行) ============ */
const categoryRows = computed<OrgNode[]>(() => {
  if (!contextNode.value) return [];
  const fresh = findInForest(contextNode.value.id);
  return (fresh?.children || []).filter(c => c.nodeType === 'category');
});

/** 思维导图数据 = 过滤掉 category / data 后的森林根 */
const mindmapData = computed<OrgNode | null>(() => nodesOnly(rootForChart.value));

/* ---- 分类块的折叠状态(自动展开第一个) ---- */
const expandedCats = ref<Set<number>>(new Set());
function toggleCat(id: number) {
  if (expandedCats.value.has(id)) expandedCats.value.delete(id);
  else expandedCats.value.add(id);
  // 触发响应式
  expandedCats.value = new Set(expandedCats.value);
}
function isCatExpanded(id: number): boolean {
  return expandedCats.value.has(id);
}
watch(categoryRows, (rows) => {
  if (rows.length === 0) return;
  // 第一次进入容器 / 列表变化:确保第一个被展开,且不丢失用户手动改的状态
  const firstId = rows[0].id;
  if (expandedCats.value.size === 0) {
    expandedCats.value = new Set([firstId]);
  }
}, { immediate: true });

/* ============ 加载 ============ */
async function loadInitial() {
  fullForest.value = await fetchOrgTree(treeType.value);
  rootForChart.value = fullForest.value[0] || null;
  if (rootForChart.value) {
    breadcrumb.value = [{
      id: rootForChart.value.id,
      name: rootForChart.value.name,
      icon: '🌳'
    }];
  } else {
    breadcrumb.value = [{ id: null, name: currentTreeName.value, icon: '🌳' }];
  }
  leftMode.value = 'mindmap';
  contextNode.value = null;
  dataFormCategory.value = null;
  formMode.value = null;
}
async function onTypeChange() { await loadInitial(); }

async function refresh(keepFormId?: number) {
  fullForest.value = await fetchOrgTree(treeType.value);
  rootForChart.value = fullForest.value[0] || null;
  if (contextNode.value) {
    const f = findInForest(contextNode.value.id);
    if (f) contextNode.value = f;
    else { contextNode.value = null; leftMode.value = 'mindmap'; }
  }
  if (dataFormCategory.value) {
    const f = findInForest(dataFormCategory.value.id);
    if (f) dataFormCategory.value = f;
  }
  if (keepFormId) {
    const f = findInForest(keepFormId);
    if (f && formMode.value === 'node') fillNodeForm(f, false);
    if (f && formMode.value === 'category') fillCategoryForm(f, false);
    if (f && formMode.value === 'data' && dataFormCategory.value) fillDataForm(f, false);
  }
}

/* ============ 思维导图 → 节点表单 ============ */
function onPickNode(node: any) {
  if (!node?.id) return;
  const local = findInForest(node.id);
  if (!local) return;
  // 容器节点 → 切到分类列表
  if (local.hasCategories) {
    enterContainer(local);
    return;
  }
  fillNodeForm(local, false);
}

function fillNodeForm(n: OrgNode, isNew: boolean) {
  form._isNew = isNew;
  form.id = isNew ? 0 : n.id;
  form.parentId = n.parentId ?? null;
  form.name = isNew ? '' : (n.name || '');
  form.title = isNew ? '' : (n.title || '');
  form.description = isNew ? '' : (n.description || '');
  form.photo = isNew ? '' : (n.photo || '');
  form.hasCategories = isNew ? false : !!n.hasCategories;
  form.sortOrder = isNew ? 0 : (n.sortOrder ?? 0);
  formMode.value = 'node';
}

function onAddRoot() {
  fillNodeForm({ id: 0, treeType: treeType.value, parentId: null, name: '' } as OrgNode, true);
}

function onAddChild() {
  if (!form.id) return;
  fillNodeForm({ id: 0, treeType: treeType.value, parentId: form.id, name: '' } as OrgNode, true);
}

async function onSaveNode() {
  if (!form.name.trim()) { ElMessage.warning('名称必填'); return; }
  saving.value = true;
  try {
    const payload: Partial<OrgNode> = {
      treeType: treeType.value,
      parentId: form.parentId ?? undefined,
      name: form.name.trim(),
      title: form.title || undefined,
      description: form.description || undefined,
      photo: form.photo || undefined,
      nodeType: 'node',
      hasCategories: form.hasCategories,
      sortOrder: form.sortOrder
    };
    let savedId: number;
    if (form._isNew) {
      const r = await createOrgNode(payload);
      ElMessage.success('已创建');
      savedId = r.id;
    } else {
      await updateOrgNode(form.id, payload);
      ElMessage.success('已保存');
      savedId = form.id;
    }
    await refresh(savedId);
    // 容器节点保存后 → 切到该节点的分类列表
    const saved = findInForest(savedId);
    if (saved && saved.hasCategories) {
      enterContainer(saved);
    }
  } finally { saving.value = false; }
}

async function onDeleteNode() {
  if (!form.id) return;
  await ElMessageBox.confirm(`删除节点「${form.name}」及其全部下级,确认?`, '提示', { type: 'warning' });
  await deleteOrgNode(form.id);
  ElMessage.success('已删除');
  formMode.value = null;
  await refresh();
}

/* ============ 容器节点 → 内联分类视图 ============ */
function enterContainer(n: OrgNode) {
  contextNode.value = n;
  dataFormCategory.value = null;
  leftMode.value = 'container';
  formMode.value = null;
  expandedCats.value = new Set();   // 进入时清空 → watcher 会自动展开第一个
  breadcrumb.value.push({ id: n.id, name: n.name, icon: '📁' });
}

/* ---- 分类表单 ---- */
function fillCategoryForm(c: OrgNode, isNew: boolean) {
  catForm._isNew = isNew;
  catForm.id = isNew ? 0 : c.id;
  catForm.parentId = isNew ? (contextNode.value?.id ?? null) : (c.parentId ?? null);
  catForm.name = isNew ? '' : (c.name || '');
  catForm.fields = isNew ? [] : ((c.fields || []) as FieldDef[]).map(f =>
    ({ name: f.name, hidden: !!f.hidden }));
  catForm.sortOrder = isNew ? 0 : (c.sortOrder ?? 0);
  formMode.value = 'category';
}

function onAddCategory() {
  if (!contextNode.value) return;
  fillCategoryForm({ id: 0, name: '' } as OrgNode, true);
}
function editCategory(c: OrgNode) { fillCategoryForm(c, false); }

async function onSaveCategory() {
  if (!catForm.name.trim()) { ElMessage.warning('分类名必填'); return; }
  if (!contextNode.value) return;
  saving.value = true;
  try {
    const payload: Partial<OrgNode> = {
      treeType: treeType.value,
      parentId: contextNode.value.id,
      name: catForm.name.trim(),
      nodeType: 'category',
      fields: catForm.fields
        .map(f => ({ name: (f.name || '').trim(), hidden: !!f.hidden }))
        .filter(f => f.name),
      sortOrder: catForm.sortOrder
    };
    let savedId: number;
    if (catForm._isNew) {
      const r = await createOrgNode(payload);
      ElMessage.success('已创建');
      savedId = r.id;
    } else {
      await updateOrgNode(catForm.id, payload);
      ElMessage.success('已保存');
      savedId = catForm.id;
    }
    await refresh(savedId);
    formMode.value = null;
  } finally { saving.value = false; }
}

async function onDeleteCategory(c: OrgNode) {
  await ElMessageBox.confirm(`删除分类「${c.name}」及其全部数据,确认?`, '提示', { type: 'warning' });
  await deleteOrgNode(c.id);
  ElMessage.success('已删除');
  await refresh();
}

/* ---- 数据行表单 ---- */
function fillDataForm(row: OrgNode, isNew: boolean) {
  dataForm._isNew = isNew;
  dataForm.id = isNew ? 0 : row.id;
  dataForm.parentId = isNew ? (dataFormCategory.value?.id ?? null) : (row.parentId ?? null);
  dataForm.extras = {};
  const fields = visibleFields(dataFormCategory.value);
  for (const f of fields) {
    dataForm.extras[f.name] = isNew ? '' : (row.extras?.[f.name] || '');
  }
  dataForm.sortOrder = isNew ? 0 : (row.sortOrder ?? 0);
  formMode.value = 'data';
}

function startNewDataRow(cat: OrgNode) {
  if (!visibleFields(cat).length) {
    ElMessage.warning('该分类没有可见字段,先点编辑分类补字段');
    return;
  }
  dataFormCategory.value = cat;
  fillDataForm({ id: 0, name: '' } as OrgNode, true);
}

function editDataRow(row: OrgNode, cat: OrgNode) {
  dataFormCategory.value = cat;
  fillDataForm(row, false);
}

async function onSaveDataRow() {
  if (!dataFormCategory.value) return;
  const fields = visibleFields(dataFormCategory.value);
  // 名称 = 第一个可见字段的值
  const firstFieldName = fields[0]?.name;
  const firstValue = firstFieldName ? (dataForm.extras[firstFieldName] || '').trim() : '';
  if (!firstValue) {
    ElMessage.warning(`「${firstFieldName || '主字段'}」不能为空(用作名称)`);
    return;
  }
  saving.value = true;
  try {
    const payload: Partial<OrgNode> = {
      treeType: treeType.value,
      parentId: dataFormCategory.value.id,
      name: firstValue,
      nodeType: 'data',
      extras: { ...dataForm.extras },
      sortOrder: dataForm.sortOrder
    };
    let savedId: number;
    if (dataForm._isNew) {
      const r = await createOrgNode(payload);
      ElMessage.success('已创建');
      savedId = r.id;
    } else {
      await updateOrgNode(dataForm.id, payload);
      ElMessage.success('已保存');
      savedId = dataForm.id;
    }
    await refresh(savedId);
    formMode.value = null;
  } finally { saving.value = false; }
}

async function onDeleteDataRow(row: OrgNode) {
  await ElMessageBox.confirm(`删除数据「${row.name}」及其全部下级,确认?`, '提示', { type: 'warning' });
  await deleteOrgNode(row.id);
  ElMessage.success('已删除');
  await refresh();
}

function openRelations(row: OrgNode) {
  relationsRoot.value = row;
  relationsVisible.value = true;
}

/* ============ 通用 ============ */
function cancelForm() { formMode.value = null; }

function goBack() {
  if (leftMode.value === 'container') {
    if (breadcrumb.value.length > 1) breadcrumb.value.pop();
    leftMode.value = 'mindmap';
    contextNode.value = null;
    dataFormCategory.value = null;
    formMode.value = null;
  }
}

function jumpToBread(idx: number) {
  if (idx === breadcrumb.value.length - 1) return;
  breadcrumb.value = breadcrumb.value.slice(0, idx + 1);
  leftMode.value = 'mindmap';
  contextNode.value = null;
  dataFormCategory.value = null;
  formMode.value = null;
}

async function customUpload(opts: any) {
  uploading.value = true;
  try {
    const r = await uploadPhoto(opts.file);
    form.photo = r.url;
    ElMessage.success('上传成功');
  } catch { ElMessage.error('上传失败'); }
  finally { uploading.value = false; }
}

let _off: (() => void) | null = null;
onMounted(async () => {
  await loadTreeTypes();
  await loadInitial();
  _off = onDataUpdate(['org', 'photo'], async () => {
    await loadTreeTypes();
    await refresh();
  });
});
</script>

<style scoped lang="scss">
.org-mgmt { padding: 4px; }
.bar {
  display: flex; justify-content: space-between; align-items: center;
  margin-bottom: 10px;
  .bar-right { display: flex; gap: 8px; }
}
.content { min-height: calc(100vh - 180px); }
.card {
  background: #082040;
  border-radius: 4px; padding: 12px;
  border: 1px solid var(--c-border); backdrop-filter: blur(6px);
  box-shadow: var(--shadow-md);
}
.map-card {
  height: calc(100vh - 180px);
  display: flex; flex-direction: column;
  padding: 12px;
}
.map-title {
  flex-shrink: 0;
  display: flex; align-items: center; gap: 8px;
  padding: 6px 12px; margin-bottom: 8px;
  background: rgba(0, 60, 120, .35);
  border-left: 3px solid var(--c-primary-light); border-radius: 0 4px 4px 0;
  .path {
    display: flex; align-items: center; gap: 6px;
    color: var(--c-text-soft); font-size: 13px;
    .crumb {
      cursor: pointer; padding: 2px 8px; border-radius: 3px;
      &:hover { background: rgba(56, 189, 248, .12); color: var(--c-primary); }
      &.current { color: var(--c-primary); font-weight: 600; cursor: default;
        &:hover { background: transparent; } }
    }
    .sep { color: var(--c-text-dim); }
  }
}
.map-host { flex: 1; min-height: 0; }
.empty-arch {
  flex: 1;
  display: flex; flex-direction: column;
  align-items: center; justify-content: center;
  gap: 14px; padding: 40px;
  .ea-ico { font-size: 80px; opacity: .6; }
  .ea-title { font-size: 18px; color: var(--c-primary); font-weight: 600; }
  .ea-hint { color: var(--c-text-soft); }
}

.ctx-info {
  flex-shrink: 0;
  display: flex; gap: 16px; padding: 12px 16px; margin-bottom: 12px;
  background: rgba(0, 60, 120, .25);
  border-left: 3px solid var(--c-primary-light); border-radius: 0 4px 4px 0;
  .ctx-photo img {
    width: 80px; height: 80px; object-fit: cover; border-radius: 6px;
    border: 1px solid var(--c-border);
  }
  .ctx-meta {
    flex: 1;
    h3 { color: #fff; margin: 0 0 6px; font-size: 16px;
      small { color: var(--c-text-soft); font-size: 12px; margin-left: 8px; font-weight: 400; } }
    p { color: var(--c-text-soft); font-size: 13px; margin: 0; line-height: 1.6; }
  }
}

.cats-scroll {
  flex: 1; min-height: 0; overflow-y: auto;
  padding: 4px 6px 4px 2px;
  display: flex; flex-direction: column; gap: 16px;
}
.cat-block {
  background: linear-gradient(180deg, rgba(8, 32, 64, .9) 0%, rgba(8, 28, 56, .7) 100%);
  border: 1px solid rgba(56, 189, 248, .25);
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, .25);
  transition: border-color .15s ease;
  &:hover { border-color: rgba(56, 189, 248, .45); }
  &.collapsed .cat-head { border-bottom-color: transparent; padding-bottom: 12px; }
}
.cat-head {
  display: flex; align-items: center; gap: 10px;
  padding: 12px 16px;
  border-bottom: 1px solid rgba(56, 189, 248, .15);
  cursor: pointer;
  user-select: none;
  transition: background .15s ease;
  &:hover { background: rgba(56, 189, 248, .06); }
  .chevron {
    color: var(--c-primary-light); font-size: 12px;
    transition: transform .2s ease;
    display: inline-block; width: 14px; text-align: center;
  }
  .ico { font-size: 18px; }
  .name {
    color: #e6f3ff; font-weight: 600; font-size: 15px;
    letter-spacing: 0.3px;
  }
  .count {
    color: var(--c-primary-light); font-size: 12px;
    padding: 1px 8px; background: rgba(56, 189, 248, .12);
    border-radius: 10px;
  }
  .warn { color: #fbbf24; font-size: 12px; }
  .grow { flex: 1; }
}
.cat-block.collapsed .chevron { transform: rotate(-90deg); }
.cat-body { padding: 4px 12px 12px; }

.bottom-add { padding: 10px 0 4px; text-align: center; }
.empty-cats {
  text-align: center; padding: 60px 20px;
  color: var(--c-text-soft);
  background: rgba(8, 32, 64, .5);
  border: 1px dashed rgba(56, 189, 248, .3);
  border-radius: 8px;
  .ico { font-size: 48px; opacity: .6; margin-bottom: 10px; }
  .msg { font-size: 14px; margin-bottom: 14px; color: #cbd5e1; }
}

.cell-val { color: #e6f3ff; }
:deep(.el-table) {
  background: transparent !important;
  --el-table-border-color: rgba(56, 189, 248, .15);
  --el-table-tr-bg-color: transparent;
  --el-table-bg-color: transparent;
  --el-table-header-bg-color: rgba(56, 189, 248, .08);
  --el-table-row-hover-bg-color: rgba(56, 189, 248, .12);
  --el-fill-color-light: rgba(56, 189, 248, .12);   /* 覆盖 hover 默认浅色填充 */
  --el-fill-color-lighter: rgba(56, 189, 248, .06);
  th.el-table__cell {
    color: var(--c-primary-light) !important; font-weight: 600 !important;
    letter-spacing: 0.3px;
    background-color: rgba(56, 189, 248, .08) !important;
  }
  td.el-table__cell { color: #e6f3ff !important; }
  /* 行 hover */
  tr:hover > td.el-table__cell {
    background-color: rgba(56, 189, 248, .12) !important;
    color: #fff !important;
  }
  .el-table__empty-text { color: var(--c-text-dim); }
  /* 固定列 hover 同步深色,而不是默认白 */
  .el-table__fixed-right tr:hover > td.el-table__cell,
  .el-table__fixed tr:hover > td.el-table__cell {
    background-color: rgba(56, 189, 248, .12) !important;
  }
}

.edit-card {
  max-height: calc(100vh - 180px); overflow-y: auto;
  h3 { color: #fff; margin: 0 0 12px;
    small { color: var(--c-text-soft); font-size: 11px; margin-left: 8px; } }
  &.empty {
    text-align: center; padding: 80px 20px; color: var(--c-text-dim);
    .ico { font-size: 60px; opacity: .4; margin-bottom: 10px; }
    p { color: var(--c-text-soft); font-size: 13px; margin: 6px 0; }
  }
}

.tip { color: var(--c-text-dim); font-size: 11px; margin-left: 10px; }
.photo-line { display: flex; gap: 8px; width: 100%; }
.preview {
  margin-top: 8px; display: flex; align-items: center; gap: 12px;
  img { width: 80px; height: 80px; border-radius: 4px; object-fit: cover;
    border: 1px solid var(--c-border); background: rgba(0, 60, 120, .3); }
}

.kv-edit { width: 100%;
  .field-row {
    display: grid; grid-template-columns: 1fr auto auto;
    gap: 8px; margin-bottom: 6px; align-items: center;
  }
  .kv-tip { color: var(--c-text-dim); font-size: 11px; margin-top: 8px;
    line-height: 1.6; b { color: var(--c-primary); } }
}

.dim { color: var(--c-text-dim); }
</style>
