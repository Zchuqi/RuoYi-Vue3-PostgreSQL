package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.PatternMatchUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import com.ruoyi.system.constant.FlightApprovalConstants;
import com.ruoyi.system.domain.ApprovalHistory;
import com.ruoyi.system.domain.FlightApprovalLog;
import com.ruoyi.system.domain.FlightApplication;
import com.ruoyi.system.mapper.ApprovalHistoryMapper;
import com.ruoyi.system.mapper.FlightApplicationMapper;
import com.ruoyi.system.service.IFlightApplicationService;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysRoleService;

/**
 * 二级（项目经理）→ 一级（总部管理员）→ 飞行员执行
 */
@Service
public class FlightApplicationServiceImpl implements IFlightApplicationService
{
    private static final Logger log = LoggerFactory.getLogger(FlightApplicationServiceImpl.class);

    @Autowired
    private FlightApplicationMapper flightApplicationMapper;

    @Autowired
    private ApprovalHistoryMapper approvalHistoryMapper;

    @Autowired
    private ISysDeptService deptService;

    @Autowired
    private ISysRoleService roleService;

    /** 支持英文逗号分隔多个 role_key，与 sys_role 一致 */
    @Value("${ruoyi.flightApproval.roleLevel2:project_manager}")
    private String roleLevel2;

    @Value("${ruoyi.flightApproval.roleLevel1:hq_admin}")
    private String roleLevel1;

