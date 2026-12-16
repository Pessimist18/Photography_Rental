<template>
  <div class="account-panel">
    <div class="panel-head">
      <div>
        <h2 class="panel-title">收货地址</h2>
        <p class="panel-meta">{{ list.length ? `共 ${list.length} 个地址` : '还没有保存的收货地址' }}</p>
      </div>
      <el-button v-if="!formVisible" type="primary" @click="openCreate">新增地址</el-button>
    </div>

    <p class="panel-note">地址簿按登录账号保存在当前浏览器本地，不会上传服务器，用于登记常用的收件信息。</p>

    <form v-if="formVisible" class="address-form" @submit.prevent="submitForm">
      <p class="form-title">{{ editingId ? '编辑收货地址' : '新增收货地址' }}</p>
      <div class="form-grid">
        <label class="form-field">
          <span class="field-label">收件人</span>
          <el-input v-model.trim="form.recipient" maxlength="20" placeholder="收件人姓名" />
        </label>
        <label class="form-field">
          <span class="field-label">手机号</span>
          <el-input v-model.trim="form.phone" maxlength="11" placeholder="11 位手机号" />
        </label>
        <label class="form-field form-field--wide">
          <span class="field-label">所在地区</span>
          <el-input v-model.trim="form.region" maxlength="40" placeholder="省 / 市 / 区" />
        </label>
        <label class="form-field form-field--wide">
          <span class="field-label">详细地址</span>
          <el-input
            v-model.trim="form.detail"
            type="textarea"
            :rows="2"
            maxlength="80"
            placeholder="街道、门牌号、楼层等"
          />
        </label>
      </div>
      <div class="form-foot">
        <el-checkbox v-model="form.isDefault" :disabled="editingDefault">设为默认地址</el-checkbox>
        <div class="form-actions">
          <el-button @click="closeForm">取消</el-button>
          <el-button type="primary" native-type="submit">{{ editingId ? '保存修改' : '保存地址' }}</el-button>
        </div>
      </div>
      <p v-if="editingDefault" class="form-hint">当前默认地址不可取消默认，可将其他地址设为默认。</p>
    </form>

    <div v-if="list.length" class="address-grid">
      <article
        v-for="item in list"
        :key="item.id"
        class="address-card"
        :class="{ 'is-default': item.isDefault }"
      >
        <div class="address-top">
          <p class="address-recipient">
            {{ item.recipient }}
            <span class="address-phone numeric">{{ item.phone }}</span>
          </p>
          <span v-if="item.isDefault" class="address-badge">默认</span>
        </div>
        <p class="address-region">{{ item.region }}</p>
        <p class="address-detail">{{ item.detail }}</p>
        <div class="address-actions">
          <button
            v-if="!item.isDefault"
            type="button"
            class="address-action"
            @click="addressesStore.setDefault(item.id)"
          >设为默认</button>
          <button type="button" class="address-action" @click="openEdit(item)">编辑</button>
          <button
            type="button"
            class="address-action address-action--danger"
            @click="handleRemove(item)"
          >删除</button>
        </div>
      </article>
    </div>

    <div v-else-if="!formVisible" class="address-empty">
      <p>还没有收货地址。点击右上角「新增地址」，添加一个常用的收件地址。</p>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAddressesStore } from '@/store/addresses'

const addressesStore = useAddressesStore()
const list = computed(() => addressesStore.list)

const formVisible = ref(false)
const editingId = ref(null)
const editingDefault = ref(false)
const form = reactive({
  recipient: '',
  phone: '',
  region: '',
  detail: '',
  isDefault: false
})

function resetForm() {
  form.recipient = ''
  form.phone = ''
  form.region = ''
  form.detail = ''
  form.isDefault = false
}

function openCreate() {
  resetForm()
  editingId.value = null
  editingDefault.value = false
  form.isDefault = list.value.length === 0
  formVisible.value = true
}

function openEdit(item) {
  form.recipient = item.recipient
  form.phone = item.phone
  form.region = item.region
  form.detail = item.detail
  form.isDefault = item.isDefault
  editingId.value = item.id
  editingDefault.value = item.isDefault
  formVisible.value = true
}

function closeForm() {
  formVisible.value = false
  editingId.value = null
  editingDefault.value = false
}

