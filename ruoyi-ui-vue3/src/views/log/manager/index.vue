<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>审批日志（项目经理视角）</span>
      </template>

      <el-table :data="list" border style="width: 100%">
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="manager" label="项目经理" width="120" />
        <el-table-column prop="applyNo" label="申请单号" width="160" />
        <el-table-column prop="result" label="审批结果" width="120" />
        <el-table-column prop="remark" label="备注" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="ManagerLog">
import { ref, onMounted } from 'vue'

const list = ref([])

onMounted(() => {
  list.value = [
    {
      time: '2026-03-17 11:00:00',
      manager: 'pm01',
      applyNo: 'FLY-202603-001',
      result: '同意',
      remark: '通过飞行申请'
    }
  ]
})
</script>

