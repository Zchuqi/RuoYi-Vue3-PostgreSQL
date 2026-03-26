<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>飞行申请待审批：二级仅「待项目经理」；一级仅「待总部」（二级通过后才会出现）；超管不显示二级队列</span>
      </template>

      <el-alert
        class="mb10"
        type="warning"
        show-icon
        :closable="false"
        title="若您是项目经理但列表始终为空：请到「系统管理 → 用户管理」编辑账号，在「角色」中勾选 project_manager 或 manager（仅填「岗位」无效）。"
      />

      <el-form :inline="true" :model="queryParams" class="mb10">
        <el-form-item label="申请人">
          <el-input v-model="queryParams.applicantName" placeholder="申请人" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="getList">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading">
        <el-table-column prop="applicantName" label="申请人" width="120" />
        <el-table-column prop="taskInfoId" label="任务ID" min-width="120" />
        <el-table-column prop="applyReason" label="申请理由" min-width="220" show-overflow-tooltip />
        <el-table-column prop="planStartTime" label="计划时间" min-width="160" />
        <el-table-column label="预计时长(小时)" width="130">
          <template #default="scope">
            {{ formatDurationHours(scope.row.planDuration) }}
          </template>
        </el-table-column>
        <el-table-column prop="applyTime" label="申请时间" min-width="160" />
        <el-table-column label="当前环节" width="160">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 'PENDING_LEVEL2'" type="warning">待项目经理(二级)</el-tag>
            <el-tag v-else-if="scope.row.status === 'PENDING_LEVEL1'" type="warning">待总部管理员(一级)</el-tag>
            <el-tag v-else type="info">{{ scope.row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="scope">
            <el-button type="success" size="small" @click="openApprove(scope.row)">批准</el-button>
            <el-button type="danger" size="small" @click="openReject(scope.row)">拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px">
      <el-form :model="approveForm" label-width="90px">
        <el-form-item label="申请人">
          <span>{{ currentRow?.applicantName }}</span>
        </el-form-item>
        <el-form-item label="任务ID">
          <span>{{ currentRow?.taskInfoId }}</span>
        </el-form-item>
        <el-form-item label="审批意见（必填）">
          <el-input
            v-model="approveForm.approveComment"
            type="textarea"
            :rows="4"
            placeholder="请输入审批意见（必填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitApprove">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="ApprovalList">
import { ref, reactive, onMounted, getCurrentInstance } from 'vue'
import { listPendingApplications, approveApplication, rejectApplication } from '@/api/flight/application'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const list = ref([])
const total = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  applicantName: ''
})

const dialogVisible = ref(false)
const dialogTitle = ref('')
const currentRow = ref(null)
const approveForm = reactive({
  approveComment: ''
})
const approveMode = ref('approve') // approve / reject

function getList() {
  loading.value = true
  listPendingApplications(queryParams)
    .then(res => {
      list.value = res.rows || []
      total.value = res.total || 0
    })
    .finally(() => {
      loading.value = false
    })
}

function resetQuery() {
  queryParams.pageNum = 1
  queryParams.pageSize = 10
  queryParams.applicantName = ''
  getList()
}

function openApprove(row) {
  approveMode.value = 'approve'
  dialogTitle.value = '批准飞行申请'
  currentRow.value = row
  approveForm.approveComment = ''
  dialogVisible.value = true
}

function openReject(row) {
  approveMode.value = 'reject'
  dialogTitle.value = '拒绝飞行申请'
  currentRow.value = row
  approveForm.approveComment = ''
  dialogVisible.value = true
}

function submitApprove() {
  const comment = (approveForm.approveComment || '').trim()
  if (!comment) {
    proxy?.$modal?.msgWarning?.('请填写审批意见')
    return
  }
  const api =
    approveMode.value === 'approve'
      ? approveApplication
      : rejectApplication
  const tip =
    approveMode.value === 'approve'
      ? '已批准'
      : '已拒绝'

  api(currentRow.value.id, { approveComment: comment }).then(() => {
    proxy?.$modal?.msgSuccess?.(tip)
    dialogVisible.value = false
    getList()
  }).catch(err => {
    const msg = err?.response?.data?.msg || err?.message || '审批失败'
    proxy?.$modal?.msgError?.(msg)
  })
}

onMounted(() => {
  getList()
})

function formatDurationHours(minutes) {
  if (minutes == null || minutes === '') return '-'
  const hours = Number(minutes) / 60
  return Number.isFinite(hours) ? String(hours).replace(/\.0$/, '') : '-'
}
</script>

