package com.ruoyi.system.service

import com.ruoyi.system.domain.FlightApplication

/**
 * 飞行申请 Service 接口（Kotlin 版）
 */
interface IFlightApplicationService {

    /**
     * 根据ID查询
     */
    fun selectFlightApplicationById(id: String): FlightApplication?

    /**
     * 查询列表（按条件过滤）
     */
    fun selectFlightApplicationList(application: FlightApplication): List<FlightApplication>

    /**
     * 新增申请
     */
    fun insertFlightApplication(application: FlightApplication): Int

    /**
     * 更新申请（审批或修改）
     */
    fun updateFlightApplication(application: FlightApplication): Int

    /**
     * 根据任务ID查询最新一条申请
     */
    fun selectLatestByTaskInfoId(taskInfoId: String): FlightApplication?
}

