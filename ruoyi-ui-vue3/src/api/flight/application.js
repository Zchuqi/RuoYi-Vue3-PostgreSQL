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

