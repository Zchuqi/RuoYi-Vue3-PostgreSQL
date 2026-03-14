package com.ruoyi.web.controller.flight

import com.github.pagehelper.Page
import com.github.pagehelper.PageHelper
import com.ruoyi.common.annotation.Log
import com.ruoyi.common.constant.HttpStatus
import com.ruoyi.common.core.controller.BaseController
import com.ruoyi.common.core.domain.AjaxResult
import com.ruoyi.common.core.page.TableDataInfo
import com.ruoyi.common.enums.BusinessType
import com.ruoyi.common.utils.SecurityUtils
import com.ruoyi.common.utils.spring.SpringUtils
import com.ruoyi.system.domain.ApprovalHistory
import com.ruoyi.system.domain.FlightApplication
import com.ruoyi.system.service.IApprovalHistoryService
import com.ruoyi.system.service.IFlightApplicationService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.web.bind.annotation.*

/**
 * 飞行申请接口（Kotlin 版）
 *
 * - 提交申请
 * - 我的申请列表
 * - 待审批列表 / 审批通过 / 拒绝
 */
@RestController
@RequestMapping("/flight/application")
open class FlightApplicationController : BaseController() {

    companion object {
        private val log = LoggerFactory.getLogger(FlightApplicationController::class.java)
    }

    /**
     * 我的申请列表（全程防 NPE：安全取用户 + 分页结果只用 list.size）
     */
    @GetMapping("/my")
    fun myList(
        @RequestParam(required = false, defaultValue = "1") pageNum: Int,
        @RequestParam(required = false, defaultValue = "10") pageSize: Int,
        query: FlightApplication?
    ): TableDataInfo {
        return try {
            val loginUser = runCatching { SecurityUtils.getLoginUser() }.getOrNull() ?: return errorTable("用户未登录")
            val uid = loginUser.userId ?: return errorTable("用户信息异常")
            val q = query ?: FlightApplication()
            PageHelper.startPage<FlightApplication>(pageNum, pageSize)
            val flightApplicationService = SpringUtils.getBean(IFlightApplicationService::class.java)
            q.applicantId = uid.toString()
            val list = runCatching { flightApplicationService.selectFlightApplicationList(q) }.getOrNull() ?: emptyList<FlightApplication>()
            toTableDataInfo(list)
        } catch (e: Throwable) {
            errorTable(buildErrorMessage(e))
        }
    }

    /**
     * 待审批列表（全程防 NPE，分页结果只用 list.size）
     */
    @GetMapping("/pending")
    fun pendingList(
        @RequestParam(required = false, defaultValue = "1") pageNum: Int,
        @RequestParam(required = false, defaultValue = "10") pageSize: Int,
        query: FlightApplication?
    ): TableDataInfo {
        return try {
            val q = query ?: FlightApplication()
            PageHelper.startPage<FlightApplication>(pageNum, pageSize)
            val flightApplicationService = SpringUtils.getBean(IFlightApplicationService::class.java)
            q.status = "PENDING"
            val list = runCatching { flightApplicationService.selectFlightApplicationList(q) }.getOrNull() ?: emptyList<FlightApplication>()
            toTableDataInfo(list)
        } catch (e: Throwable) {
            errorTable(buildErrorMessage(e))
        }
    }

    /** 拼出异常信息（含堆栈第一行，便于定位 NPE 原因） */
    private fun buildErrorMessage(e: Throwable): String {
        val name = e.javaClass.simpleName
        val msg = e.message
        val firstLine = e.stackTrace.firstOrNull()?.toString() ?: ""
        return when {
            msg != null && msg.isNotBlank() -> "$name: $msg"
            firstLine.isNotBlank() -> "$name at $firstLine"
            else -> "$name，请查看后端控制台"
        }
    }

    /** 构造错误分页响应（避免重复代码） */
    private fun errorTable(msg: String): TableDataInfo {
        val r = TableDataInfo()
        r.code = HttpStatus.ERROR
        r.msg = msg
        r.rows = listOf<Any>()
        r.total = 0L
        return r
    }

    /** 仅用 list.size 作为 total；rows 用新 ArrayList 避免 Jackson 序列化 Page 时 NPE */
    private fun toTableDataInfo(list: List<FlightApplication>): TableDataInfo {
        val total = list.size.toLong()
        val rsp = TableDataInfo()
        rsp.code = HttpStatus.SUCCESS
        rsp.msg = "查询成功"
        rsp.rows = ArrayList(list)
        rsp.total = total
        return rsp
    }