function validateForm() {
  if (!form.recipient) return '请填写收件人'
  if (!/^1[3-9]\d{9}$/.test(form.phone)) return '请填写正确的 11 位手机号'
  if (!form.region) return '请填写所在地区'
  if (!form.detail) return '请填写详细地址'
  return ''
}

function submitForm() {
  const message = validateForm()
  if (message) {
    ElMessage.warning(message)
    return
  }
  const payload = {
    recipient: form.recipient,
    phone: form.phone,
    region: form.region,
    detail: form.detail,
    isDefault: editingDefault.value ? true : form.isDefault
  }
  if (editingId.value) {
    addressesStore.update(editingId.value, payload)
    ElMessage.success('地址已更新')
  } else {
    addressesStore.add(payload)
    ElMessage.success('地址已添加')
  }
  closeForm()
}

async function handleRemove(item) {
  try {
    await ElMessageBox.confirm(`确定删除「${item.recipient}」的收货地址？`, '删除地址', {
      type: 'warning'
    })
    addressesStore.remove(item.id)
    ElMessage.success('地址已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
  }
}
</script>

<style scoped>
.account-panel {
  min-width: 0;
}

.panel-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
  padding-bottom: var(--space-4);
  margin-bottom: var(--space-4);
  border-bottom: 1px solid var(--color-line);
}

.panel-title {
  margin: 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  line-height: 1.4;
  letter-spacing: 0.04em;
}

.panel-meta {
  margin: 4px 0 0;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
  letter-spacing: 0.04em;
}

.panel-note {
  margin: 0 0 var(--space-4);
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.8;
}

/* ---------- 新增 / 编辑表单 ---------- */
.address-form {
  padding: var(--space-5);
  margin-bottom: var(--space-5);
  border: 1px solid var(--color-line);
  background: var(--color-paper);
}

.form-title {
  margin: 0 0 var(--space-4);
  color: var(--color-ink);
  font-size: 14px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4) var(--space-5);
}

.form-field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

.form-field--wide {
  grid-column: 1 / -1;
}

.field-label {
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.08em;
}

.form-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: var(--space-3);
  margin-top: var(--space-5);
}

.form-actions {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.form-hint {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 12px;
}

/* ---------- 地址卡片 ---------- */
.address-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: var(--space-4);
}

.address-card {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  padding: var(--space-5);
  border: 1px solid var(--color-line);
  border-left: 2px solid var(--color-line);
  background: var(--color-paper);
}

.address-card.is-default {
  border-left-color: var(--color-ink);
}

.address-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-2);
}

.address-recipient {
  margin: 0;
  color: var(--color-ink);
  font-size: 14px;
  font-weight: 500;
  letter-spacing: 0.02em;
}

.address-phone {
  margin-left: var(--space-2);
  color: var(--color-ink-soft);
  font-size: 13px;
  font-weight: 400;
}

.address-badge {
  flex-shrink: 0;
  padding: 2px 8px;
  background: var(--color-ink);
  color: var(--color-paper);
  font-size: 11px;
  letter-spacing: 0.08em;
}

.address-region {
  margin: 0;
  color: var(--color-ink-soft);
  font-size: 13px;
  line-height: 1.7;
}

.address-detail {
  margin: 0;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.7;
  overflow-wrap: anywhere;
}

.address-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-4);
  margin-top: auto;
  padding-top: var(--space-4);
}

.address-action {
  padding: 0 0 2px;
  border: 0;
  border-bottom: 1px solid transparent;
  background: transparent;
  color: var(--color-muted);
  font-family: inherit;
  font-size: 12px;
  letter-spacing: 0.06em;
  cursor: pointer;
  transition: color 240ms var(--ease), border-color 240ms var(--ease);
}

.address-action:hover {
  border-bottom-color: var(--color-ink);
  color: var(--color-ink);
}

.address-action--danger:hover {
  border-bottom-color: var(--color-danger);
  color: var(--color-danger);
}

.address-empty {
  padding: var(--space-8) var(--space-4);
  border-top: 1px solid var(--color-line);
  border-bottom: 1px solid var(--color-line);
  text-align: center;
}

.address-empty p {
  margin: 0;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.8;
}

@media (max-width: 720px) {
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .address-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