    @Value("${ruoyi.flightApproval.rolePilot:pilot}")
    private String rolePilot;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int submitApplication(FlightApplication application)
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysUser user = loginUser.getUser();
        // 管理员、总部审批员、项目经理不可提交（与审批端角色区分）
        if (user.isAdmin() || SecurityUtils.hasRole(Constants.SUPER_ADMIN))
        {
            throw new ServiceException("管理员不可提交飞行申请，请使用项目部账号提交");
        }
        if (hasAnyRoleKey(roleLevel1))
        {
            throw new ServiceException("总部审批员不可提交飞行申请");
        }
        if (hasAnyRoleKey(roleLevel2))
        {
            throw new ServiceException("项目经理不可提交飞行申请");
        }
        Long deptId = user.getDeptId();
        if (deptId == null)
        {
            throw new ServiceException("请先为当前账号分配所属部门（须为项目部/末端执行组织）");
        }
        if (!isProjectLevelSubmitDept(deptId))
        {
            throw new ServiceException("仅「飞行员所在项目部」层级可提交：请挂在总公司→分公司→项目部三级树末端，或总公司直属项目部");
        }
        Long[] org = resolveRootAndBranch(deptId);
        application.setId(IdUtils.fastUUID());
        application.setApplicantId(String.valueOf(user.getUserId()));
        application.setApplicantName(user.getNickName());
        application.setDeptId(deptId);
        application.setBranchDeptId(org[1]);
        application.setRootDeptId(org[0]);
        application.setApplyTime(new Date());
        application.setStatus(FlightApprovalConstants.STATUS_PENDING_LEVEL2);
        application.setApproverId(null);
        application.setApproverName(null);
        application.setApproveTime(null);
        application.setApproveComment(null);
        int rows = flightApplicationMapper.insertFlightApplication(application);
        insertHistory(application.getId(), String.valueOf(user.getUserId()), user.getNickName(),
                FlightApprovalConstants.ACTION_SUBMIT, FlightApprovalConstants.STEP_SUBMIT, "提交申请");
        return rows;
    }

    @Override
    public List<FlightApplication> selectMyApplications(FlightApplication query, Long userId)
    {
        query.setApplicantId(String.valueOf(userId));
        return flightApplicationMapper.selectFlightApplicationList(query);
    }

    @Override
    public List<FlightApplication> selectPendingForLoginUser()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        boolean superUser = loginUser.getUser().isAdmin() || SecurityUtils.hasRole(Constants.SUPER_ADMIN);
        // 一级优先：若用户具备一级审批能力，则不展示二级待办，避免越级抢审批
        boolean canL1 = hasAnyRoleKey(roleLevel1) || superUser;
        // 二级待办：仅具备 roleLevel2 且不具备一级待办能力的用户可见
        boolean canL2 = hasAnyRoleKey(roleLevel2) && !canL1;

        log.warn("flight/pending compute: userId={}, username={}, deptId={}, roleLevel2={}, roleLevel1={}, superUser={}, canL2={}, canL1={}",
                loginUser.getUser().getUserId(),
                loginUser.getUser().getUserName(),
                loginUser.getDeptId(),
                roleLevel2,
                roleLevel1,
                superUser,
                canL2,
                canL1);
        System.out.println("flight/pending compute userId=" + loginUser.getUser().getUserId()
                + ", username=" + loginUser.getUser().getUserName()
                + ", deptId=" + loginUser.getDeptId()
                + ", roleLevel2=" + roleLevel2
                + ", roleLevel1=" + roleLevel1
                + ", superUser=" + superUser
                + ", canL2=" + canL2
                + ", canL1=" + canL1);

        if (!canL2 && !canL1)
        {
            log.warn("flight/pending early return: canL2=false and canL1=false");
            System.out.println("flight/pending early return canL2=false canL1=false");
            return new ArrayList<>();
        }
        Long deptId = loginUser.getDeptId();
        if (!superUser && deptId == null)
        {
            return new ArrayList<>();
        }
        boolean ignoreRootDept = superUser;
        List<FlightApplication> list = flightApplicationMapper.selectPendingForCurrentUser(deptId, canL2, canL1, ignoreRootDept);
        log.warn("flight/pending query done: deptId={}, canL2={}, canL1={}, ignoreRootDept={}, resultSize={}",
                deptId,
                canL2,
                canL1,
                ignoreRootDept,
                list == null ? 0 : list.size());
        System.out.println("flight/pending query done deptId=" + deptId
                + ", canL2=" + canL2
                + ", canL1=" + canL1
                + ", ignoreRootDept=" + ignoreRootDept
                + ", resultSize=" + (list == null ? 0 : list.size()));
        return list;
    }

    @Override
    public FlightApplication selectById(String id)
    {
        return flightApplicationMapper.selectFlightApplicationById(id);
    }

    @Override
    public FlightApplication selectByIdForCurrentUser(String id)
    {
        FlightApplication app = flightApplicationMapper.selectFlightApplicationById(id);
        if (app == null)
        {
            return null;
        }
        Long userId = SecurityUtils.getUserId();
        if (String.valueOf(userId).equals(app.getApplicantId()))
        {
            return app;
        }
        if (isSuperOperator())
        {
            return app;
        }
        for (FlightApplication p : selectPendingForLoginUser())
        {
            if (p.getId().equals(id))
            {
                return app;
            }
        }
        throw new ServiceException("无权查看该申请");
    }

    @Override
    public boolean canAccessMyApplicationsPage()
    {
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu.getUser().isAdmin())
        {
            return true;
        }
        return hasAnyRoleKey(rolePilot);
    }

    /** 用户 ID=1 管理员 或 库中具备 admin 角色 */
    private boolean isSuperOperator()
    {
        LoginUser lu = SecurityUtils.getLoginUser();
        if (lu.getUser().isAdmin())
        {
            return true;
        }
        return hasAnyRoleKey(Constants.SUPER_ADMIN);
    }

    @Override
    public List<ApprovalHistory> selectHistory(String applicationId)
    {
        return approvalHistoryMapper.selectByApplicationId(applicationId);
    }

    @Override
    public List<FlightApprovalLog> selectManagerApprovalLogs()
    {
        // 仅项目经理（二级审批角色）可查看
        if (!hasAnyRoleKey(roleLevel2))
        {
            throw new ServiceException("无权查看项目经理审批日志");
        }
        String operatorId = String.valueOf(SecurityUtils.getUserId());
        return approvalHistoryMapper.selectManagerApprovalLogs(operatorId);
    }

    @Override
    public List<FlightApprovalLog> selectAdminApprovalLogs()
    {
        // 仅总部管理员（一级审批角色）可查看
        if (!hasAnyRoleKey(roleLevel1) && !isSuperOperator())
        {
            throw new ServiceException("无权查看管理员审批日志");
        }
        String operatorId = String.valueOf(SecurityUtils.getUserId());
        return approvalHistoryMapper.selectAdminApprovalLogs(operatorId);
    }

    @Override
    public List<FlightApprovalLog> selectAllMyApprovalLogs()
    {
        // 只允许具备一级/二级审批能力的账号访问；避免飞行员误用接口
        boolean canSee = hasAnyRoleKey(roleLevel1) || hasAnyRoleKey(roleLevel2) || isSuperOperator();
        if (!canSee)
        {
            throw new ServiceException("无权查看审批管理");
        }
        String operatorId = String.valueOf(SecurityUtils.getUserId());
        return approvalHistoryMapper.selectAllApprovalLogs(operatorId);
    }

    @Override
    public List<FlightApprovalLog> selectAllOperationsLogs()
    {
        // 仅管理员（一级审批）可以看所有用户操作记录
        if (!hasAnyRoleKey(roleLevel1) && !isSuperOperator())
        {
            throw new ServiceException("无权查看日志管理");
        }
        return approvalHistoryMapper.selectAllOperationsLogs();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(String applicationId, String comment)
    {
        if (StringUtils.isEmpty(comment))
        {
            throw new ServiceException("请填写审批意见");
        }
        FlightApplication app = requireApplication(applicationId);
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysUser user = loginUser.getUser();
        boolean superAdmin = user.isAdmin() || SecurityUtils.hasRole(Constants.SUPER_ADMIN);
        Long deptId = user.getDeptId();

        if (FlightApprovalConstants.STATUS_PENDING_LEVEL2.equals(app.getStatus()))
        {
            if (!superAdmin && !hasAnyRoleKey(roleLevel2))
            {
                throw new ServiceException("当前环节需要「项目经理」角色审批");
            }
            if (!superAdmin && deptId != null && !canApproveLevel2ForDept(deptId, app))
            {
                throw new ServiceException("您所属部门与本次申请的组织范围不一致（二级审批须为申请人所在分公司或项目部）");
            }
            app.setStatus(FlightApprovalConstants.STATUS_PENDING_LEVEL1);
            app.setApproverId(String.valueOf(user.getUserId()));
            app.setApproverName(user.getNickName());
            app.setApproveTime(new Date());
            app.setApproveComment(comment);
            flightApplicationMapper.updateFlightApplication(app);
            insertHistory(applicationId, String.valueOf(user.getUserId()), user.getNickName(),
                    FlightApprovalConstants.ACTION_APPROVE, FlightApprovalConstants.STEP_LEVEL2_APPROVE, comment);
            return;
        }

        if (FlightApprovalConstants.STATUS_PENDING_LEVEL1.equals(app.getStatus()))
        {
            if (!superAdmin && !hasAnyRoleKey(roleLevel1))
            {
                throw new ServiceException("当前环节需要「总部审批员」角色审批");
            }
            if (!superAdmin && deptId != null && app.getRootDeptId() != null
                    && !deptId.equals(app.getRootDeptId()))
            {
                throw new ServiceException("您所属部门与申请的总公司节点不一致，无权进行一级审批");
            }
            app.setStatus(FlightApprovalConstants.STATUS_APPROVED);
            app.setApproverId(String.valueOf(user.getUserId()));
            app.setApproverName(user.getNickName());
            app.setApproveTime(new Date());
            app.setApproveComment(comment);
            flightApplicationMapper.updateFlightApplication(app);
            insertHistory(applicationId, String.valueOf(user.getUserId()), user.getNickName(),
                    FlightApprovalConstants.ACTION_APPROVE, FlightApprovalConstants.STEP_LEVEL1_APPROVE, comment);
            return;
        }

        throw new ServiceException("当前状态不可审批");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(String applicationId, String comment)
    {
        if (StringUtils.isEmpty(comment))
        {
            throw new ServiceException("请填写审批意见");
        }
        FlightApplication app = requireApplication(applicationId);
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysUser user = loginUser.getUser();
        boolean superAdmin = user.isAdmin() || SecurityUtils.hasRole(Constants.SUPER_ADMIN);
        Long deptId = user.getDeptId();

        if (FlightApprovalConstants.STATUS_PENDING_LEVEL2.equals(app.getStatus()))
        {
            if (!superAdmin && !hasAnyRoleKey(roleLevel2))
            {
                throw new ServiceException("当前环节需要「项目经理」角色拒绝");
            }
            if (!superAdmin && deptId != null && !canApproveLevel2ForDept(deptId, app))
            {
                throw new ServiceException("您无权拒绝该申请的二级审批（须为申请人所在分公司或项目部）");
            }
            app.setStatus(FlightApprovalConstants.STATUS_REJECTED);
            app.setApproverId(String.valueOf(user.getUserId()));
            app.setApproverName(user.getNickName());
            app.setApproveTime(new Date());
            app.setApproveComment(comment);
            flightApplicationMapper.updateFlightApplication(app);
            insertHistory(applicationId, String.valueOf(user.getUserId()), user.getNickName(),
                    FlightApprovalConstants.ACTION_REJECT, FlightApprovalConstants.STEP_LEVEL2_REJECT, comment);
            return;
        }

        if (FlightApprovalConstants.STATUS_PENDING_LEVEL1.equals(app.getStatus()))
        {
            if (!superAdmin && !hasAnyRoleKey(roleLevel1))
            {
                throw new ServiceException("当前环节需要「总部审批员」角色拒绝");
            }
            if (!superAdmin && deptId != null && app.getRootDeptId() != null
                    && !deptId.equals(app.getRootDeptId()))
            {
                throw new ServiceException("您无权拒绝该申请的一级审批");
            }
            app.setStatus(FlightApprovalConstants.STATUS_REJECTED);
            app.setApproverId(String.valueOf(user.getUserId()));
            app.setApproverName(user.getNickName());
            app.setApproveTime(new Date());
            app.setApproveComment(comment);
            flightApplicationMapper.updateFlightApplication(app);
            insertHistory(applicationId, String.valueOf(user.getUserId()), user.getNickName(),
                    FlightApprovalConstants.ACTION_REJECT, FlightApprovalConstants.STEP_LEVEL1_REJECT, comment);
            return;
        }

        throw new ServiceException("当前状态不可拒绝");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void execute(String applicationId, String comment)
    {
        FlightApplication app = requireApplication(applicationId);
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysUser user = loginUser.getUser();
        if (!user.isAdmin() && !hasAnyRoleKey(rolePilot))
        {
            throw new ServiceException("仅飞行员或管理员可确认执行");
        }
        if (!FlightApprovalConstants.STATUS_APPROVED.equals(app.getStatus()))
        {
            throw new ServiceException("仅「两级审批均已通过」的申请可执行");
        }
        if (!user.isAdmin() && !String.valueOf(user.getUserId()).equals(app.getApplicantId()))
        {
            throw new ServiceException("仅申请人本人可确认执行本次飞行");
        }
        app.setStatus(FlightApprovalConstants.STATUS_EXECUTED);
        app.setApproveComment(StringUtils.isNotEmpty(comment) ? comment : app.getApproveComment());
        flightApplicationMapper.updateFlightApplication(app);
        insertHistory(applicationId, String.valueOf(user.getUserId()), user.getNickName(),
                FlightApprovalConstants.ACTION_EXECUTE, FlightApprovalConstants.STEP_EXECUTE,
                StringUtils.isNotEmpty(comment) ? comment : "确认执行");
    }

    private FlightApplication requireApplication(String id)
    {
        FlightApplication app = flightApplicationMapper.selectFlightApplicationById(id);
        if (app == null)
        {
            throw new ServiceException("申请不存在");
        }
        return app;
    }

    /**
     * 配置项中多个 role_key 用英文逗号分隔时，任一则视为具备该层级角色。
     * <p>
     * 必须从数据库读取用户当前角色：{@link SecurityUtils#hasRole} 依赖 Redis 里缓存的 LoginUser，
     * 管理员在「用户管理」里改角色后若不重新登录，缓存中的 roles 仍为空，会导致项目经理永远看不到待办。
     */
    private boolean hasAnyRoleKey(String commaSeparatedRoleKeys)
    {
        if (StringUtils.isEmpty(commaSeparatedRoleKeys))
        {
            return false;
        }
        Long userId = SecurityUtils.getUserId();
        Set<String> assignedKeys = roleService.selectRolePermissionByUserId(userId);
        if (assignedKeys == null || assignedKeys.isEmpty())
        {
            return false;
        }
        for (String key : commaSeparatedRoleKeys.split(","))
        {
            String k = key.trim();
            if (StringUtils.isEmpty(k))
            {
                continue;
            }
            for (String assigned : assignedKeys)
            {
                if (StringUtils.isEmpty(assigned))
                {
                    continue;
                }
                if (k.equals(assigned) || PatternMatchUtils.simpleMatch(assigned, k)
                        || PatternMatchUtils.simpleMatch(k, assigned))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 二级审批组织范围：挂在「分公司」时与 branch_dept_id 一致；挂在「项目部」时与申请人 dept_id 一致（与待办列表 SQL 一致）。
     */
    private boolean canApproveLevel2ForDept(Long userDeptId, FlightApplication app)
    {
        if (userDeptId == null)
        {
            return false;
        }
        if (app.getBranchDeptId() != null && userDeptId.equals(app.getBranchDeptId()))
        {
            return true;
        }
        if (app.getDeptId() != null && userDeptId.equals(app.getDeptId()))
        {
            return true;
        }
        return false;
    }

    private void insertHistory(String applicationId, String operatorId, String operatorName, String action,
            String step, String comment)
    {
        ApprovalHistory h = new ApprovalHistory();
        h.setApplicationId(applicationId);
        h.setOperatorId(operatorId);
        h.setOperatorName(operatorName);
        h.setAction(action);
        h.setApprovalStep(step);
        h.setComment(comment);
        approvalHistoryMapper.insertApprovalHistory(h);
    }

    /**
     * @return [0]=rootDeptId, [1]=branchDeptId（三级树时为中间层分公司；不足三级时按最近上级填充）
     */
    private Long[] resolveRootAndBranch(Long leafDeptId)
    {
        List<SysDept> chainBottomUp = new ArrayList<>();
        SysDept cur = deptService.selectDeptById(leafDeptId);
        while (cur != null)
        {
            chainBottomUp.add(cur);
            if (cur.getParentId() == null || cur.getParentId() == 0L)
            {
                break;
            }
            cur = deptService.selectDeptById(cur.getParentId());
        }
        Collections.reverse(chainBottomUp);
        int n = chainBottomUp.size();
        if (n == 0)
        {
            return new Long[] { null, null };
        }
        Long rootId = chainBottomUp.get(0).getDeptId();
        Long branchId = rootId;
        if (n >= 2)
        {
            branchId = chainBottomUp.get(1).getDeptId();
        }
        return new Long[] { rootId, branchId };
    }

    /**
     * 是否属于可提交申请的部门层级（与飞行员同一组织层级：项目部 / 末端执行单元）。
     * <ul>
     *   <li>三级树：根→分公司→项目部，用户挂在第三层</li>
     *   <li>二级树：根→项目部（无分公司），用户挂在第二层</li>
     * </ul>
     */
    private boolean isProjectLevelSubmitDept(Long leafDeptId)
    {
        List<SysDept> chainBottomUp = new ArrayList<>();
        SysDept cur = deptService.selectDeptById(leafDeptId);
        while (cur != null)
        {
            chainBottomUp.add(cur);
            if (cur.getParentId() == null || cur.getParentId() == 0L)
            {
                break;
            }
            cur = deptService.selectDeptById(cur.getParentId());
        }
        Collections.reverse(chainBottomUp);
        int n = chainBottomUp.size();
        if (n >= 3)
        {
            return true;
        }
        if (n == 2)
        {
            SysDept root = chainBottomUp.get(0);
            SysDept leaf = chainBottomUp.get(1);
            return leaf.getParentId() != null && leaf.getParentId().equals(root.getDeptId());
        }
        return false;
    }
}
