<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>审批管理（管理员）</span>
      </template>

      <el-table :data="list" border style="width: 100%">
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="operator" label="审批人" width="120" />
        <el-table-column prop="applyNo" label="申请单号" width="160" />
        <el-table-column prop="result" label="审批结果" width="120" />
        <el-table-column prop="remark" label="备注" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="ManagerLog">
import { ref, onMounted } from 'vue'
import { listAllMyApprovalLogs } from '@/api/flight/application'

const list = ref([])

onMounted(() => {
  // 从数据库实时加载：当前登录人所有审批记录（一级+二级合并）
  listAllMyApprovalLogs()
    .then(res => {
      list.value = res?.rows || []
    })
    .catch(err => {
      // 避免页面静默失败
      console.error(err)
    })
})
</script>

