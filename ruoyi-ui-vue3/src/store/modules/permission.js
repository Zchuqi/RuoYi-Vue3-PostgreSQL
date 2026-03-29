import auth from '@/plugins/auth'
import router, { constantRoutes, dynamicRoutes } from '@/router'
import { getRouters } from '@/api/menu'
import Layout from '@/layout/index'
import ParentView from '@/components/ParentView'
import InnerLink from '@/layout/components/InnerLink'
import useUserStore from '@/store/modules/user'

function normalizeRolesList() {
  const raw = useUserStore().roles
  return Array.isArray(raw) ? raw : raw != null ? Object.values(raw) : []
}

/**
 * 一级管理员：与 admin / 总部管理员一致；含「超级权限」账号（如 SSO 映射的 binbat 与 admin 同级）。
 */
function isLevel1Admin() {
  const roles = normalizeRolesList()
  if (roles.includes('hq_admin') || roles.includes('admin')) return true
  const perms = useUserStore().permissions || []
  return Array.isArray(perms) && perms.includes('*:*:*')
}

/** 二级：项目经理（不含一级） */
function isLevel2ProjectManager() {
  if (isLevel1Admin()) return false
  const roles = normalizeRolesList()
  return roles.includes('project_manager') || roles.includes('manager')
}

/** 三级：飞行员（不含一、二级）；兼容 role_key、中文角色名、带后缀命名 */
function isLevel3Pilot() {
  if (isLevel1Admin() || isLevel2ProjectManager()) return false
  const raw = normalizeRolesList().map((r) => String(r || '').trim())
  const lower = raw.map((r) => r.toLowerCase())
  if (lower.some((r) => r === 'pilot' || r === 'flyer' || r.endsWith('_pilot') || r.includes('pilot'))) return true
  return raw.some((r) => r.includes('飞行员'))
}

/**
 * 所有登录用户：去掉若依默认「系统管理」里不应出现的模块（与三套参考图一致，不删库仅前端裁剪）。
 */
function hideGlobalRuoYiSystemManagementNoise(routeList) {
  if (!routeList?.length) return
  const walk = (list, parentPath = '') => {
    ;(list || []).forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '').replace(/\\/g, '/')
      const title = route.meta?.title || ''
      const comp = normComp(route.component)
      const p = fullPath.replace(/\/+/g, '/')

      const inSystemBranch = p.startsWith('/system') && !p.startsWith('/system/log/approval-admin')
      if (inSystemBranch) {
        const noise =
          p.includes('/system/dict') ||
          title.includes('字典管理') ||
          comp.includes('system/dict')
        const noise2 =
          p.includes('/system/config') ||
          title.includes('参数设置') ||
          comp.includes('system/config')
        const noise3 =
          p.includes('/system/notice') ||
          title.includes('通知公告') ||
          comp.includes('system/notice')
        const noise4 =
          p.includes('/system/operlog') ||
          title.includes('操作日志') ||
          comp.includes('system/operlog')
        const noise5 =
          p.includes('/system/logininfor') ||
          title.includes('登录日志') ||
          comp.includes('system/logininfor')
        const noise6 =
          p.includes('/system/online') ||
          title.includes('在线用户') ||
          comp.includes('system/online')
        if (noise || noise2 || noise3 || noise4 || noise5 || noise6) {
          route.hidden = true
        }
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath)
      }
    })
  }
  walk(routeList)
}

/**
 * 一级 / 二级：系统管理下仅保留用户、角色(仅一级)、部门、岗位（与参考图一致）。
 */
