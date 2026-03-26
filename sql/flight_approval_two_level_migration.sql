-- 飞行审批：二级（项目经理）+ 一级（总部管理员）双节点通过后，飞行员方可执行
-- PostgreSQL：在已有 flight_application / approval_history 上增量变更
-- 执行：在 psql 或客户端中连到业务库后运行本脚本
--
-- 【必看】若飞行员打开「我的申请」或接口报错：
--   ERROR: column "branch_dept_id" does not exist
-- 说明库里的 flight_application 是早期脚本建的表（当时无这两列），必须执行本脚本做 ALTER 补列。
-- CREATE TABLE IF NOT EXISTS 不会在表已存在时增加新字段。

-- 1) 申请表：组织快照 + 当前环节（状态机）
ALTER TABLE flight_application ADD COLUMN IF NOT EXISTS branch_dept_id BIGINT;
ALTER TABLE flight_application ADD COLUMN IF NOT EXISTS root_dept_id BIGINT;

COMMENT ON COLUMN flight_application.branch_dept_id IS '申请人所属分公司部门ID（三级组织中间层，用于项目经理审批范围）';
COMMENT ON COLUMN flight_application.root_dept_id IS '所属总公司/根部门ID（用于一级管理员审批范围）';

-- 2) 历史：记录审批层级
ALTER TABLE approval_history ADD COLUMN IF NOT EXISTS approval_step VARCHAR(32);

COMMENT ON COLUMN approval_history.approval_step IS '环节：SUBMIT / LEVEL2_APPROVE / LEVEL2_REJECT / LEVEL1_APPROVE / LEVEL1_REJECT / EXECUTE';

-- 3) 将旧状态 PENDING 统一为待二级审批（若存在历史数据）
UPDATE flight_application SET status = 'PENDING_LEVEL2' WHERE status = 'PENDING';

-- 4) 可选：初始化业务角色（role_key 与 application.yml 中 ruoyi.flightApproval 保持一致）
-- 若角色已存在则跳过；执行后请在「菜单管理」中为这些角色分配飞行相关菜单权限
INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
SELECT '项目经理', 'project_manager', 10, '4', 't', 't', '0', '0', 'admin', CURRENT_TIMESTAMP, '飞行申请-二级审批（分公司）'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'project_manager');

INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
SELECT '总部审批员', 'hq_admin', 11, '1', 't', 't', '0', '0', 'admin', CURRENT_TIMESTAMP, '飞行申请-一级审批（总公司）'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'hq_admin');

INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
SELECT '飞行员', 'pilot', 12, '4', 't', 't', '0', '0', 'admin', CURRENT_TIMESTAMP, '飞行申请-提交与执行'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'pilot');
