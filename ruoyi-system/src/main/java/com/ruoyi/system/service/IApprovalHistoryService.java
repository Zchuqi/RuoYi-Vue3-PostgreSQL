package com.ruoyi.system.service;

import java.util.List;

import com.ruoyi.system.domain.ApprovalHistory;

/**
 * 飞行申请审批历史 Service 接口
 */
public interface IApprovalHistoryService
{
    /**
     * 记录一次操作
     */
    int insertHistory(ApprovalHistory history);

    /**
     * 查询某个申请的全部历史
     */
    List<ApprovalHistory> selectByApplicationId(String applicationId);
}

