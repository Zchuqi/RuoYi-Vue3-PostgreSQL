package com.ruoyi.system.constant;

/**
 * 飞行申请审批状态与历史环节常量。
 * <p>
 * 流程：提交 → 待项目经理（二级）→ 待总部管理员（一级）→ 已通过 → 飞行员执行 → 已执行
 */
public final class FlightApprovalConstants
{
    private FlightApprovalConstants()
    {
    }

    /** 待项目经理审批（二级） */
    public static final String STATUS_PENDING_LEVEL2 = "PENDING_LEVEL2";

    /** 待总部管理员审批（一级） */
    public static final String STATUS_PENDING_LEVEL1 = "PENDING_LEVEL1";

    /** 两级均已通过，飞行员可执行 */
    public static final String STATUS_APPROVED = "APPROVED";

    /** 已拒绝 */
    public static final String STATUS_REJECTED = "REJECTED";

    /** 飞行员已确认执行 */
    public static final String STATUS_EXECUTED = "EXECUTED";

    public static final String STEP_SUBMIT = "SUBMIT";

    public static final String STEP_LEVEL2_APPROVE = "LEVEL2_APPROVE";

    public static final String STEP_LEVEL2_REJECT = "LEVEL2_REJECT";

    public static final String STEP_LEVEL1_APPROVE = "LEVEL1_APPROVE";

    public static final String STEP_LEVEL1_REJECT = "LEVEL1_REJECT";

    public static final String STEP_EXECUTE = "EXECUTE";

    public static final String ACTION_SUBMIT = "SUBMIT";

    public static final String ACTION_APPROVE = "APPROVE";

    public static final String ACTION_REJECT = "REJECT";

    public static final String ACTION_EXECUTE = "EXECUTE";
}
