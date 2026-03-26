package com.ruoyi.system.mapper;

import java.util.List;

import com.ruoyi.system.domain.ApprovalHistory;
import com.ruoyi.system.domain.FlightApprovalLog;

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

    /**
     * 查询当前项目经理（二级审批）自己的审批日志（实时从数据库读取）
     */
    List<FlightApprovalLog> selectManagerApprovalLogs(String operatorId);

    /**
     * 查询当前总部管理员（一级审批）自己的审批日志（实时从数据库读取）
     */
    List<FlightApprovalLog> selectAdminApprovalLogs(String operatorId);

    /**
     * 查询当前登录人的所有审批记录（一级+二级合并，实时从数据库读取）
     */
    List<FlightApprovalLog> selectAllApprovalLogs(String operatorId);

    /**
     * 查询所有用户操作记录（飞行员提交/项目经理审批/管理员审批/执行等）
     */
    List<FlightApprovalLog> selectAllOperationsLogs();
}

