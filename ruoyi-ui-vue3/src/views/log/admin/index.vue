<template>
  <div class="app-container">
    <el-card>
      <template #header>
        <span>系统日志（管理员视角）</span>
      </template>

      <el-table :data="list" border style="width: 100%">
        <el-table-column prop="time" label="时间" width="180" />
        <el-table-column prop="user" label="用户" width="120" />
        <el-table-column prop="role" label="角色" width="120" />
        <el-table-column prop="module" label="模块" width="150" />
        <el-table-column prop="action" label="操作内容" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="AdminLog">
import { ref, onMounted } from 'vue'

const list = ref([])

onMounted(() => {
  list.value = [
    {
      time: '2026-03-17 10:00:00',
      user: 'admin',
      role: '管理员',
      module: '登录',
      action: '登录系统'
    }
  ]
})
</script>

