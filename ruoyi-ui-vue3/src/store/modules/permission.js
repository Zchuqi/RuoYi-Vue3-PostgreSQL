import auth from '@/plugins/auth'
import router, { constantRoutes, dynamicRoutes } from '@/router'
import { getRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'
import useUserStore from '@/store/modules/user'

/**
 * 只做审批、不提交/不查本人台账的角色：侧栏/首页隐藏「飞行申请提交」「我的申请」，仅保留「待审批/审批列表」等。
 * 须与 sys_role.role_key、application.yml ruoyi.flightApproval 一致；常见二级键为 project_manager，不少库命名为 manager。
 */
const ROLES_HIDE_FLIGHT_APPLICANT_MENUS = ['hq_admin', 'project_manager', 'manager', 'admin']

function joinMenuPath(parentPath, pathSeg) {
  if (!pathSeg) return parentPath || ''
  if (pathSeg.startsWith('/')) return pathSeg.replace(/\/+/g, '/')
  const base = (parentPath || '').replace(/\/+$/, '')
  return `${base}/${pathSeg}`.replace(/\/+/g, '/')
}

/** 是否在飞行模块下（避免误隐藏其它业务里名叫 submit 的菜单） */
function isUnderFlightPath(fullPath) {
  return /\/flight(\/|$)/.test(fullPath || '')
}

function normComp(c) {
  return typeof c === 'string' ? c.replace(/\\/g, '/') : ''
}

function isFlightSubmitMenuRoute(route, fullPath) {
  if (!route || route.hidden) return false
  const title = route.meta?.title || ''
  if (title === '飞行申请提交' || (title.includes('飞行') && title.includes('提交'))) return true
  const comp = normComp(route.component)
  if (comp.includes('flight/submit')) return true
  if (!isUnderFlightPath(fullPath) && !comp.includes('flight/')) return false
  const seg = (route.path || '').split('/').filter(Boolean).pop() || ''
  if (seg === 'submit') return true
  const n = (route.name || '').replace(/[-_]/g, '').toLowerCase()
  if (n === 'flightsubmit' || n.includes('flightsubmit')) return true
  return (fullPath || '').includes('/flight/submit')
}

function isFlightMyApplicationsMenuRoute(route, fullPath) {
  if (!route || route.hidden) return false
  const title = route.meta?.title || ''
  if (title.includes('我的申请') || title.includes('我的飞行申请')) return true
  const comp = normComp(route.component)
  if (comp.includes('flight/my-applications') || /flight\/my(\/|$)/i.test(comp)) return true
  const seg = (route.path || '').split('/').filter(Boolean).pop() || ''
  if (seg === 'my-applications') return true
  if (seg === 'my' && (isUnderFlightPath(fullPath) || comp.includes('flight/'))) return true
  const n = (route.name || '').replace(/[-_]/g, '').toLowerCase()
  if (n.includes('myapplications')) return true
  return (fullPath || '').includes('/flight/my-applications')
}

/** 对后端返回的菜单树打标隐藏（在 filterAsyncRouter 之前调用，三份拷贝都要处理） */
function hideFlightApplicantMenusForRestrictedRoles(routeList) {
  const raw = useUserStore().roles
  const roles = Array.isArray(raw) ? raw : raw != null ? Object.values(raw) : []
  const hide = ROLES_HIDE_FLIGHT_APPLICANT_MENUS.some((r) => roles.includes(r))
  if (!hide || !routeList || !routeList.length) return
  const walk = (list, parentPath = '') => {
    list.forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      if (isFlightSubmitMenuRoute(route, fullPath) || isFlightMyApplicationsMenuRoute(route, fullPath)) {
        route.hidden = true
      }
      if (route.children && route.children.length) {
        walk(route.children, fullPath)
      }
    })
  }
  walk(routeList)
}

function hideAdminUIMenus(routeList) {
  const walk = (list, parentPath = '') => {
    (list || []).forEach(route => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      const title = route.meta?.title || ''
      const comp = normComp(route.component)

      // 隐去：系统管理-菜单管理
      if (fullPath === '/system/menu' || title.includes('菜单管理') || comp.includes('system/menu')) {
        route.hidden = true
      }

      // 隐去：日志管理-我的操作（飞行员视角）
      if (fullPath === '/system/log/pilot' || title.includes('我的操作') && comp.includes('log/pilot')) {
        route.hidden = true
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath)
      }
    })
  }

  walk(routeList)
}

function hideSystemMenusForProjectManager(routeList) {
  const raw = useUserStore().roles
  const roles = Array.isArray(raw) ? raw : raw != null ? Object.values(raw) : []
  const hasL2 = roles.includes('project_manager') || roles.includes('manager')
  const hasL1 = roles.includes('hq_admin') || roles.includes('admin')
  // 仅对项目经理生效；管理员不走这个隐藏规则
  if (!hasL2 || hasL1) return

  const walk = (list, parentPath = '') => {
    ;(list || []).forEach(route => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      const title = route.meta?.title || ''
      const comp = normComp(route.component)

      const hideRoleMenu = fullPath === '/system/role' || title.includes('角色管理') || comp.includes('system/role')
      const hideMenuMenu = fullPath === '/system/menu' || title.includes('菜单管理') || comp.includes('system/menu')

      if (hideRoleMenu || hideMenuMenu) {
        route.hidden = true
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath)
      }
    })
  }
  walk(routeList)
}

