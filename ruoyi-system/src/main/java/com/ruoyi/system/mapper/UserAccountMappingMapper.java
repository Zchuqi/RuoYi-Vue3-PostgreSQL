package com.ruoyi.system.mapper;

import org.apache.ibatis.annotations.Param;

/**
 * 无人机用户(_user.id) 与 若依用户(sys_user.user_id) 映射
 */
public interface UserAccountMappingMapper
{
    /**
     * 根据主系统用户 id 查询若依用户 id
     */
    Long selectRuoyiUserIdByCloudUserId(@Param("cloudUserId") String cloudUserId);
}
