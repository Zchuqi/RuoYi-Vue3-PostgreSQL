package com.ruoyi.system.service.impl

import com.ruoyi.common.utils.StringUtils
import com.ruoyi.system.domain.FlightApplication
import com.ruoyi.system.mapper.FlightApplicationMapper
import com.ruoyi.system.service.IFlightApplicationService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import java.util.Date
import java.util.UUID

/**
 * 飞行申请 Service 实现（Kotlin 版）
 */
@Service
class FlightApplicationServiceImpl @Autowired constructor(
    private val flightApplicationMapper: FlightApplicationMapper
) : IFlightApplicationService {

    companion object {
        private val log = LoggerFactory.getLogger(FlightApplicationServiceImpl::class.java)
    }

    override fun selectFlightApplicationById(id: String): FlightApplication? {
        return flightApplicationMapper.selectFlightApplicationById(id)
    }

    override fun selectFlightApplicationList(application: FlightApplication): List<FlightApplication> {
        return flightApplicationMapper.selectFlightApplicationList(application) ?: emptyList()
    }

    override fun insertFlightApplication(application: FlightApplication): Int {
        log.info(">>> insertFlightApplication 进入，application==null: {}, mapper==null: {}", application == null, flightApplicationMapper == null)
        if (application == null) return 0
        if (StringUtils.isEmpty(application.id)) {
            application.id = UUID.randomUUID().toString()
        }
        if (application.applyTime == null) {
            application.applyTime = Date()
        }
        log.info(">>> 即将调用 mapper.insertFlightApplication")
        return try {
            flightApplicationMapper.insertFlightApplication(application)
        } catch (e: Throwable) {
            log.error(">>> mapper.insertFlightApplication 抛出异常", e)
            throw e
        }
    }

    override fun updateFlightApplication(application: FlightApplication): Int {
        return flightApplicationMapper.updateFlightApplication(application)
    }

    override fun selectLatestByTaskInfoId(taskInfoId: String): FlightApplication? {
        return flightApplicationMapper.selectLatestByTaskInfoId(taskInfoId)
    }
}

