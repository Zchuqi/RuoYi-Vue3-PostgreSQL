package com.ruoyi.system.mapper;

import java.util.List;

import com.ruoyi.system.domain.FlightApplication;

/**
 * 飞行申请 Mapper
 */
public interface FlightApplicationMapper
{
    /**
     * 根据ID查询
     */
    FlightApplication selectFlightApplicationById(String id);

    /**
     * 查询列表（支持按部门、状态等过滤）
     */
    List<FlightApplication> selectFlightApplicationList(FlightApplication application);

    /**
     * 新增
     */
    int insertFlightApplication(FlightApplication application);

    /**
     * 更新（用于修改状态、审批意见等）
     */
    int updateFlightApplication(FlightApplication application);

    /**
     * 根据任务ID查询该任务的最新一条申请
     */
    FlightApplication selectLatestByTaskInfoId(String taskInfoId);
}

