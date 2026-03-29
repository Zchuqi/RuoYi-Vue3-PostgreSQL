import { getNormalPath } from '@/utils/ruoyi'

/**
 * 与 SidebarItem 一致，收集侧栏上每个可点击菜单（用于首页卡片）。
 */
export function collectSidebarMenuTargets(routes, basePath = '') {
  const out = []
  if (!routes?.length) return out

  for (const item of routes) {
    if (item.hidden) continue

    const seg = item.path ?? ''
    const parentJoined = getNormalPath(`${basePath || ''}/${seg}`.replace(/\/+/g, '/'))

    const rawChildren = item.children || []
    const showing = rawChildren.filter((c) => !c.hidden)

    if (!rawChildren.length) {
      if (item.meta?.title) {
        const p = seg.startsWith('/') ? seg : parentJoined
        out.push({ title: item.meta.title, path: getNormalPath(p), query: item.query })
      }
      continue
    }

    if (showing.length === 1 && !item.alwaysShow) {
      const c = showing[0]
      const bp = parentJoined
      const subSeg = c.path ?? ''
      const full = subSeg.startsWith('/') ? subSeg : getNormalPath(`${bp}/${subSeg}`)
      if (c.meta?.title) {
        out.push({ title: c.meta.title, path: full, query: c.query })
      }
      continue
    }

    if (showing.length === 0) continue

    out.push(...collectSidebarMenuTargets(showing, parentJoined))
  }
  return out
}

/** 首页入口不在首页再生成方块（与侧栏「首页」一致：侧栏仍显示，首页不重复卡片） */
export function isHomeSidebarEntry(item) {
  if (!item) return false
  const raw = (item.path || '').replace(/\/+/g, '/')
  const p = raw.startsWith('/') ? raw : `/${raw}`
  const t = item.title || ''
  return (
    t === '首页' ||
    p === '/index' ||
    p.endsWith('/index') ||
    raw === 'index' ||
    item.name === 'Index'
  )
}
