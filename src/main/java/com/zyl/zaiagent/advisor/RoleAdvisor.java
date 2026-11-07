package com.zyl.zaiagent.advisor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.api.*;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 角色权限校验
 * 在进入模型前拦截：从请求上下文(adviseContext)读取当前用户角色，
 * 与本 Advisor 配置的可访问角色比对，不通过则短路返回拒绝响应，不再调用后续链。
 * <p>
 * 不同用户/角色的区分方式：为不同接口(或不同 ChatClient)装配携带不同 allowedRoles 的 RoleAdvisor 实例，
 * 调用时通过 advisor 参数写入当前用户角色，例如：
 * <pre>
 * chatClient.prompt()
 *     .advisors(a -&gt; a.param(RoleAdvisor.ROLE_CONTEXT_KEY, "ADMIN"))
 *     .user("...").call().content();
 * </pre>
 */
@Slf4j
public class RoleAdvisor implements CallAroundAdvisor, StreamAroundAdvisor {

    /** 从 adviseContext 中读取当前用户角色时使用的 key */
    public static final String ROLE_CONTEXT_KEY = "userRole";

    /** 默认拒绝提示语 */
    private static final String DEFAULT_DENIED_MESSAGE = "抱歉，您没有权限访问该功能。";

    /** 该 Advisor 允许访问的角色集合（为空表示不做角色限制，仅要求已登录/有角色） */
    private final Set<String> allowedRoles;

    /** 是否要求必须携带角色（匿名一律拒绝），默认 true */
    private final boolean requireRole;

    private final String roleContextKey;

    private final String deniedMessage;

    private final int order;

    public RoleAdvisor(String... allowedRoles) {
        this(true, DEFAULT_DENIED_MESSAGE, 0, allowedRoles);
    }

    public RoleAdvisor(boolean requireRole, String deniedMessage, int order, String... allowedRoles) {
        this(requireRole, deniedMessage, order, ROLE_CONTEXT_KEY, allowedRoles);
    }

    public RoleAdvisor(boolean requireRole, String deniedMessage, int order, String roleContextKey, String... allowedRoles) {
        this.allowedRoles = new LinkedHashSet<>();
        if (allowedRoles != null) {
            Arrays.stream(allowedRoles)
                    .filter(r -> r != null && !r.isBlank())
                    .map(String::trim)
                    .forEach(this.allowedRoles::add);
        }
        this.requireRole = requireRole;
        this.deniedMessage = (deniedMessage == null || deniedMessage.isBlank())
                ? DEFAULT_DENIED_MESSAGE : deniedMessage;
        this.order = order;
        this.roleContextKey = (roleContextKey == null || roleContextKey.isBlank())
                ? ROLE_CONTEXT_KEY : roleContextKey;
    }

    @Override
    public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        String role = currentRole(advisedRequest);
        if (!hasPermission(role)) {
            log.warn("权限校验未通过，拦截请求。当前角色=[{}]，可访问角色={}", role, allowedRoles);
            throw new AdvisorDeniedException(deniedMessage);
        }
        return chain.nextAroundCall(advisedRequest);
    }

    @Override
    public Flux<AdvisedResponse> aroundStream(AdvisedRequest advisedRequest, StreamAroundAdvisorChain chain) {
        String role = currentRole(advisedRequest);
        if (!hasPermission(role)) {
            log.warn("权限校验未通过，拦截流式请求。当前角色=[{}]，可访问角色={}", role, allowedRoles);
            return Flux.error(new AdvisorDeniedException(deniedMessage));
        }
        return chain.nextAroundStream(advisedRequest);
    }

    /**
     * 读取当前用户角色：优先从 adviseContext 取；兼容从 params 取。返回 null 表示匿名/未携带。
     */
    private String currentRole(AdvisedRequest advisedRequest) {
        Map<String, Object> context = advisedRequest.adviseContext();
        if (context != null) {
            Object value = context.get(roleContextKey);
            if (value == null) {
                value = context.get(roleContextKey.toLowerCase());
            }
            if (value != null) {
                String role = String.valueOf(value).trim();
                return role.isEmpty() ? null : role;
            }
        }
        return null;
    }

    private boolean hasPermission(String role) {
        if (role == null) {
            // 匿名：requireRole=true 时拒绝；否则仅当配置了具体角色时拒绝
            return !requireRole && allowedRoles.isEmpty();
        }
        if (allowedRoles.isEmpty()) {
            // 未限制具体角色：只要携带了角色即放行
            return true;
        }
        return allowedRoles.stream().anyMatch(r -> r.equalsIgnoreCase(role));
    }

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public int getOrder() {
        return this.order;
    }
}
