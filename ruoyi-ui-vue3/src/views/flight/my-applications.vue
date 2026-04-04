<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>我的飞行申请</span>
      </template>

      <el-form :inline="true" :model="queryParams" class="mb10">
        <el-form-item label="审批状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable>
            <el-option label="待项目经理(二级)" value="PENDING_LEVEL2" />
            <el-option label="待总部管理员(一级)" value="PENDING_LEVEL1" />
            <el-option label="两级已通过(可执行)" value="APPROVED" />
            <el-option label="已执行" value="EXECUTED" />
            <el-option label="已拒绝" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="getList">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          <span class="poll-hint">审批结果约每 12 秒自动刷新；切回浏览器标签时也会更新</span>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading">
        <el-table-column prop="taskInfoId" label="任务ID" min-width="120" />
        <el-table-column prop="applyReason" label="申请理由" min-width="200" show-overflow-tooltip />
        <el-table-column prop="planStartTime" label="计划时间" min-width="160" />
        <el-table-column label="预计时长(小时)" width="130">
          <template #default="scope">
            {{ formatDurationHours(scope.row.planDuration) }}
          </template>
        </el-table-column>
        <el-table-column prop="approverName" label="最近处理人" width="120" />
        <el-table-column label="状态" width="170">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 'APPROVED'" type="success">已通过·待执行</el-tag>
            <el-tag v-else-if="scope.row.status === 'EXECUTED'" type="info">已执行</el-tag>
            <el-tag v-else-if="scope.row.status === 'PENDING_LEVEL2'" type="warning">待项目经理</el-tag>
            <el-tag v-else-if="scope.row.status === 'PENDING_LEVEL1'" type="warning">待总部管理员</el-tag>
            <el-tag v-else-if="scope.row.status === 'REJECTED'" type="danger">已拒绝</el-tag>
            <el-tag v-else type="info">{{ scope.row.status || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="approveComment" label="最近意见" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="scope">
            <el-button
              v-if="scope.row.status === 'APPROVED'"
              type="primary"
              link
              @click="onExecute(scope.row)"
            >确认执行</el-button>
          </template>
        </el-table-column>
        <el-table-column prop="applyTime" label="申请时间" min-width="160" />
      </el-table>
      <pagination
        v-show="total > 0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </el-card>
  </div>
</template>

<script setup name="MyApplications">
import { ref, reactive, onMounted, onUnmounted, onActivated, onDeactivated, getCurrentInstance } from 'vue'
import { ElMessageBox, ElNotification } from 'element-plus'
import { listMyApplications, executeApplication } from '@/api/flight/application'

const { proxy } = getCurrentInstance()

const loading = ref(false)
const list = ref([])
const total = ref(0)
/** 用于轮询对比，仅在状态变化时桌面通知 */
const prevStatusById = ref(new Map())

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  status: ''
})

const POLL_MS = 12000
let pollTimer = null

function statusLabel(status) {
  const m = {
    APPROVED: '两级已通过，可确认执行',
    REJECTED: '已拒绝',
    PENDING_LEVEL1: '待总部管理员审批',
    PENDING_LEVEL2: '待项目经理审批',
    EXECUTED: '已执行'
  }
  return m[status] || status || '-'
}

function applyListAndMaybeNotify(rows, totalVal, silent) {
  const next = rows || []
  if (!silent && prevStatusById.value.size > 0) {
    for (const row of next) {
      const old = prevStatusById.value.get(row.id)
      if (old !== undefined && old !== row.status) {
        ElNotification({
          title: '审批进度更新',
          message: `${row.taskInfoId || row.id}：${statusLabel(row.status)}`,
          type: row.status === 'REJECTED' ? 'warning' : 'success',
          duration: 5000
        })
      }
    }
  }
  const m = new Map()
  for (const row of next) {
    m.set(row.id, row.status)
  }
  prevStatusById.value = m
  list.value = next
  total.value = totalVal || 0
}

function getList() {
  loading.value = true
  listMyApplications(queryParams)
    .then(res => {
      applyListAndMaybeNotify(res.rows, res.total, false)
    })
    .finally(() => {
      loading.value = false
    })
}

function silentRefresh() {
  listMyApplications(queryParams)
    .then(res => {
      applyListAndMaybeNotify(res.rows, res.total, false)
    })
    .catch(() => {})
}

function startPoll() {
  stopPoll()
  pollTimer = window.setInterval(() => {
    if (document.visibilityState === 'visible') {
      silentRefresh()
    }
  }, POLL_MS)
}

function stopPoll() {
  if (pollTimer != null) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

function onVisibilityChange() {
  if (document.visibilityState === 'visible') {
    silentRefresh()
  }
}

function resetQuery() {
  queryParams.pageNum = 1
  queryParams.pageSize = 10
  queryParams.status = ''
  getList()
}

/** 主系统设备管理完整 URL（确认执行后直接整页跳转） */
function resolveMainWorkspaceOrigin() {
  try {
    const fromSession =
      typeof sessionStorage !== 'undefined' && sessionStorage.getItem('MAIN_WORKSPACE_ORIGIN')
    if (fromSession) return fromSession
  } catch (_) {
    /* ignore */
  }
  const fromEnv = import.meta.env.VITE_MAIN_WORKSPACE_ORIGIN
  if (fromEnv) return fromEnv
  // 从主系统侧栏 location 进若依时，Referer 常为主系统 origin（与若依同机不同端口时 hostname 一致）
  try {
    const ref = document.referrer
    if (ref) {
      const u = new URL(ref)
      if (
        (u.protocol === 'http:' || u.protocol === 'https:') &&
        u.hostname === window.location.hostname
      ) {
        return u.origin
      }
    }
  } catch (_) {
    /* ignore */
  }
  return 'http://localhost:5178'
}

function onExecute(row) {
  ElMessageBox.prompt('可选填写执行备注', '确认执行飞行任务', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPlaceholder: '备注（可空）'
  })
    .then(({ value }) => executeApplication(row.id, { approveComment: value || '' }))
    .then(() => {
      proxy.$modal.msgSuccess('已确认执行')
      const mainOrigin = resolveMainWorkspaceOrigin()
      window.location.replace(`${mainOrigin}/device?pilotUnlock=1`)
    })
    .catch(() => {})
}

onMounted(() => {
  getList()
  startPoll()
  document.addEventListener('visibilitychange', onVisibilityChange)
})

onUnmounted(() => {
  stopPoll()
  document.removeEventListener('visibilitychange', onVisibilityChange)
})

// keep-alive：离开页停轮询，回来立刻拉一次并恢复轮询
onActivated(() => {
  getList()
  startPoll()
})

onDeactivated(() => {
  stopPoll()
})

function formatDurationHours(minutes) {
  if (minutes == null || minutes === '') return '-'
  const hours = Number(minutes) / 60
  return Number.isFinite(hours) ? String(hours).replace(/\.0$/, '') : '-'
}
</script>

<style scoped>
.poll-hint {
  margin-left: 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  vertical-align: middle;
}
</style>

