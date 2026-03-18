<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>我的操作（飞行员视角）</span>
      </template>

      <el-table :data="list" border style="width: 100%">
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="pilot" label="飞行员" width="120" />
        <el-table-column prop="type" label="操作类型" width="140" />
        <el-table-column prop="detail" label="详情" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="PilotLog">
import { ref, onMounted } from 'vue'

const list = ref([])

onMounted(() => {
  list.value = [
    {
      time: '2026-03-17 09:30:00',
      pilot: 'pilot01',
      type: '提交申请',
      detail: '提交飞行申请 FLY-202603-001'
    }
  ]
})
</script>

