package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 飞行申请审批历史记录，对应表 approval_history
 */
public class ApprovalHistory extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 申请ID（flight_application.id） */
    private String applicationId;

    /** 操作人ID */
    private String operatorId;

    /** 操作人姓名 */
    private String operatorName;

    /** 操作：SUBMIT/APPROVE/REJECT */
    private String action;

    /** 说明/意见 */
    private String comment;

    /** 审批环节：LEVEL2_APPROVE、LEVEL1_APPROVE 等 */
    private String approvalStep;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getApplicationId()
    {
        return applicationId;
    }

    public void setApplicationId(String applicationId)
    {
        this.applicationId = applicationId;
    }

    public String getOperatorId()
    {
        return operatorId;
    }

    public void setOperatorId(String operatorId)
    {
        this.operatorId = operatorId;
    }

    public String getOperatorName()
    {
        return operatorName;
    }

    public void setOperatorName(String operatorName)
    {
        this.operatorName = operatorName;
    }

    public String getAction()
    {
        return action;
    }

    public void setAction(String action)
    {
        this.action = action;
    }

    public String getComment()
    {
        return comment;
    }

    public void setComment(String comment)
    {
        this.comment = comment;
    }

    public String getApprovalStep()
    {
        return approvalStep;
    }

    public void setApprovalStep(String approvalStep)
    {
        this.approvalStep = approvalStep;
    }

}

