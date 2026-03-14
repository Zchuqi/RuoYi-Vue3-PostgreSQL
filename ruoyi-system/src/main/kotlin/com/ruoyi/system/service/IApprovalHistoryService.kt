package com.ruoyi.system.service

import com.ruoyi.system.domain.ApprovalHistory

/**
 * 飞行申请审批历史 Service 接口（Kotlin 版）
 */
interface IApprovalHistoryService {

    /**
     * 记录一次操作
     */
    fun insertHistory(history: ApprovalHistory): Int

    /**
     * 查询某个申请的全部历史
     */
    fun selectByApplicationId(applicationId: String): List<ApprovalHistory>
}

