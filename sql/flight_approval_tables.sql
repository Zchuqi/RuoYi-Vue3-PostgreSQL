-- 飞行申请与审批相关表（PostgreSQL）
-- 若已执行过可忽略；若报错“表已存在”则说明表已在，无需重复执行。

-- 飞行申请表（含组织快照：分公司/总公司，用于两级审批范围）
CREATE TABLE IF NOT EXISTS flight_application (
    id                  VARCHAR(64) PRIMARY KEY,
    task_info_id        VARCHAR(128),
    applicant_id        VARCHAR(64),
    applicant_name      VARCHAR(64),
    dept_id             BIGINT,
    branch_dept_id      BIGINT,
    root_dept_id        BIGINT,
    apply_reason        VARCHAR(512),
    apply_time          TIMESTAMP,
    plan_start_time     TIMESTAMP,
    plan_duration       INT,
    status              VARCHAR(32),
    approver_id         VARCHAR(64),
    approver_name       VARCHAR(64),
    approve_time        TIMESTAMP,
    approve_comment     VARCHAR(512),
    process_instance_id VARCHAR(128),
    create_time         TIMESTAMP DEFAULT current_timestamp,
    update_time         TIMESTAMP DEFAULT current_timestamp
);

COMMENT ON TABLE flight_application IS '飞行申请表';

-- 审批历史表
CREATE TABLE IF NOT EXISTS approval_history (
    id              BIGSERIAL PRIMARY KEY,
    application_id  VARCHAR(64),
    operator_id     VARCHAR(64),
    operator_name   VARCHAR(64),
    action          VARCHAR(32),
    comment         VARCHAR(512),
    approval_step   VARCHAR(32),
    create_time     TIMESTAMP DEFAULT current_timestamp
);

COMMENT ON TABLE approval_history IS '飞行申请审批历史';
