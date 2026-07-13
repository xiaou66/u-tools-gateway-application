package com.ai.gateway.module.ai.mcp.token.service;

import com.ai.gateway.framework.common.emums.CommonStatusEnum;
import com.ai.gateway.framework.common.exception.enums.GlobalErrorCodeConstants;
import com.ai.gateway.framework.common.pojo.PageResult;
import com.ai.gateway.module.ai.mcp.token.controller.admin.vo.AdminAiMcpTokenPageReqVO;
import com.ai.gateway.module.ai.mcp.token.controller.admin.vo.AdminAiMcpTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreateMcpAccessTokenReqVO;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppCreatedMcpAccessTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.controller.app.vo.AppMcpAccessTokenRespVO;
import com.ai.gateway.module.ai.mcp.token.dal.dataobject.AiMcpAccessTokenDO;
import com.ai.gateway.module.ai.mcp.token.dal.mapper.AiMcpAccessTokenMapper;
import com.ai.gateway.module.ai.mcp.token.dto.McpAccessContext;
import com.ai.gateway.module.ai.project.dal.dataobject.AiProjectDO;
import com.ai.gateway.module.ai.project.dal.mapper.AiProjectMapper;
import com.ai.gateway.module.ai.relation.dal.mapper.AiProjectScenarioRelMapper;
import com.ai.gateway.module.ai.scenario.dal.dataobject.AiScenarioDO;
import com.ai.gateway.module.ai.scenario.dal.mapper.AiScenarioMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

import static com.ai.gateway.framework.common.exception.ServiceExceptionHelper.exception;

/**
 * MCP Access Token 服务实现，负责用户级 Gateway MCP 令牌生命周期。
 */
@Service
@RequiredArgsConstructor
public class AiMcpAccessTokenServiceImpl implements AiMcpAccessTokenService {
    /** Token 明文前缀，用于快速区分 Gateway MCP Token 与其他登录令牌。 */
    private static final String TOKEN_PREFIX = "uai_mcp_";

    /** Token 随机字节数，保证本地配置长期使用时仍有足够熵。 */
    private static final int TOKEN_RANDOM_BYTES = 32;

    private final AiMcpAccessTokenMapper tokenMapper;
    private final AiProjectMapper projectMapper;
    private final AiScenarioMapper scenarioMapper;
    private final AiProjectScenarioRelMapper projectScenarioRelMapper;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 创建用户 Token，明文只通过响应返回一次，数据库只保存哈希。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppCreatedMcpAccessTokenRespVO createToken(Long userId, AppCreateMcpAccessTokenReqVO req) {
        AiProjectDO project = validateProject(req.getProjectId());
        validateScenarioBinding(project.getId(), req.getScenarioId());
        String plainToken = generateToken();
        AiMcpAccessTokenDO token = newToken(userId, req, plainToken);
        tokenMapper.insert(token);
        return createdResp(token, plainToken);
    }

    /**
     * 查询用户 Token 元数据，不返回 Token 明文或哈希。
     */
    @Override
    public List<AppMcpAccessTokenRespVO> listTokens(Long userId) {
        return tokenMapper.selectByUserId(userId).stream()
                .map(this::tokenResp)
                .toList();
    }

    /**
     * 禁用用户自己的 Token。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableToken(Long userId, Long tokenId) {
        AiMcpAccessTokenDO token = validateOwnedToken(userId, tokenId);
        token.setStatus(CommonStatusEnum.DISABLE.getStatus());
        tokenMapper.updateById(token);
    }

    /** 用户禁用事件在同一事务内批量撤销机器凭据。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public long disableAllByUserId(Long userId) {
        return tokenMapper.disableEnabledByUserId(userId);
    }

    /** 全局分页仅转换到不含凭据字段的专用响应类型。 */
    @Override
    public PageResult<AdminAiMcpTokenRespVO> pageAll(AdminAiMcpTokenPageReqVO req) {
        Page<AiMcpAccessTokenDO> page = tokenMapper.selectAdminPage(
                new Page<>(req.getPageNo(), req.getPageSize()), req.getUserId(), req.getStatus());
        return new PageResult<>(page.getRecords().stream().map(this::adminTokenResp).toList(), page.getTotal());
    }

    /** 全局禁用要求目标真实存在，避免静默报告成功。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableAny(Long tokenId) {
        AiMcpAccessTokenDO token = tokenMapper.selectById(tokenId);
        if (token == null) {
            throw exception(GlobalErrorCodeConstants.NOT_FOUND, "MCP Token 不存在");
        }
        token.setStatus(CommonStatusEnum.DISABLE.getStatus());
        tokenMapper.updateById(token);
    }

    /**
     * 删除用户自己的 Token，物理删除不会影响审计表中的 tokenId 历史记录。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteToken(Long userId, Long tokenId) {
        validateOwnedToken(userId, tokenId);
        tokenMapper.deleteById(tokenId);
    }

    /**
     * 认证 Gateway MCP 明文 Token。
     */
    @Override
    public AiMcpAccessTokenDO authenticate(String plainToken) {
        AiMcpAccessTokenDO token = tokenMapper.selectByTokenHash(hashToken(plainToken))
                .filter(item -> CommonStatusEnum.isEnable(item.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.UNAUTHORIZED, "MCP Token 无效或已禁用"));
        if (isExpired(token)) {
            throw exception(GlobalErrorCodeConstants.UNAUTHORIZED, "MCP Token 已过期");
        }
        return token;
    }

