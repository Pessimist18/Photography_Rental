<template>
  <div class="admin-page" data-testid="admin-category-page">
    <div class="admin-toolbar">
      <div class="admin-toolbar__title">
        <h1>器材分类</h1>
        <p>分类仍被器材引用时不能删除。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增分类</el-button>
    </div>

    <div class="table-card" v-loading="loading">
      <el-table :data="list" border class="admin-table">
        <el-table-column prop="name" label="分类名称" min-width="220" />
        <el-table-column prop="icon" label="图标标识" min-width="160">
          <template #default="{ row }">{{ row.icon || '-' }}</template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="100" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-empty v-if="!loading && list.length === 0" description="暂无分类" />

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑分类' : '新增分类'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" data-testid="category-name-input" />
        </el-form-item>
        <el-form-item label="图标标识" prop="icon">
          <el-input v-model="form.icon" placeholder="例如 Camera" />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :precision="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="saving"
          data-testid="category-form-submit"
          @click="submitForm"
        >
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import {
  createCategory,
  deleteCategory,
  getAdminCategoryList,
  updateCategory
} from '@/api'
import { getResponseMessage, shouldShowError } from '@/api/requestError'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus } from '@element-plus/icons-vue'

const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref(null)
const list = ref([])
const formRef = ref(null)

const form = reactive({ name: '', icon: '', sort: 0 })
const rules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

async function loadData() {
  loading.value = true
  try {
    const res = await getAdminCategoryList()
    list.value = res.data || []
  } catch (error) {
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '分类列表加载失败'))
    }
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.name = ''
  form.icon = ''
  form.sort = 0
  editingId.value = null
  formRef.value?.clearValidate()
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  resetForm()
  editingId.value = row.id
  form.name = row.name
  form.icon = row.icon || ''
  form.sort = row.sort || 0
  dialogVisible.value = true
}

async function submitForm() {
  if (saving.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    if (editingId.value) {
      await updateCategory(editingId.value, form)
      ElMessage.success('分类已更新')
    } else {
      await createCategory(form)
      ElMessage.success('分类已新增')
    }
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '保存分类失败'))
    }
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类“${row.name}”？`, '提示', { type: 'warning' })
    await deleteCategory(row.id)
    ElMessage.success('分类已删除')
    await loadData()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '删除分类失败'))
    }
  }
}

onMounted(loadData)
</script>
