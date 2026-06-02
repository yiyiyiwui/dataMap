<template>
  <div class="rk-mgmt">
    <el-row :gutter="16">
      <el-col :span="8">
        <div class="card">
          <h3>
            排行维度
            <el-button size="small" type="primary" @click="openCatDialog()">+ 新增</el-button>
          </h3>
          <ul class="cat-list">
            <li v-for="c in categories" :key="c.id"
                :class="{ active: c.code === activeCode }"
                @click="activeCode = c.code; loadItems()">
              <span class="ico">{{ c.icon || '🏆' }}</span>
              <span class="name">{{ c.name }}</span>
              <small>{{ c.code }}</small>
              <el-button link size="small" @click.stop="openCatDialog(c)">✎</el-button>
              <el-button link size="small" type="danger" @click.stop="onDelCat(c)">删</el-button>
            </li>
            <li v-if="!categories.length" class="empty">还没有维度,点右上 + 新增</li>
          </ul>
        </div>
      </el-col>

      <el-col :span="16">
        <div class="card">
          <h3>
            {{ activeCategory?.name || '榜单条目' }}
            <el-input v-model="filterRegion" placeholder="按区域 adcode 过滤" clearable
                      size="small" style="width:200px; margin-right:8px" @change="loadItems" />
            <el-button size="small" type="primary" @click="openItemDialog()" :disabled="!activeCategory">+ 新增条目</el-button>
          </h3>
          <el-table :data="items" stripe size="small" height="65vh">
            <el-table-column type="index" label="#" width="56" />
            <el-table-column prop="rankNo" label="名次" width="70" />
            <el-table-column prop="name" label="名称" min-width="160" />
            <el-table-column prop="score" label="数值" width="100" />
            <el-table-column prop="unit" label="单位" width="80" />
            <el-table-column prop="regionAdcode" label="区域" width="100" />
            <el-table-column prop="linkAdcode" label="关联区域" width="110" />
            <el-table-column prop="description" label="说明" min-width="220" show-overflow-tooltip />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="openItemDialog(row)">编辑</el-button>
                <el-button link type="danger" size="small" @click="onDelItem(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>

    <!-- 维度编辑 -->
    <el-dialog v-model="catDialogVisible" :title="catForm.id ? '编辑维度' : '新增维度'" width="480px">
      <el-form :model="catForm" label-width="80px">
        <el-form-item label="编码"><el-input v-model="catForm.code" placeholder="hospital / school / ..." :disabled="!!catForm.id" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="catForm.name" /></el-form-item>
        <el-form-item label="图标"><el-input v-model="catForm.icon" placeholder="如 🏥" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="catForm.description" type="textarea" :autosize="{ minRows: 2 }" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="catForm.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="catDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveCat" :loading="catSaving">保存</el-button>
      </template>
    </el-dialog>

    <!-- 条目编辑 -->
    <el-dialog v-model="itemDialogVisible" :title="itemForm.id ? '编辑条目' : '新增条目'" width="560px">
      <el-form :model="itemForm" label-width="100px">
        <el-form-item label="名次"><el-input-number v-model="itemForm.rankNo" :min="1" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="itemForm.name" /></el-form-item>
        <el-form-item label="数值"><el-input-number v-model="itemForm.score" /></el-form-item>
        <el-form-item label="单位"><el-input v-model="itemForm.unit" placeholder="如 分 / 亿元" /></el-form-item>
        <el-form-item label="所属区域">
          <el-input v-model="itemForm.regionAdcode" placeholder="留空=全国榜" />
        </el-form-item>
        <el-form-item label="关联区域">
          <el-input v-model="itemForm.linkAdcode" placeholder="点击条目可跳转到此 adcode" />
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="itemForm.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="说明">
          <el-input v-model="itemForm.description" type="textarea" :autosize="{ minRows: 3 }" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="itemDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveItemFn" :loading="itemSaving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  deleteCategory, deleteItem,
  fetchCategories, fetchItems,
  saveCategory, saveItem,
  type RankingCategory, type RankingItem
} from '@/api/ranking';

const categories = ref<RankingCategory[]>([]);
const items = ref<RankingItem[]>([]);
const activeCode = ref('');
const filterRegion = ref('');

const activeCategory = computed(() => categories.value.find(c => c.code === activeCode.value));

