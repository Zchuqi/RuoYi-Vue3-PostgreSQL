package com.ruoyi.web.controller.flight;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.ApprovalHistory;
import com.ruoyi.system.domain.FlightApprovalLog;
import com.ruoyi.system.domain.FlightApplication;
import com.ruoyi.system.service.IFlightApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 飞行申请：两级审批 + 飞行员执行
 */
@RestController
@RequestMapping("/flight/application")
public class FlightApplicationController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(FlightApplicationController.class);

    @Autowired
    private IFlightApplicationService flightApplicationService;

    /**
     * 提交申请：仅「项目部/末端执行组织」成员（与飞行员同级部门），管理员与审批角色不可提交
     */
    @PreAuthorize("isAuthenticated()")
    @Log(title = "飞行申请", businessType = BusinessType.INSERT)
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody FlightApplication body)
    {
        flightApplicationService.submitApplication(body);
        return AjaxResult.success("已提交，等待项目经理（二级）审批");
    }

    /**
     * 我的申请
     */
    /** 仅申请人侧台账；鉴权以库中角色为准，避免 Redis 缓存角色导致 403 */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/my")
    public TableDataInfo myList(FlightApplication query)
    {
        if (!flightApplicationService.canAccessMyApplicationsPage())
        {
            throw new ServiceException("无权访问「我的申请」");
        }
        startPage();
        List<FlightApplication> list = flightApplicationService.selectMyApplications(query,
                SecurityUtils.getUserId());
        return getDataTable(list);
    }

    /**
     * 待审批（项目经理、总部审批员、超级管理员）；入口仅校验登录，可见范围由服务层按库中角色+部门计算
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/pending")
    public TableDataInfo pendingList()
    {
        log.warn(">> call /flight/application/pending by userId={}, deptId={}", 
                SecurityUtils.getUserId(), SecurityUtils.getDeptId());
        startPage();
        List<FlightApplication> list = flightApplicationService.selectPendingForLoginUser();
        log.warn(">> /flight/application/pending returned size={}", list == null ? 0 : list.size());
        return getDataTable(list);
    }

    /**
     * 详情 + 审批历史（登录即可；敏感字段若需收紧可在服务层再加校验）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") String id)
    {
        FlightApplication app = flightApplicationService.selectByIdForCurrentUser(id);
        if (app == null)
        {
            return AjaxResult.error("申请不存在");
        }
        List<ApprovalHistory> histories = flightApplicationService.selectHistory(id);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("application", app);
        ajax.put("histories", histories);
        return ajax;
    }

    /**
     * 审批日志（项目经理视角）：实时读取 approval_history 表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/logs/manager")
    public TableDataInfo managerLogs()
    {
        startPage();
        List<FlightApprovalLog> list = flightApplicationService.selectManagerApprovalLogs();
        return getDataTable(list);
    }

    /**
     * 审批日志（管理员视角）：实时读取 approval_history 表一级审批记录
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/logs/admin")
    public TableDataInfo adminLogs()
    {
        startPage();
        List<FlightApprovalLog> list = flightApplicationService.selectAdminApprovalLogs();
        return getDataTable(list);
    }

    /**
     * 审批管理：查询当前登录人所有审批记录（一级+二级合并）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/logs/all")
    public TableDataInfo allMyLogs()
    {
        startPage();
        List<FlightApprovalLog> list = flightApplicationService.selectAllMyApprovalLogs();
        return getDataTable(list);
    }

    /**
     * 日志管理：查询所有用户操作记录（飞行员提交 + 项目经理审批 + 管理员审批 + 执行等）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/logs/operations")
    public TableDataInfo operationsLogs()
    {
        startPage();
        List<FlightApprovalLog> list = flightApplicationService.selectAllOperationsLogs();
        return getDataTable(list);
    }

    /**
     * 审批通过（服务层按库中角色校验）
     */
    @PreAuthorize("isAuthenticated()")
    @Log(title = "飞行申请审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve/{id}")
    public AjaxResult approve(@PathVariable String id, @RequestBody FlightApplication body)
    {
        String comment = body != null ? body.getApproveComment() : null;
        flightApplicationService.approve(id, comment);
        return AjaxResult.success();
    }

    /**
     * 审批拒绝（服务层按库中角色校验）
     */
    @PreAuthorize("isAuthenticated()")
    @Log(title = "飞行申请拒绝", businessType = BusinessType.UPDATE)
    @PutMapping("/reject/{id}")
    public AjaxResult reject(@PathVariable String id, @RequestBody FlightApplication body)
    {
        String comment = body != null ? body.getApproveComment() : null;
        flightApplicationService.reject(id, comment);
        return AjaxResult.success();
    }

    /**
     * 飞行员确认执行（服务层按库中角色校验）
     */
    @PreAuthorize("isAuthenticated()")
    @Log(title = "飞行申请执行", businessType = BusinessType.UPDATE)
    @PutMapping("/execute/{id}")
    public AjaxResult execute(@PathVariable String id, @RequestBody(required = false) FlightApplication body)
    {
        String comment = body != null ? body.getApproveComment() : null;
        flightApplicationService.execute(id, comment);
        return AjaxResult.success("已确认执行");
    }
}
