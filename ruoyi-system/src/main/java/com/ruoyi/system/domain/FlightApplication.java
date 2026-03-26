package com.ruoyi.system.domain;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 飞行申请实体，对应表 flight_application
 *
 * 这条业务表记录从主系统任务到飞行审批的完整申请信息。
 */
public class FlightApplication extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private String id;

    /** 主系统任务ID */
    private String taskInfoId;

    /** 申请人ID（sys_user.user_id） */
    private String applicantId;

    /** 申请人姓名 */
    private String applicantName;

    /** 部门ID（sys_dept.dept_id，一般为项目部） */
    private Long deptId;

    /** 分公司部门ID（从部门树解析，项目经理审批范围） */
    private Long branchDeptId;

    /** 总公司/根部门ID（总部管理员审批范围） */
    private Long rootDeptId;

    /** 申请理由 */
    private String applyReason;

    /** 申请时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date applyTime;

    /** 计划开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date planStartTime;

    /** 预计时长（分钟） */
    private Integer planDuration;

    /**
     * 状态：PENDING_LEVEL2 / PENDING_LEVEL1 / APPROVED / REJECTED / EXECUTED
     */
    private String status;

    /** 审批人ID */
    private String approverId;

    /** 审批人姓名 */
    private String approverName;

    /** 审批时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date approveTime;

    /** 审批意见 */
    private String approveComment;

    /** 流程实例ID（Flowable/DPM） */
    private String processInstanceId;

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public String getTaskInfoId()
    {
        return taskInfoId;
    }

    public void setTaskInfoId(String taskInfoId)
    {
        this.taskInfoId = taskInfoId;
    }

    public String getApplicantId()
    {
        return applicantId;
    }

    public void setApplicantId(String applicantId)
    {
        this.applicantId = applicantId;
    }

    public String getApplicantName()
    {
        return applicantName;
    }

    public void setApplicantName(String applicantName)
    {
        this.applicantName = applicantName;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }

    public Long getBranchDeptId()
    {
        return branchDeptId;
    }

    public void setBranchDeptId(Long branchDeptId)
    {
        this.branchDeptId = branchDeptId;
    }

    public Long getRootDeptId()
    {
        return rootDeptId;
    }

    public void setRootDeptId(Long rootDeptId)
    {
        this.rootDeptId = rootDeptId;
    }

    public String getApplyReason()
    {
        return applyReason;
    }

    public void setApplyReason(String applyReason)
    {
        this.applyReason = applyReason;
    }

    public Date getApplyTime()
    {
        return applyTime;
    }

    public void setApplyTime(Date applyTime)
    {
        this.applyTime = applyTime;
    }

    public Date getPlanStartTime()
    {
        return planStartTime;
    }

    public void setPlanStartTime(Date planStartTime)
    {
        this.planStartTime = planStartTime;
    }

    public Integer getPlanDuration()
    {
        return planDuration;
    }

    public void setPlanDuration(Integer planDuration)
    {
        this.planDuration = planDuration;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getApproverId()
    {
        return approverId;
    }

    public void setApproverId(String approverId)
    {
        this.approverId = approverId;
    }

    public String getApproverName()
    {
        return approverName;
    }

    public void setApproverName(String approverName)
    {
        this.approverName = approverName;
    }

    public Date getApproveTime()
    {
        return approveTime;
    }

    public void setApproveTime(Date approveTime)
    {
        this.approveTime = approveTime;
    }

    public String getApproveComment()
    {
        return approveComment;
    }

    public void setApproveComment(String approveComment)
    {
        this.approveComment = approveComment;
    }

    public String getProcessInstanceId()
    {
        return processInstanceId;
    }

    public void setProcessInstanceId(String processInstanceId)
    {
        this.processInstanceId = processInstanceId;
    }
}

