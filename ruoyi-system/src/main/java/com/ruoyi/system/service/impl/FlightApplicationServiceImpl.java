package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.FlightApplication;
import com.ruoyi.system.mapper.FlightApplicationMapper;
import com.ruoyi.system.service.IFlightApplicationService;

/**
 * 飞行申请 Service 实现
 */
@Service
public class FlightApplicationServiceImpl implements IFlightApplicationService
{
    @Autowired
    private FlightApplicationMapper flightApplicationMapper;

    @Override
    public FlightApplication selectFlightApplicationById(String id)
    {
        return flightApplicationMapper.selectFlightApplicationById(id);
    }

    @Override
    public List<FlightApplication> selectFlightApplicationList(FlightApplication application)
    {
        return flightApplicationMapper.selectFlightApplicationList(application);
    }

    @Override
    public int insertFlightApplication(FlightApplication application)
    {
        if (StringUtils.isEmpty(application.getId()))
        {
            application.setId(UUID.randomUUID().toString());
        }
        if (application.getApplyTime() == null)
        {
            application.setApplyTime(new Date());
        }
        return flightApplicationMapper.insertFlightApplication(application);
    }

    @Override
    public int updateFlightApplication(FlightApplication application)
    {
        return flightApplicationMapper.updateFlightApplication(application);
    }

    @Override
    public FlightApplication selectLatestByTaskInfoId(String taskInfoId)
    {
        return flightApplicationMapper.selectLatestByTaskInfoId(taskInfoId);
    }
}

