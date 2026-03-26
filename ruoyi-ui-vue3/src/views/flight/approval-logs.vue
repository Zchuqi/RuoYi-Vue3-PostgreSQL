<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>审批日志（项目经理）</span>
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

<script setup name="FlightApprovalLogs">
import { ref, onMounted } from 'vue'
import { listManagerApprovalLogs } from '@/api/flight/application'

const list = ref([])

onMounted(() => {
  listManagerApprovalLogs()
    .then(res => {
      list.value = res?.rows || []
    })
    .catch(err => {
      console.error(err)
    })
})
</script>