function enforceSystemManagementWhitelistL1L2(routeList) {
  if (!isLevel1Admin() && !isLevel2ProjectManager()) return
  const l2 = isLevel2ProjectManager()

  const walk = (list, parentPath = '') => {
    ;(list || []).forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '').replace(/\\/g, '/')
      const title = route.meta?.title || ''
      const comp = normComp(route.component)
      const p = fullPath.replace(/\/+/g, '/')

      const isDirectSystemChild =
        /^\/system\/(user|role|dept|post|menu|dict|config|notice|operlog|logininfor|online)(\/|$)/.test(p) ||
        (p.startsWith('/system/') &&
          (comp.includes('system/user') ||
            comp.includes('system/role') ||
            comp.includes('system/dept') ||
            comp.includes('system/post') ||
            comp.includes('system/menu') ||
            comp.includes('system/dict') ||
            comp.includes('system/config') ||
            comp.includes('system/notice')))

      if (isDirectSystemChild) {
        const allowUser = p.includes('/system/user') || comp.includes('system/user')
        const allowRole = !l2 && (p.includes('/system/role') || comp.includes('system/role'))
        const allowDept = p.includes('/system/dept') || comp.includes('system/dept')
        const allowPost = p.includes('/system/post') || comp.includes('system/post')
        const allowed = allowUser || allowRole || allowDept || allowPost
        if (!allowed) {
          route.hidden = true
        }
      }

      if (l2 && (p.includes('/system/role') || title.includes('角色管理') || comp.includes('system/role'))) {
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
 * 子树内是否有「飞行管理」（菜单常挂在「系统管理」下，path 为 /flight 时 join 后 fullPath 为 /flight，不能把父级整棵 hidden）。
 */
function routeSubtreeContainsFlightManagement(route) {
  if (!route) return false
  const title = route.meta?.title || ''
  const pathSeg = (route.path || '').replace(/\\/g, '/')
  const comp = typeof route.component === 'string' ? route.component.replace(/\\/g, '/') : ''
  if (title.includes('飞行管理')) return true
  if (/(^|\/)flight(\/|$)/i.test(pathSeg)) return true
  if (comp.includes('flight/')) return true
  return (route.children || []).some((c) => routeSubtreeContainsFlightManagement(c))
}

/**
 * 三级飞行员：不展示「系统管理」里无权限的项；若飞行管理挂在系统管理下，保留外壳与飞行子树。
 */
function hideSystemManagementForPilot(routeList) {
  if (!isLevel3Pilot()) return
  const walk = (list, parentPath = '') => {
    ;(list || []).forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '').replace(/\\/g, '/')
      const title = route.meta?.title || ''
      const p = fullPath.replace(/\/+/g, '/')

      const isSystemRoot =
        title.includes('系统管理') ||
        (route.path === 'system' && !p.includes('flight')) ||
        p === '/system'

      const keepSystemBranchForFlight = routeSubtreeContainsFlightManagement(route)

      if (isSystemRoot && !keepSystemBranchForFlight) {
        route.hidden = true
      }

      if (p.startsWith('/system') && !p.includes('/flight') && !(keepSystemBranchForFlight && (p === '/system' || title.includes('系统管理')))) {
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
 * 按一级 / 二级 / 三级裁剪「飞行管理」子菜单（白名单逻辑；为「飞行管理没了」提问前的实现）。
 */
function enforceFlightManagementTierMenus(routeList) {
  const l1 = isLevel1Admin()
  const l2 = isLevel2ProjectManager()
  const l3 = isLevel3Pilot()
  if (!l1 && !l2 && !l3) return

  const walk = (list, parentPath = '', underFlight = false) => {
    ;(list || []).forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '').replace(/\\/g, '/')
      const title = route.meta?.title || ''
      const comp = normComp(route.component)
      const p = fullPath.replace(/\/+/g, '/')
      const uf =
        underFlight ||
        title.includes('飞行管理') ||
        /(^|\/)flight(\/|$)/i.test(p) ||
        comp.includes('flight/')

      const isLeafLike =
        uf &&
        route.meta?.title &&
        comp &&
        !['Layout', 'ParentView'].includes(route.component) &&
        typeof route.component === 'string'

      if (
        uf &&
        (isLeafLike ||
          title.includes('待审批') ||
          title.includes('待申请') ||
          title.includes('审批日志') ||
          title.includes('飞行申请') ||
          title.includes('我的申请'))
      ) {
        const isApprovalList =
          title.includes('待审批') ||
          title.includes('待申请') ||
          (title.includes('列表') && (title.includes('审批') || title.includes('申请')) && !title.includes('我的申请')) ||
          p.includes('approval-list') ||
          p.includes('approvallist') ||
          /flight\/approval-list/i.test(comp)
        const isApprovalLog =
          title.includes('审批日志') ||
          p.includes('approval-logs') ||
          /flight\/approval-logs/i.test(comp)
        const isSubmit = isFlightSubmitMenuRoute(route, p) || /flight\/submit/i.test(comp)
        const isMyApp = isFlightMyApplicationsMenuRoute(route, p) || /flight\/my-applications/i.test(comp)

        let keep = false
        if (l1) {
          keep = isApprovalList && !isApprovalLog && !isSubmit && !isMyApp
        } else if (l2) {
          keep = isApprovalList || isApprovalLog
        } else if (l3) {
          keep = isSubmit || isMyApp
        }

        const isFlightNoise = isSubmit || isMyApp || isApprovalList || isApprovalLog || /flight\//i.test(comp)
        if (isFlightNoise && !keep) {
          route.hidden = true
        }
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath, uf)
      }
    })
  }
  walk(routeList)
}