    /**
     * 每次请求重新解析项目和场景，避免长连接继续使用过期权限快照。
     */
    @Override
    public McpAccessContext authenticateAndResolve(String plainToken, String remoteIp) {
        AiMcpAccessTokenDO token = authenticate(plainToken);
        AiProjectDO project = validateProject(token.getProjectId());
        AiScenarioDO scenario = resolveScenario(project, token.getScenarioId());
        token.setLastUsedTime(LocalDateTime.now());
        token.setLastUsedIp(remoteIp);
        tokenMapper.updateById(token);
        return new McpAccessContext(token.getId(), token.getUserId(), project.getKey(), scenario.getKey());
    }

    private AiMcpAccessTokenDO newToken(Long userId, AppCreateMcpAccessTokenReqVO req, String plainToken) {
        AiMcpAccessTokenDO token = new AiMcpAccessTokenDO();
        token.setUserId(userId);
        token.setName(req.getName());
        token.setProjectId(req.getProjectId());
        token.setScenarioId(req.getScenarioId());
        token.setExpiresAt(req.getExpiresAt());
        token.setTokenHash(hashToken(plainToken));
        token.setStatus(CommonStatusEnum.ENABLE.getStatus());
        return token;
    }

    private AiProjectDO validateProject(Long projectId) {
        AiProjectDO project = projectMapper.selectById(projectId);
        if (project == null || !CommonStatusEnum.isEnable(project.getStatus())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目不存在或已禁用");
        }
        return project;
    }

    private void validateScenarioBinding(Long projectId, Long scenarioId) {
        if (scenarioId == null) {
            return;
        }
        AiScenarioDO scenario = scenarioMapper.selectById(scenarioId);
        if (scenario == null || !CommonStatusEnum.isEnable(scenario.getStatus())) {
            throw exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景不存在或已禁用");
        }
        projectScenarioRelMapper.selectByUnique(projectId, scenarioId)
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "场景未绑定当前项目"));
    }

    private AiScenarioDO resolveScenario(AiProjectDO project, Long scenarioId) {
        if (scenarioId != null) {
            validateScenarioBinding(project.getId(), scenarioId);
            return scenarioMapper.selectById(scenarioId);
        }
        String scenarioKey = project.getDefaultScenarioKey();
        AiScenarioDO scenario = scenarioMapper.selectByKey(scenarioKey)
                .filter(item -> CommonStatusEnum.isEnable(item.getStatus()))
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目默认场景不存在或已禁用"));
        projectScenarioRelMapper.selectByUnique(project.getId(), scenario.getId())
                .orElseThrow(() -> exception(GlobalErrorCodeConstants.BAD_REQUEST, "项目默认场景未绑定当前项目"));
        return scenario;
    }

    private boolean isExpired(AiMcpAccessTokenDO token) {
        return token.getExpiresAt() != null && !token.getExpiresAt().isAfter(LocalDateTime.now());
    }

    private AiMcpAccessTokenDO validateOwnedToken(Long userId, Long tokenId) {
        AiMcpAccessTokenDO token = tokenMapper.selectById(tokenId);
        if (token != null && Objects.equals(token.getUserId(), userId)) {
            return token;
        }
        throw exception(GlobalErrorCodeConstants.NOT_FOUND, "MCP Token 不存在");
    }

    private String generateToken() {
        byte[] randomBytes = new byte[TOKEN_RANDOM_BYTES];
        secureRandom.nextBytes(randomBytes);
        return TOKEN_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private String hashToken(String plainToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(plainToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 不可用", ex);
        }
    }

    private AppCreatedMcpAccessTokenRespVO createdResp(AiMcpAccessTokenDO token, String plainToken) {
        AppCreatedMcpAccessTokenRespVO resp = new AppCreatedMcpAccessTokenRespVO();
        resp.setId(token.getId());
        resp.setName(token.getName());
        resp.setPlainToken(plainToken);
        resp.setProjectId(token.getProjectId());
        resp.setScenarioId(token.getScenarioId());
        resp.setStatus(token.getStatus());
        resp.setExpiresAt(token.getExpiresAt());
        resp.setCreateTime(token.getCreateTime());
        return resp;
    }

    private AppMcpAccessTokenRespVO tokenResp(AiMcpAccessTokenDO token) {
        AppMcpAccessTokenRespVO resp = new AppMcpAccessTokenRespVO();
        resp.setId(token.getId());
        resp.setName(token.getName());
        resp.setProjectId(token.getProjectId());
        resp.setScenarioId(token.getScenarioId());
        resp.setStatus(token.getStatus());
        resp.setExpiresAt(token.getExpiresAt());
        resp.setCreateTime(token.getCreateTime());
        resp.setLastUsedTime(token.getLastUsedTime());
        resp.setLastUsedIp(token.getLastUsedIp());
        return resp;
    }

    /** 转换全局管理元数据，响应类型不定义明文和哈希字段。 */
    private AdminAiMcpTokenRespVO adminTokenResp(AiMcpAccessTokenDO token) {
        AdminAiMcpTokenRespVO resp = new AdminAiMcpTokenRespVO();
        resp.setId(token.getId());
        resp.setUserId(token.getUserId());
        resp.setName(token.getName());
        resp.setProjectId(token.getProjectId());
        resp.setScenarioId(token.getScenarioId());
        resp.setStatus(token.getStatus());
        resp.setExpiresAt(token.getExpiresAt());
        resp.setLastUsedTime(token.getLastUsedTime());
        resp.setLastUsedIp(token.getLastUsedIp());
        resp.setCreateTime(token.getCreateTime());
        return resp;
    }
}
