package com.ruoyi.system.mapper;

import java.util.List;

import com.ruoyi.system.domain.ApprovalHistory;

/**
 * 飞行申请审批历史 Mapper
 */
public interface ApprovalHistoryMapper
{
    /**
     * 新增记录
     */
    int insertApprovalHistory(ApprovalHistory history);

    /**
     * 按申请ID查询历史列表
     */
    List<ApprovalHistory> selectByApplicationId(String applicationId);
}

