package com.ruoyi.system.service;

import java.util.List;

import com.ruoyi.system.domain.FlightApplication;

/**
 * 飞行申请 Service 接口
 */
public interface IFlightApplicationService
{
    /**
     * 根据ID查询
     */
    FlightApplication selectFlightApplicationById(String id);

    /**
     * 查询列表（按条件过滤）
     */
    List<FlightApplication> selectFlightApplicationList(FlightApplication application);

    /**
     * 新增申请
     */
    int insertFlightApplication(FlightApplication application);

    /**
     * 更新申请（审批或修改）
     */
    int updateFlightApplication(FlightApplication application);

    /**
     * 根据任务ID查询最新一条申请
     */
    FlightApplication selectLatestByTaskInfoId(String taskInfoId);
}

