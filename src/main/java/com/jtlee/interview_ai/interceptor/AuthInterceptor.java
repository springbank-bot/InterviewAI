package com.jtlee.interview_ai.interceptor;

import com.jtlee.interview_ai.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public AuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws IOException {
        String authorization = request.getHeader("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {
            writeUnauthorized(
                    response,
                    "未登录或令牌格式错误"
            );
            return false;
        }

        String token = authorization.substring(7);

        try {
            Claims claims = jwtUtil.parseToken(token);

            Number userId = (Number) claims.get("userId");
            String username = claims.getSubject();
            String role = (String) claims.get("role");

            request.setAttribute("userId", userId.longValue());
            request.setAttribute("username", username);
            request.setAttribute("role", role);

            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            writeUnauthorized(
                    response,
                    "令牌无效或已过期"
            );
            return false;
        }
    }

    private void writeUnauthorized(
            HttpServletResponse response,
            String message
    ) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(
                "application/json;charset=UTF-8"
        );

        response.getWriter().write(
                "{\"code\":401,\"message\":\""
                        + message
                        + "\"}"
        );
    }
}