<template>
  <div class="hist-mgmt">
    <div class="card">
      <h3>
        历史沿革事件(预留)
        <el-input v-model="region" placeholder="按区域 adcode 过滤" size="small"
                  clearable style="width:220px;margin-right:8px;" @change="load" />
        <el-button type="primary" size="small" @click="openDialog()">+ 新增事件</el-button>
      </h3>
      <el-table :data="events" stripe size="small">
        <el-table-column prop="year" label="年份" width="100" />
        <el-table-column prop="regionAdcode" label="区域" width="120" />
        <el-table-column prop="title" label="标题" min-width="200" />
        <el-table-column prop="summary" label="摘要" min-width="300" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="onDel(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑事件' : '新增事件'" width="540px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="年份"><el-input-number v-model="form.year" :min="-3000" :max="3000" /></el-form-item>
        <el-form-item label="区域"><el-input v-model="form.regionAdcode" placeholder="如 130000" /></el-form-item>
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="摘要"><el-input v-model="form.summary" type="textarea" :autosize="{ minRows: 4 }" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { deleteEvent, fetchEvents, saveEvent, type HistoryEvent } from '@/api/history';

const events = ref<HistoryEvent[]>([]);
const region = ref('');
const dialogVisible = ref(false);
const saving = ref(false);
const form = reactive<HistoryEvent>({ title: '', sortOrder: 0 });

function openDialog(e?: HistoryEvent) {
  Object.keys(form).forEach(k => (form as any)[k] = undefined);
  Object.assign(form, e || { title: '', sortOrder: 0 });
  dialogVisible.value = true;
}

async function onSave() {
  if (!form.title) { ElMessage.warning('标题必填'); return; }
  saving.value = true;
  try {
    await saveEvent(form);
    ElMessage.success('已保存');
    dialogVisible.value = false;
    await load();
  } finally { saving.value = false; }
}

async function onDel(e: HistoryEvent) {
  await ElMessageBox.confirm(`确认删除「${e.title}」?`, '提示', { type: 'warning' });
  await deleteEvent(e.id!);
  ElMessage.success('已删除');
  await load();
}

async function load() {
  events.value = await fetchEvents(region.value || undefined);
}

onMounted(load);
</script>

<style scoped lang="scss">
.hist-mgmt { padding: 4px; }
.card { background: #082040;
  border-radius: 4px; padding: 16px 18px;
  border: 1px solid var(--c-border); backdrop-filter: blur(6px);
  box-shadow: var(--shadow-md); }
h3 { font-size: 15px; color: var(--c-primary); margin-bottom: 14px;
  display: flex; align-items: center; gap: 8px;
  &::before { content: '▎'; color: var(--c-primary-light); }
  > *:last-child { margin-left: auto; } }
</style>
