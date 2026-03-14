package com.ruoyi.system.service.impl

import com.ruoyi.system.domain.ApprovalHistory
import com.ruoyi.system.mapper.ApprovalHistoryMapper
import com.ruoyi.system.service.IApprovalHistoryService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service

/**
 * 飞行申请审批历史 Service 实现（Kotlin 版）
 */
@Service
class ApprovalHistoryServiceImpl @Autowired constructor(
    private val approvalHistoryMapper: ApprovalHistoryMapper
) : IApprovalHistoryService {

    override fun insertHistory(history: ApprovalHistory): Int {
        return approvalHistoryMapper.insertApprovalHistory(history)
    }

    override fun selectByApplicationId(applicationId: String): List<ApprovalHistory> {
        return approvalHistoryMapper.selectByApplicationId(applicationId)
    }
}

