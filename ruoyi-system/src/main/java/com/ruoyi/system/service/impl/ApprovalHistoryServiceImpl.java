package com.ruoyi.system.service.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ruoyi.system.domain.ApprovalHistory;
import com.ruoyi.system.mapper.ApprovalHistoryMapper;
import com.ruoyi.system.service.IApprovalHistoryService;

/**
 * 飞行申请审批历史 Service 实现
 */
@Service
public class ApprovalHistoryServiceImpl implements IApprovalHistoryService
{
    @Autowired
    private ApprovalHistoryMapper approvalHistoryMapper;

    @Override
    public int insertHistory(ApprovalHistory history)
    {
        return approvalHistoryMapper.insertApprovalHistory(history);
    }

    @Override
    public List<ApprovalHistory> selectByApplicationId(String applicationId)
    {
        return approvalHistoryMapper.selectByApplicationId(applicationId);
    }
}

