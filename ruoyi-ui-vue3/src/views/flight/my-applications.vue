<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>我的飞行申请</span>
      </template>

      <el-form :inline="true" :model="queryParams" class="mb10">
        <el-form-item label="审批状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable>
            <el-option label="待审批" value="PENDING" />
            <el-option label="已通过" value="APPROVED" />
            <el-option label="已拒绝" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="getList">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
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
        <el-table-column prop="approverName" label="审批人" width="120" />
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 'APPROVED'" type="success">已通过</el-tag>
            <el-tag v-else-if="scope.row.status === 'PENDING'" type="warning">待审批</el-tag>
            <el-tag v-else-if="scope.row.status === 'REJECTED'" type="danger">已拒绝</el-tag>
            <el-tag v-else type="info">未知</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="approveComment" label="审批意见" min-width="180" show-overflow-tooltip />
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
import { ref, reactive, onMounted, onActivated } from 'vue'
import { listMyApplications } from '@/api/flight/application'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  status: ''
})

function getList() {
  loading.value = true
  listMyApplications(queryParams)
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
  queryParams.status = ''
  getList()
}

onMounted(() => {
  getList()
})

// keep-alive 组件再次激活时刷新一次列表，保证提交后切回“我的申请”就能看到最新数据
onActivated(() => {
  getList()
})

function formatDurationHours(minutes) {
  if (minutes == null || minutes === '') return '-'
  const hours = Number(minutes) / 60
  return Number.isFinite(hours) ? String(hours).replace(/\.0$/, '') : '-'
}
</script>