/**
 * 去掉若依脚手架默认菜单（官网外链、系统监控、系统工具等），避免融合后仍像初始版。
 */
function stripRuoYiDefaultNoiseMenus(routeList) {
  if (!routeList?.length) return
  const walk = (list, parentPath = '') => {
    ;(list || []).forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      const title = route.meta?.title || ''
      const link = (route.meta && route.meta.link) || ''
      const comp = normComp(route.component)
      const pathBlob = `${fullPath} ${route.path || ''} ${link}`.toLowerCase()

      const externalNoise =
        /ruoyi\.vip|doc\.ruoyi|www\.ruoyi|gitee\.com\/y_project\/ruoyi|github\.com\/y_project\/ruoyi|beian\.miit\.gov\.cn/i.test(
          pathBlob
        )
      const titleNoise =
        /若依官网|若依文档|授权文件|在线文档|源码地址|前置\.iconfont|表单构建|代码生成介绍|系统接口/i.test(title)

      const p = fullPath.replace(/\\/g, '/')
      const firstSeg = p.replace(/^\/+/, '').split('/')[0] || ''
      const toolOrMonitor = firstSeg === 'monitor' || firstSeg === 'tool'

      const isInnerLink = comp === 'InnerLink' || comp.toLowerCase().includes('innerlink')
      if (toolOrMonitor || titleNoise || externalNoise || (isInnerLink && (externalNoise || titleNoise))) {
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
  const hide =
    ROLES_HIDE_FLIGHT_APPLICANT_MENUS.some((r) => roles.includes(r)) || isLevel1Admin()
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
  const hasL1 = isLevel1Admin()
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
 * 仅隐藏「系统管理」目录下的「日志管理」子树（若依默认 menu 108 及操作/登录日志等），
 * 不影响与「系统管理」并列的顶层「日志管理」（如静态路由 /system/log）。
 */
function hideSystemManagementNestedLogMenu(routeList) {
  const toAbs = (p) => {
    let s = (p || '').replace(/\\/g, '/').replace(/\/+/g, '/')
    if (!s) return ''
    return s.startsWith('/') ? s : `/${s}`
  }
  const walk = (list, parentPath = '', insideSystemManagement = false) => {
    ;(list || []).forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      const title = route.meta?.title || ''
      const abs = toAbs(fullPath)

      const isSystemDir = title.includes('系统管理')
      const nextInside = insideSystemManagement || isSystemDir

      if (insideSystemManagement) {
        const isLogBranch =
          abs.startsWith('/system/log') && !abs.includes('approval-admin')
        const isLogTitle =
          title === '日志管理' ||
          (title.includes('日志管理') &&
            !title.includes('审批管理') &&
            !title.includes('审批日志'))
        if (isLogBranch || isLogTitle) {
          route.hidden = true
        }
      }

      if (route.children && route.children.length) {
        walk(route.children, fullPath, nextInside)
      }
    })
  }
  walk(routeList, '', false)
}

/**
 * 隐藏「飞行管理」下的「日志管理」类重复入口（按父级标题或路径识别）
 */
function hideFlightModuleLogMenus(routeList) {
  const walk = (list, parentPath = '', underFlightManagement = false) => {
    ;(list || []).forEach((route) => {
      const fullPath = joinMenuPath(parentPath, route.path || '')
      const title = route.meta?.title || ''
      const comp = normComp(route.component)

      const isFlightMgmtDir = title.includes('飞行管理')
      const isFlightPath = /(^|\/)flight(\/|$)/i.test((fullPath || '').replace(/\\/g, '/')) || comp.includes('flight/')
      const inFlightSubtree = underFlightManagement || isFlightMgmtDir

      const isLogMenu =
        title === '日志管理' ||
        (title.includes('日志管理') && !title.includes('审批日志'))
      const isAllOperationsLogPage = comp.includes('log/all')

      if ((inFlightSubtree || (isFlightPath && isAllOperationsLogPage)) && (isLogMenu || isAllOperationsLogPage)) {
        route.hidden = true
      }

      const childUnderFlight = underFlightManagement || isFlightMgmtDir
      if (route.children && route.children.length) {
        walk(route.children, fullPath, childUnderFlight)
      }
    })
  }
  walk(routeList, '', false)
}

/**
 * 给“飞行管理”注入一个子菜单：“审批日志（项目经理）”
 * 条件：当前用户具备二级审批角色（project_manager/manager），且不具备一级角色（hq_admin/admin）
 */
function injectProjectManagerApprovalLogMenu(routeList) {
  const raw = useUserStore().roles
  const roles = Array.isArray(raw) ? raw : raw != null ? Object.values(raw) : []
  const hasL2 = roles.includes('project_manager') || roles.includes('manager')
  const hasL1 = isLevel1Admin()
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
  const hasL1 = isLevel1Admin()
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
        return new Promise((resolve, reject) => {
          // 向后端请求路由数据
          getRouters().then(res => {
            const sdata = JSON.parse(JSON.stringify(res.data))
            const rdata = JSON.parse(JSON.stringify(res.data))
            const defaultData = JSON.parse(JSON.stringify(res.data))
            stripRuoYiDefaultNoiseMenus(sdata)
            stripRuoYiDefaultNoiseMenus(rdata)
            stripRuoYiDefaultNoiseMenus(defaultData)
            hideGlobalRuoYiSystemManagementNoise(sdata)
            hideGlobalRuoYiSystemManagementNoise(rdata)
            hideGlobalRuoYiSystemManagementNoise(defaultData)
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
            hideSystemManagementNestedLogMenu(sdata)
            hideSystemManagementNestedLogMenu(rdata)
            hideSystemManagementNestedLogMenu(defaultData)
            // 注入：项目经理“飞行管理”下的“审批日志”子菜单
            injectProjectManagerApprovalLogMenu(sdata)
            injectProjectManagerApprovalLogMenu(rdata)
            injectProjectManagerApprovalLogMenu(defaultData)
            enforceSystemManagementWhitelistL1L2(sdata)
            enforceSystemManagementWhitelistL1L2(rdata)
            enforceSystemManagementWhitelistL1L2(defaultData)
            hideSystemManagementForPilot(sdata)
            hideSystemManagementForPilot(rdata)
            hideSystemManagementForPilot(defaultData)
            enforceFlightManagementTierMenus(sdata)
            enforceFlightManagementTierMenus(rdata)
            enforceFlightManagementTierMenus(defaultData)
            const sidebarRoutes = filterAsyncRouter(sdata)
            const rewriteRoutes = filterAsyncRouter(rdata, false, true)
            const defaultRoutes = filterAsyncRouter(defaultData)
            const asyncRoutes = filterDynamicRoutes(dynamicRoutes)
            asyncRoutes.forEach(route => { router.addRoute(route) })
            this.setRoutes(rewriteRoutes)
            const combinedSidebar = constantRoutes.concat(sidebarRoutes)
            hideApprovalLogsForRoles(combinedSidebar)
            hideSystemManagementNestedLogMenu(combinedSidebar)
            hideFlightModuleLogMenus(combinedSidebar)
            hideGlobalRuoYiSystemManagementNoise(combinedSidebar)
            hideSystemManagementForPilot(combinedSidebar)
            enforceFlightManagementTierMenus(combinedSidebar)
            this.setSidebarRouters(combinedSidebar)
            this.setDefaultRoutes(sidebarRoutes)
            this.setTopbarRoutes(defaultRoutes)
            resolve(rewriteRoutes)
          }).catch((err) => reject(err))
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
