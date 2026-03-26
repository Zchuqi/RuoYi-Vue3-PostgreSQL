<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>日志管理</span>
      </template>

      <el-table :data="list" border style="width: 100%">
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column prop="applyNo" label="申请单号" width="160" />
        <el-table-column prop="result" label="操作结果" width="120" />
        <el-table-column prop="remark" label="备注" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="OperationsLog">
import { ref, onMounted } from 'vue'
import { listAllOperationsLogs } from '@/api/flight/application'

const list = ref([])

onMounted(() => {
  listAllOperationsLogs()
    .then(res => {
      list.value = res?.rows || []
    })
    .catch(err => {
      console.error(err)
    })
})
</script>

