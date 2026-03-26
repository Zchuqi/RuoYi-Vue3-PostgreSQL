<template>
  <div class="app-container home">
    <el-row :gutter="20">
      <el-col :sm="24" :lg="24">
        <h2 class="home-title">后台管理系统首页</h2>
        <p class="home-subtitle">
          欢迎使用后台管理系统，请从下方功能入口快速进入常用业务模块。
        </p>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="card-row">
      <el-col
        v-for="card in systemCards"
        :key="card.path"
        :xs="24"
        :sm="12"
        :md="8"
        :lg="6"
        class="card-item"
      >
        <el-card shadow="hover" class="click-card" @click="goPage(card.path)">
          <h3>{{ card.title }}</h3>
          <p>{{ card.desc }}</p>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup name="Index">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import usePermissionStore from '@/store/modules/permission'

const router = useRouter()
const permissionStore = usePermissionStore()

const systemCards = computed(() => {
  const sidebar = permissionStore.sidebarRouters || []
  // 找到“系统管理”根菜单（根据 path 或标题匹配）
  const systemRoot = sidebar.find(
    (r) => r.path === '/system' || r.meta?.title === '系统管理'
  )
  if (!systemRoot || !systemRoot.children) return []

  const cards = []

  const descMap = {
    '/system/user': '维护系统用户信息、重置密码、启用停用账号等。',
    '/system/role': '配置角色及权限范围，控制不同人员可访问的功能。',
    '/system/dept': '维护组织架构信息，支持多级部门和数据权限划分。',
    '/system/menu': '配置左侧菜单与页面路由，控制系统功能入口。',
    '/system/post': '维护系统岗位信息，配置岗位与角色、用户关联。',
    '/system/flight/apply': '飞行员提交申请 → 项目经理(二级) → 总部管理员(一级) 依次通过后可执行。',
    '/system/flight/my': '查看本人申请；状态为「已通过·待执行」时可点确认执行。',
    '/system/flight/approve': '项目经理处理二级待办，总部审批员处理一级待办（需角色与部门树匹配）。',
    '/system/log/admin': '查看所有用户在系统中的操作日志。',
    '/system/log/manager': '查看项目经理的审批相关日志。',
    '/system/log/pilot': '查看当前飞行员自己的操作记录。'
  }

  // 规范化路径：支持相对/绝对
  const normalize = (base, sub) => {
    if (!sub) return base
    if (sub.startsWith('/')) return sub
    if (!base) return `/${sub}`.replace(/\/+/g, '/')
    return `${base.replace(/\/+$/, '')}/${sub}`.replace(/\/+/g, '/')
  }

  systemRoot.children.forEach((child) => {
    if (child.hidden) return

    const hasChildren = Array.isArray(child.children) && child.children.length > 0

    // 对于有子菜单的（飞行管理、日志管理等），在首页按子菜单生成卡片
    if (hasChildren) {
      child.children.forEach((sub) => {
        if (sub.hidden) return
        const base = normalize(systemRoot.path || '', child.path || '')
        const fullPath = normalize(base, sub.path || '')
        cards.push({
          title: sub.meta?.title || sub.name,
          path: fullPath,
          desc: descMap[fullPath] || ''
        })
      })
    } else {
      const fullPath = normalize(systemRoot.path || '', child.path || '')
      cards.push({
        title: child.meta?.title || child.name,
        path: fullPath,
        desc: descMap[fullPath] || ''
      })
    }
  })

  return cards
})

function goPage(path) {
  router.push(path)
}
</script>

<style scoped lang="scss">
.home {
  font-family: "open sans", "Helvetica Neue", Helvetica, Arial, sans-serif;
  font-size: 13px;
  color: #676a6c;
  overflow-x: hidden;

  .home-title {
    margin: 10px 0 5px;
    font-size: 26px;
    font-weight: 500;
  }

  .home-subtitle {
    margin: 0 0 20px;
    color: #999;
    font-size: 14px;
  }

  .card-row {
    margin-top: 10px;
  }

  .card-item {
    margin-bottom: 20px;
  }

  .click-card {
    cursor: pointer;
    transition: all 0.2s;

    h3 {
      margin: 0 0 8px;
      font-size: 18px;
      font-weight: 500;
    }

    p {
      margin: 0;
      color: #909399;
      line-height: 1.6;
    }

    &:hover {
      transform: translateY(-2px);
    }
  }
}
</style>