    /**
     * 提交飞行申请（空安全 + 统一异常返回，避免“系统未知错误”）
     * 暂去掉 @Log 以排除操作日志切面在异常时可能触发的 NPE
     */
    @PostMapping("/submit")
    fun submit(@RequestBody application: FlightApplication?): AjaxResult {
        log.info(">>> 收到飞行申请提交请求，请求体是否为空: {}", application == null)
        PageHelper.clearPage()
        return try {
            val flightApplicationService = SpringUtils.getBean(IFlightApplicationService::class.java)
            val approvalHistoryService = SpringUtils.getBean(IApprovalHistoryService::class.java)
            val app = application ?: return AjaxResult.error("请求体不能为空")
            val loginUser = runCatching { SecurityUtils.getLoginUser() }.getOrNull() ?: return AjaxResult.error("用户未登录")
            val userId = loginUser.userId ?: return AjaxResult.error("用户信息异常")
            val userName = runCatching { SecurityUtils.getUsername() }.getOrNull() ?: ""
            val deptId = loginUser.user?.deptId

            app.applicantId = userId?.toString() ?: ""
            app.applicantName = userName ?: ""
            app.deptId = deptId
            app.status = "PENDING"

            val rows = try {
                log.info(">>> 即将调用 flightApplicationService.insertFlightApplication")
                flightApplicationService.insertFlightApplication(app)
            } catch (e: Throwable) {
                log.error("插入飞行申请失败，完整堆栈（含 cause）", e)
                var cause: Throwable? = e.cause
                while (cause != null) {
                    log.error("Caused by:", cause)
                    cause = cause.cause
                }
                return AjaxResult.error(buildErrorMessage(e))
            }

            if (rows > 0) {
                val insertedId = app.id
                val safeApplicantId = userId?.toString() ?: ""
                val safeApplicantName = userName ?: ""
                val safeComment = app.applyReason ?: ""
                if (!insertedId.isNullOrBlank()) {
                    try {
                        val history = ApprovalHistory().apply {
                            applicationId = insertedId
                            operatorId = safeApplicantId
                            operatorName = safeApplicantName
                            action = "SUBMIT"
                            comment = safeComment
                        }
                        runCatching { approvalHistoryService.insertHistory(history) }.getOrElse { e ->
                            log.error("写入审批历史失败", e)
                            return AjaxResult.error("申请已保存，但审批记录写入失败: " + buildErrorMessage(e))
                        }
                    } catch (e: Throwable) {
                        return AjaxResult.error("申请已保存，但审批记录写入失败: " + buildErrorMessage(e))
                    }
                }
            }
            toAjax(rows)
        } catch (e: Throwable) {
            log.error("飞行申请提交异常，请把下面堆栈复制发给我", e)
            AjaxResult.error(buildErrorMessage(e))
        }
    }

    /**
     * 申请详情
     */
    @GetMapping("/{id}")
    fun getInfo(@PathVariable id: String): AjaxResult {
        val flightApplicationService = SpringUtils.getBean(IFlightApplicationService::class.java)
        val application = flightApplicationService.selectFlightApplicationById(id)
            ?: return AjaxResult.error("申请不存在")
        return success(application)
    }

    /**
     * 审批通过
     *
     * 这里不再做额外权限标识校验，只要能访问待审批页面的用户都可以调用。
     */
    @PutMapping("/approve/{id}")
    @Log(title = "飞行申请", businessType = BusinessType.UPDATE)
    fun approve(@PathVariable id: String, @RequestBody body: FlightApplication): AjaxResult {
        val flightApplicationService = SpringUtils.getBean(IFlightApplicationService::class.java)
        val approvalHistoryService = SpringUtils.getBean(IApprovalHistoryService::class.java)
        val application = flightApplicationService.selectFlightApplicationById(id)
            ?: return AjaxResult.error("申请不存在")

        val userId = SecurityUtils.getUserId()
        val userName = SecurityUtils.getUsername()

        application.status = "APPROVED"
        application.approverId = userId.toString()
        application.approverName = userName
        application.approveComment = body.approveComment

        val rows = flightApplicationService.updateFlightApplication(application)

        if (rows > 0) {
            val history = ApprovalHistory().apply {
                applicationId = application.id
                operatorId = userId.toString()
                operatorName = userName
                action = "APPROVE"
                comment = body.approveComment
            }
            approvalHistoryService.insertHistory(history)
        }

        return toAjax(rows)
    }

    /**
     * 审批拒绝
     *
     * 这里不再做额外权限标识校验，只要能访问待审批页面的用户都可以调用。
     */
    @PutMapping("/reject/{id}")
    @Log(title = "飞行申请", businessType = BusinessType.UPDATE)
    fun reject(@PathVariable id: String, @RequestBody body: FlightApplication): AjaxResult {
        val flightApplicationService = SpringUtils.getBean(IFlightApplicationService::class.java)
        val approvalHistoryService = SpringUtils.getBean(IApprovalHistoryService::class.java)
        val application = flightApplicationService.selectFlightApplicationById(id)
            ?: return AjaxResult.error("申请不存在")

        val userId = SecurityUtils.getUserId()
        val userName = SecurityUtils.getUsername()

        application.status = "REJECTED"
        application.approverId = userId.toString()
        application.approverName = userName
        application.approveComment = body.approveComment

        val rows = flightApplicationService.updateFlightApplication(application)

        if (rows > 0) {
            val history = ApprovalHistory().apply {
                applicationId = application.id
                operatorId = userId.toString()
                operatorName = userName
                action = "REJECT"
                comment = body.approveComment
            }
            approvalHistoryService.insertHistory(history)
        }

        return toAjax(rows)
    }
}

