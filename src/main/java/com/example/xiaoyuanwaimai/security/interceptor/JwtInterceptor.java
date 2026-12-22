package com.example.xiaoyuanwaimai.security.interceptor;

import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.config.JwtProperties;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import com.example.xiaoyuanwaimai.security.util.JwtUtil;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * JWT 拦截器（系统设计文档 §5.1 / D-05）
 * 拦截 /api/**：校验签名与过期 → 填充 LoginUserContext → @RequireRole 前置授权。
 * 未登录/无效 token 返回 401，角色不符返回 403，返回体为统一 Result 结构。
 */
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final JwtProperties jwtProperties;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        // 1. 提取并校验 token
        String headerValue = request.getHeader(jwtProperties.getHeader());
        String token = jwtUtil.extractToken(headerValue);
        LoginUser loginUser = (token == null) ? null : jwtUtil.parseToken(token);
        if (loginUser == null) {
            writeError(response, ResultCode.UNAUTHORIZED.getCode(), ResultCode.UNAUTHORIZED.getMessage());
            return false;
        }

        // 2. 载入上下文
        LoginUserContext.set(loginUser);

        // 3. @RequireRole 方法级授权：方法优先于类级别
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && !Arrays.asList(requireRole.value()).contains(loginUser.getRole())) {
            writeError(response, ResultCode.FORBIDDEN.getCode(), ResultCode.FORBIDDEN.getMessage());
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        // 请求结束必须清理，防止线程复用导致串号（NFR-10 / AC-10）
        LoginUserContext.clear();
    }

    private void writeError(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(200);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
    }
}