/* ----- 维度 ----- */
const catDialogVisible = ref(false);
const catSaving = ref(false);
const catForm = reactive<Partial<RankingCategory>>({
  id: undefined, code: '', name: '', icon: '', description: '', sortOrder: 0
});

function openCatDialog(c?: RankingCategory) {
  if (c) Object.assign(catForm, c);
  else  Object.assign(catForm, { id: undefined, code: '', name: '', icon: '', description: '', sortOrder: 0 });
  catDialogVisible.value = true;
}

async function saveCat() {
  if (!catForm.code || !catForm.name) { ElMessage.warning('编码和名称必填'); return; }
  catSaving.value = true;
  try {
    await saveCategory(catForm);
    ElMessage.success('已保存');
    catDialogVisible.value = false;
    await reloadCategories();
  } finally { catSaving.value = false; }
}

async function onDelCat(c: RankingCategory) {
  await ElMessageBox.confirm(`确认删除维度「${c.name}」及其下所有条目?`, '提示', { type: 'warning' });
  await deleteCategory(c.id);
  ElMessage.success('已删除');
  if (activeCode.value === c.code) { activeCode.value = ''; items.value = []; }
  await reloadCategories();
}

/* ----- 条目 ----- */
const itemDialogVisible = ref(false);
const itemSaving = ref(false);
const itemForm = reactive<Partial<RankingItem>>({
  id: undefined, categoryId: 0, rankNo: 1, name: '',
  score: 0, unit: '', regionAdcode: '', linkAdcode: '', description: '', sortOrder: 0
});

function openItemDialog(it?: RankingItem) {
  if (!activeCategory.value) return;
  if (it) Object.assign(itemForm, it);
  else Object.assign(itemForm, {
    id: undefined,
    categoryId: activeCategory.value.id,
    rankNo: (items.value.length + 1),
    name: '', score: 0, unit: '',
    regionAdcode: filterRegion.value || '',
    linkAdcode: '', description: '', sortOrder: 0
  });
  itemForm.categoryId = activeCategory.value.id;
  itemDialogVisible.value = true;
}

async function saveItemFn() {
  if (!itemForm.name) { ElMessage.warning('名称必填'); return; }
  itemSaving.value = true;
  try {
    await saveItem(itemForm);
    ElMessage.success('已保存');
    itemDialogVisible.value = false;
    await loadItems();
  } finally { itemSaving.value = false; }
}

async function onDelItem(it: RankingItem) {
  await ElMessageBox.confirm(`确认删除「${it.name}」?`, '提示', { type: 'warning' });
  await deleteItem(it.id!);
  ElMessage.success('已删除');
  await loadItems();
}

/* ----- 加载 ----- */
async function reloadCategories() {
  categories.value = await fetchCategories();
  if (!activeCode.value && categories.value.length) activeCode.value = categories.value[0].code;
  await loadItems();
}
async function loadItems() {
  if (!activeCode.value) { items.value = []; return; }
  items.value = await fetchItems(activeCode.value, filterRegion.value || undefined);
}

onMounted(reloadCategories);
</script>

<style scoped lang="scss">
.rk-mgmt { padding: 4px; }
.card { background: #082040;
  border-radius: 4px; padding: 16px 18px;
  border: 1px solid var(--c-border); backdrop-filter: blur(6px);
  box-shadow: var(--shadow-md);
  min-height: 72vh; }
h3 { font-size: 15px; color: var(--c-primary); margin-bottom: 14px;
  display: flex; align-items: center; gap: 8px;
  &::before { content: '▎'; color: var(--c-primary-light); }
  > *:last-child { margin-left: auto; } }

.cat-list { list-style: none; margin: 0; padding: 0; }
.cat-list li {
  padding: 10px 12px; display: flex; align-items: center; gap: 8px;
  border-radius: 4px; cursor: pointer; font-size: 13px;
  border: 1px solid transparent; margin-bottom: 4px;
  .ico { font-size: 18px; }
  .name { flex: 1; }
  small { color: var(--c-text-dim); font-size: 11px; font-family: monospace; }
  &:hover { background: rgba(0, 60, 120, .3); }
  &.active { background: #ede9fe; border-color: #c4b5fd; color: var(--c-primary); font-weight: 500; }
  &.empty { color: var(--c-text-dim); justify-content: center; cursor: default;
    &:hover { background: transparent; } }
}
</style>
