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
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.ApprovalHistory;
import com.ruoyi.system.domain.FlightApplication;
import com.ruoyi.system.service.IApprovalHistoryService;
import com.ruoyi.system.service.IFlightApplicationService;

/**
 * 飞行申请接口：
 * - 提交申请
 * - 我的申请列表
 * - 待审批列表 / 审批通过 / 拒绝
 */
@RestController
@RequestMapping("/flight/application")
public class FlightApplicationController extends BaseController
{
    @Autowired
    private IFlightApplicationService flightApplicationService;

    @Autowired
    private IApprovalHistoryService approvalHistoryService;

    /**
     * 我的申请列表
     */
    @GetMapping("/my")
    public TableDataInfo myList(FlightApplication query)
    {
        startPage();
        String userId = String.valueOf(SecurityUtils.getUserId());
        query.setApplicantId(userId);
        List<FlightApplication> list = flightApplicationService.selectFlightApplicationList(query);
        return getDataTable(list);
    }

    /**
     * 待审批列表（项目经理查看）
     */
    @PreAuthorize("@ss.hasPermi('flight:application:pending')")
    @GetMapping("/pending")
    public TableDataInfo pendingList(FlightApplication query)
    {
        startPage();
        query.setStatus("PENDING");
        List<FlightApplication> list = flightApplicationService.selectFlightApplicationList(query);
        return getDataTable(list);
    }

    /**
     * 提交飞行申请
     */
    @Log(title = "飞行申请", businessType = BusinessType.INSERT)
    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody FlightApplication application)
    {
        Long userId = SecurityUtils.getUserId();
        String userName = SecurityUtils.getUsername();
        Long deptId = SecurityUtils.getLoginUser().getUser().getDeptId();

        application.setApplicantId(String.valueOf(userId));
        application.setApplicantName(userName);
        application.setDeptId(deptId);
        application.setStatus("PENDING");

        int rows = flightApplicationService.insertFlightApplication(application);

        if (rows > 0)
        {
            ApprovalHistory history = new ApprovalHistory();
            history.setApplicationId(application.getId());
            history.setOperatorId(String.valueOf(userId));
            history.setOperatorName(userName);
            history.setAction("SUBMIT");
            history.setComment(application.getApplyReason());
            approvalHistoryService.insertHistory(history);
        }

        return toAjax(rows);
    }

    /**
     * 申请详情
     */
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable String id)
    {
        return success(flightApplicationService.selectFlightApplicationById(id));
    }

    /**
     * 审批通过
     *
     * 说明：这里不再单独做权限标识校验，只要能访问待审批页面的用户都可以调用。
     */
    @PutMapping("/approve/{id}")
    @Log(title = "飞行申请", businessType = BusinessType.UPDATE)
    public AjaxResult approve(@PathVariable String id, @RequestBody FlightApplication body)
    {
        FlightApplication application = flightApplicationService.selectFlightApplicationById(id);
        if (application == null)
        {
            return AjaxResult.error("申请不存在");
        }
        Long userId = SecurityUtils.getUserId();
        String userName = SecurityUtils.getUsername();

        application.setStatus("APPROVED");
        application.setApproverId(String.valueOf(userId));
        application.setApproverName(userName);
        application.setApproveComment(body.getApproveComment());

        int rows = flightApplicationService.updateFlightApplication(application);

        if (rows > 0)
        {
            ApprovalHistory history = new ApprovalHistory();
            history.setApplicationId(application.getId());
            history.setOperatorId(String.valueOf(userId));
            history.setOperatorName(userName);
            history.setAction("APPROVE");
            history.setComment(body.getApproveComment());
            approvalHistoryService.insertHistory(history);
        }

        return toAjax(rows);
    }

    /**
     * 审批拒绝
     *
     * 说明：这里不再单独做权限标识校验，只要能访问待审批页面的用户都可以调用。
     */
    @PutMapping("/reject/{id}")
    @Log(title = "飞行申请", businessType = BusinessType.UPDATE)
    public AjaxResult reject(@PathVariable String id, @RequestBody FlightApplication body)
    {
        FlightApplication application = flightApplicationService.selectFlightApplicationById(id);
        if (application == null)
        {
            return AjaxResult.error("申请不存在");
        }
        Long userId = SecurityUtils.getUserId();
        String userName = SecurityUtils.getUsername();

        application.setStatus("REJECTED");
        application.setApproverId(String.valueOf(userId));
        application.setApproverName(userName);
        application.setApproveComment(body.getApproveComment());

        int rows = flightApplicationService.updateFlightApplication(application);

        if (rows > 0)
        {
            ApprovalHistory history = new ApprovalHistory();
            history.setApplicationId(application.getId());
            history.setOperatorId(String.valueOf(userId));
            history.setOperatorName(userName);
            history.setAction("REJECT");
            history.setComment(body.getApproveComment());
            approvalHistoryService.insertHistory(history);
        }

        return toAjax(rows);
    }
}

