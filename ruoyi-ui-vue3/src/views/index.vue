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
        :key="card.key"
        :xs="24"
        :sm="12"
        :md="8"
        :lg="6"
        class="card-item"
      >
        <el-card shadow="hover" class="click-card" @click="goPage(card)">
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
import { collectSidebarMenuTargets, isHomeSidebarEntry } from '@/utils/sidebarMenu'
import { isExternal } from '@/utils/validate'

const router = useRouter()
const permissionStore = usePermissionStore()

const descMap = {
  '/system/user': '维护系统用户信息、重置密码、启用停用账号等。',
  '/system/role': '配置角色及权限范围，控制不同人员可访问的功能。',
  '/system/dept': '维护组织架构信息，支持多级部门和数据权限划分。',
  '/system/menu': '配置左侧菜单与页面路由，控制系统功能入口。',
  '/system/post': '维护系统岗位信息，配置岗位与角色、用户关联。',
  '/system/flight/submit': '提交飞行申请，按流程进入审批。',
  '/system/flight/my-applications': '查看本人申请；状态为「已通过·待执行」时可确认执行。',
  '/system/flight/approval-list': '待审批与审批相关列表入口。',
  '/system/log': '查看业务操作相关记录（与系统管理并列入口）。',
  '/system/log/approval-admin': '管理员查看审批类记录。',
  '/system/log/admin': '查看所有用户在系统中的操作日志。',
  '/system/log/manager': '查看项目经理的审批相关日志。',
  '/system/log/pilot': '查看当前飞行员自己的操作记录。'
}

const systemCards = computed(() => {
  const sidebar = permissionStore.sidebarRouters || []
  const items = collectSidebarMenuTargets(sidebar).filter(
    (it) => !isHomeSidebarEntry({ path: it.path, title: it.title })
  )
  const seen = new Set()
  return items
    .filter((it) => {
      if (!it.path || seen.has(it.path)) return false
      seen.add(it.path)
      return true
    })
    .map((it, i) => ({
      key: `${it.path}::${it.title}::${i}`,
      title: it.title,
      path: it.path,
      query: it.query,
      desc: descMap[it.path] || ''
    }))
})

function goPage(card) {
  if (!card) return
  const path = typeof card === 'string' ? card : card.path
  if (isExternal(path)) {
    window.open(path)
    return
  }
  const q = typeof card === 'object' ? card.query : null
  if (q) {
    try {
      const query = typeof q === 'string' ? JSON.parse(q) : q
      router.push({ path, query })
      return
    } catch (e) {
      router.push(path)
      return
    }
  }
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