/**
 * 强制隐藏：左侧“飞行管理”模块下的“日志管理”（后端菜单可能把它当成飞行子菜单下发）
 * 目的：避免和系统管理顶部的“日志管理”重复
 */
function hideFlightModuleLogMenus(routeList) {
  const walk = (list, parentPath = '') => {
    ;(list || []).forEach(route => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      const title = route.meta?.title || ''
      const comp = normComp(route.component)

      const isFlightModule = fullPath.includes('/flight') || comp.includes('flight/')
      // 只隐藏“日志管理”类入口（不要把“审批日志”子菜单也误杀）
      const isLogMenu = title === '日志管理' || title.includes('日志管理')

      if (isFlightModule && isLogMenu) {
        route.hidden = true
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath)
      }
    })
  }
  walk(routeList)
}

/**
 * 给“飞行管理”注入一个子菜单：“审批日志（项目经理）”
 * 条件：当前用户具备二级审批角色（project_manager/manager），且不具备一级角色（hq_admin/admin）
 */
function injectProjectManagerApprovalLogMenu(routeList) {
  const raw = useUserStore().roles
  const roles = Array.isArray(raw) ? raw : raw != null ? Object.values(raw) : []
  const hasL2 = roles.includes('project_manager') || roles.includes('manager')
  const hasL1 = roles.includes('hq_admin') || roles.includes('admin')
  if (!hasL2 || hasL1) return

  const walk = (list, parentPath = '') => {
    ;(list || []).forEach(route => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      const title = route.meta?.title || ''

      // 定位飞行管理父菜单
      const isFlightManagement = title.includes('飞行管理')

      if (isFlightManagement) {
        route.children = route.children || []
        const existing = route.children.find(c => (c.meta?.title || '').includes('审批日志'))
        if (existing) {
          // 兼容历史菜单：标题叫“审批日志”但路径可能是旧地址，统一改为可用的新地址
          existing.path = 'approval-logs'
          existing.component = existing.component || 'flight/approval-logs'
          existing.name = existing.name || 'FlightApprovalLogs'
          existing.meta = existing.meta || {}
          existing.meta.title = '审批日志'
          existing.meta.icon = existing.meta.icon || 'clipboard'
          existing.hidden = false
        } else {
          route.children.push({
            path: 'approval-logs',
            component: 'flight/approval-logs',
            name: 'FlightApprovalLogs',
            meta: { title: '审批日志', icon: 'clipboard' },
            hidden: false
          })
        }
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath)
      }
    })
  }

  walk(routeList)
}

function hideApprovalLogsForRoles(routeList) {
  const raw = useUserStore().roles
  const roles = Array.isArray(raw) ? raw : raw != null ? Object.values(raw) : []
  const hasL1 = roles.includes('hq_admin') || roles.includes('admin')
  const showApprovalAdmin = hasL1
  const showLogOperations = hasL1

  const walk = (list, parentPath = '') => {
    ;(list || []).forEach(route => {
      const segPath = route.path || ''
      const fullPath = joinMenuPath(parentPath, segPath)
      const title = route.meta?.title || ''

      // 旧的审批日志入口（保留在数据库里的模板/历史路径）一律隐藏
      const isOldApprovalLogs =
        /\/system\/log\/(manager|admin)$/.test(fullPath || '') ||
        /\/system\/log\/log\/(manager|admin)$/.test(fullPath || '') ||
        fullPath === '/system/log/manager' ||
        fullPath === '/system/log/admin' ||
        fullPath === '/system/log/log/manager' ||
        fullPath === '/system/log/log/admin'

      if (isOldApprovalLogs) {
        route.hidden = true
        return
      }

      // 新入口：审批管理（管理员）
      const isApprovalAdminRoute =
        /\/system\/log\/approval-admin$/.test(fullPath || '') ||
        fullPath === '/system/log/approval-admin'

      if (isApprovalAdminRoute) {
        route.hidden = !showApprovalAdmin
        route.meta = route.meta || {}
        route.meta.title = '审批管理（管理员）'
        route.meta.icon = route.meta.icon || 'clipboard'
      }

      // 新入口：日志管理（全部操作）
      const isLogOperationsRoute = fullPath === '/system/log' || /\/system\/log$/.test(fullPath || '')
      if (isLogOperationsRoute) {
        route.hidden = !showLogOperations
        route.meta = route.meta || {}
        route.meta.title = '日志管理'
        route.meta.icon = route.meta.icon || 'clipboard'
      }

      // 防止动态菜单里出现“审批管理”文字但路径不是我们新的 approval-admin
      if (title.includes('审批管理') && !isApprovalAdminRoute) {
        route.hidden = true
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath)
      }
    })
  }
  walk(routeList)
}

