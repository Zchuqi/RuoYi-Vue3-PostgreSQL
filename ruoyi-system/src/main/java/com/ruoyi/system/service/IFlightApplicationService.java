package com.ruoyi.system.service;

import java.util.List;

import com.ruoyi.system.domain.ApprovalHistory;
import com.ruoyi.system.domain.FlightApprovalLog;
import com.ruoyi.system.domain.FlightApplication;

/**
 * 飞行申请与两级审批、执行
 */
public interface IFlightApplicationService
{
    /**
     * 飞行员提交申请（进入待二级审批）
     */
    int submitApplication(FlightApplication application);

    /**
     * 我的申请（分页由 PageHelper 控制）
     */
    List<FlightApplication> selectMyApplications(FlightApplication query, Long userId);

    /**
     * 待我审批的列表
     */
    List<FlightApplication> selectPendingForLoginUser();

    /**
     * 详情（不做权限过滤，仅供内部使用）
     */
    FlightApplication selectById(String id);

    /**
     * 当前用户可查看的详情：本人申请、待我审批、或超级管理员
     */
    FlightApplication selectByIdForCurrentUser(String id);

    /** 是否可访问「我的申请」接口（管理员或具备 pilot 等配置角色） */
    boolean canAccessMyApplicationsPage();

    /**
     * 审批历史
     */
    List<ApprovalHistory> selectHistory(String applicationId);

    /**
     * 查询当前项目经理（二级审批）审批日志
     */
    List<FlightApprovalLog> selectManagerApprovalLogs();

    /**
     * 查询总部管理员（一级审批）审批日志
     */
    List<FlightApprovalLog> selectAdminApprovalLogs();

    /**
     * 审批管理：查询当前登录人所有审批记录（一级+二级合并）
     */
    List<FlightApprovalLog> selectAllMyApprovalLogs();

    /**
     * 日志管理：查询所有用户操作记录（飞行员提交/项目经理审批/管理员审批/执行等）
     */
    List<FlightApprovalLog> selectAllOperationsLogs();

    /**
     * 通过（自动识别当前为二级或一级环节）
     */
    void approve(String applicationId, String comment);

    /**
     * 拒绝（当前环节）
     */
    void reject(String applicationId, String comment);

    /**
     * 飞行员确认执行（仅两级已通过）
     */
    void execute(String applicationId, String comment);
}
