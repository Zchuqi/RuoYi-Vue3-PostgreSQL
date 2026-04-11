package com.ruoyi.web.controller.system;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;
import javax.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.UserAccountMappingMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

/**
 * 无人机主系统 JWT 兑换若依登录态（须与 JwtUtil.kt 中密钥、claims.userId 一致）
 */
@Anonymous
@RestController
public class SsoController
{
    private static final Logger log = LoggerFactory.getLogger(SsoController.class);

    @Resource
    private UserAccountMappingMapper userAccountMappingMapper;

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private SysPermissionService permissionService;

    @Resource
    private TokenService tokenService;

    @Value("${cloudSso.jwtSecret:onXtieks9Egot1leatherk1W613writem5e90toyH1ZmomentLXsunitijMxCCzanglesky}")
    private String cloudJwtSecret;

    @GetMapping("/sso/exchange")
    public AjaxResult exchange(@RequestParam("cloudToken") String cloudToken)
    {
        try
        {
            String cloudUserId = parseCloudUserId(cloudToken);
            if (cloudUserId == null || cloudUserId.isEmpty())
            {
                return AjaxResult.error("主系统Token无效或缺少userId");
            }

            Long ruoyiUserId = userAccountMappingMapper.selectRuoyiUserIdByCloudUserId(cloudUserId);
            if (ruoyiUserId == null)
            {
                log.warn("SSO 无账号映射: cloudUserId=[{}]（须在若依数据源库，常见库名 RuoYi，勿在无人机库 drone_exhibition 执行映射 SQL）", cloudUserId);
                return AjaxResult.error(
                    "未建立账号映射：主系统 JWT 内 userId=[" + cloudUserId + "]。"
                        + "请在若依连接的数据库（application-druid.yml 的 jdbc url，一般为库 RuoYi）的表 user_account_mapping 中插入对应行；"
                        + "可先执行 sql/merge_sso_mapping.sql 建表，再执行 sql/sso_map_binbat_as_ruoyi_admin.sql（若 id 非 1 请先在无人机库查 _user.id）。");
            }

            SysUser user = sysUserMapper.selectUserById(ruoyiUserId);
            if (user == null)
            {
                return AjaxResult.error("映射的若依用户不存在");
            }
            if (UserStatus.DELETED.getCode().equals(user.getDelFlag()))
            {
                return AjaxResult.error("若依用户已删除");
            }
            if (UserStatus.DISABLE.getCode().equals(user.getStatus()))
            {
                return AjaxResult.error("若依用户已停用");
            }

            Set<String> permissions = permissionService.getMenuPermission(user);
            LoginUser loginUser = new LoginUser(user.getUserId(), user.getDeptId(), user, permissions);
            String ruoyiToken = tokenService.createToken(loginUser);

            AjaxResult ajax = AjaxResult.success("SSO兑换成功");
            ajax.put(Constants.TOKEN, ruoyiToken);
            return ajax;
        }
        catch (Exception e)
        {
            log.error("SSO 兑换异常", e);
            String hint = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return AjaxResult.error("SSO 兑换失败（请确认 Redis、PostgreSQL 已启动，且 cloudSso.jwtSecret 与无人机 JwtUtil 一致）：" + hint);
        }
    }

    private String parseCloudUserId(String cloudToken)
    {
        try
        {
            String token = cloudToken;
            if (token.startsWith(Constants.TOKEN_PREFIX))
            {
                token = token.replace(Constants.TOKEN_PREFIX, "");
            }
            Claims claims = Jwts.parser()
                    .setSigningKey(getCloudSigningKey())
                    .parseClaimsJws(token)
                    .getBody();
            Object userId = claims.get("userId");
            return userId == null ? null : userId.toString();
        }
        catch (Exception e)
        {
            log.warn("解析主系统 JWT 失败: {}", e.getMessage());
            return null;
        }
    }

    private byte[] getCloudSigningKey()
    {
        try
        {
            return Base64.getDecoder().decode(cloudJwtSecret);
        }
        catch (IllegalArgumentException e)
        {
            return cloudJwtSecret.getBytes(StandardCharsets.UTF_8);
        }
    }
}