// 匹配views里面所有的.vue文件
const modules = import.meta.glob('./../../views/**/*.vue')

const usePermissionStore = defineStore(
  'permission',
  {
    state: () => ({
      routes: [],
      addRoutes: [],
      defaultRoutes: [],
      topbarRouters: [],
      sidebarRouters: []
    }),
    actions: {
      setRoutes(routes) {
        this.addRoutes = routes
        this.routes = constantRoutes.concat(routes)
      },
      setDefaultRoutes(routes) {
        this.defaultRoutes = constantRoutes.concat(routes)
      },
      setTopbarRoutes(routes) {
        this.topbarRouters = routes
      },
      setSidebarRouters(routes) {
        this.sidebarRouters = routes
      },
      generateRoutes(roles) {
        return new Promise(resolve => {
          // 向后端请求路由数据
          getRouters().then(res => {
            const sdata = JSON.parse(JSON.stringify(res.data))
            const rdata = JSON.parse(JSON.stringify(res.data))
            const defaultData = JSON.parse(JSON.stringify(res.data))
            hideFlightApplicantMenusForRestrictedRoles(sdata)
            hideFlightApplicantMenusForRestrictedRoles(rdata)
            hideFlightApplicantMenusForRestrictedRoles(defaultData)
            // 隐去若依后台里不需要对外展示的管理入口/模板页面
            hideAdminUIMenus(sdata)
            hideAdminUIMenus(rdata)
            hideAdminUIMenus(defaultData)
            // 项目经理侧：隐藏不需要也无权限的系统管理入口
            hideSystemMenusForProjectManager(sdata)
            hideSystemMenusForProjectManager(rdata)
            hideSystemMenusForProjectManager(defaultData)
            // 删除：飞行管理下面的“日志管理”（避免和系统管理重复）
            hideFlightModuleLogMenus(sdata)
            hideFlightModuleLogMenus(rdata)
            hideFlightModuleLogMenus(defaultData)
            // 注入：项目经理“飞行管理”下的“审批日志”子菜单
            injectProjectManagerApprovalLogMenu(sdata)
            injectProjectManagerApprovalLogMenu(rdata)
            injectProjectManagerApprovalLogMenu(defaultData)
            const sidebarRoutes = filterAsyncRouter(sdata)
            const rewriteRoutes = filterAsyncRouter(rdata, false, true)
            const defaultRoutes = filterAsyncRouter(defaultData)
            const asyncRoutes = filterDynamicRoutes(dynamicRoutes)
            asyncRoutes.forEach(route => { router.addRoute(route) })
            this.setRoutes(rewriteRoutes)
            const combinedSidebar = constantRoutes.concat(sidebarRoutes)
            hideApprovalLogsForRoles(combinedSidebar)
            this.setSidebarRouters(combinedSidebar)
            this.setDefaultRoutes(sidebarRoutes)
            this.setTopbarRoutes(defaultRoutes)
            resolve(rewriteRoutes)
          })
        })
      }
    }
  })

// 遍历后台传来的路由字符串，转换为组件对象
function filterAsyncRouter(asyncRouterMap, lastRouter = false, type = false) {
  return asyncRouterMap.filter(route => {
    if (type && route.children) {
      route.children = filterChildren(route.children)
    }
    if (route.component) {
      // Layout ParentView 组件特殊处理
      if (route.component === 'Layout') {
        route.component = Layout
      } else if (route.component === 'ParentView') {
        route.component = ParentView
      } else if (route.component === 'InnerLink') {
        route.component = InnerLink
      } else {
        route.component = loadView(route.component)
      }
    }
    if (route.children != null && route.children && route.children.length) {
      route.children = filterAsyncRouter(route.children, route, type)
    } else {
      delete route['children']
      delete route['redirect']
    }
    return true
  })
}

function filterChildren(childrenMap, lastRouter = false) {
  var children = []
  childrenMap.forEach((el, index) => {
    if (el.children && el.children.length) {
      if (el.component === 'ParentView' && !lastRouter) {
        el.children.forEach(c => {
          c.path = el.path + '/' + c.path
          if (c.children && c.children.length) {
            children = children.concat(filterChildren(c.children, c))
            return
          }
          children.push(c)
        })
        return
      }
    }
    if (lastRouter) {
      el.path = lastRouter.path + '/' + el.path
      if (el.children && el.children.length) {
        children = children.concat(filterChildren(el.children, el))
        return
      }
    }
    children = children.concat(el)
  })
  return children
}

// 动态路由遍历，验证是否具备权限
export function filterDynamicRoutes(routes) {
  const res = []
  routes.forEach(route => {
    if (route.permissions) {
      if (auth.hasPermiOr(route.permissions)) {
        res.push(route)
      }
    } else if (route.roles) {
      if (auth.hasRoleOr(route.roles)) {
        res.push(route)
      }
    }
  })
  return res
}

export const loadView = (view) => {
  let res;
  for (const path in modules) {
    const dir = path.split('views/')[1].split('.vue')[0];
    if (dir === view) {
      res = () => modules[path]();
    }
  }
  return res;
}

export default usePermissionStore
