import request from '@/utils/request'

// 提交飞行申请
export function submitApplication(data) {
  return request({
    url: '/flight/application/submit',
    method: 'post',
    data: data
  })
}

// 我的申请列表
export function listMyApplications(query) {
  return request({
    url: '/flight/application/my',
    method: 'get',
    params: query
  })
}

// 待审批列表（项目经理）
export function listPendingApplications(query) {
  return request({
    url: '/flight/application/pending',
    method: 'get',
    params: query
  })
}

// 申请详情
export function getApplication(id) {
  return request({
    url: `/flight/application/${id}`,
    method: 'get'
  })
}

// 审批通过
export function approveApplication(id, data) {
  return request({
    url: `/flight/application/approve/${id}`,
    method: 'put',
    data: data
  })
}

// 审批拒绝
export function rejectApplication(id, data) {
  return request({
    url: `/flight/application/reject/${id}`,
    method: 'put',
    data: data
  })
}

// 飞行员确认执行（两级审批通过后）
export function executeApplication(id, data) {
  return request({
    url: `/flight/application/execute/${id}`,
    method: 'put',
    data: data || {}
  })
}

// 审批日志（项目经理视角）：实时从数据库读取
export function listManagerApprovalLogs(query = {}) {
  return request({
    url: '/flight/application/logs/manager',
    method: 'get',
    params: query
  })
}

// 审批日志（管理员视角）：实时从数据库读取
export function listAdminApprovalLogs(query = {}) {
  return request({
    url: '/flight/application/logs/admin',
    method: 'get',
    params: query
  })
}

// 审批管理：当前登录人所有审批记录（一级+二级合并）
export function listAllMyApprovalLogs(query = {}) {
  return request({
    url: '/flight/application/logs/all',
    method: 'get',
    params: query
  })
}

// 日志管理（全部操作）：飞行员提交 + 项目经理审批 + 管理员审批（全量）
export function listAllOperationsLogs(query = {}) {
  return request({
    url: '/flight/application/logs/operations',
    method: 'get',
    params: query
  })
}

