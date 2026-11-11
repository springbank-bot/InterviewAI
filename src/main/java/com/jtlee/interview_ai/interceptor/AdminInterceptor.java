package com.jtlee.interview_ai.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import com.jtlee.interview_ai.entity.SysUser;
import com.jtlee.interview_ai.mapper.SysUserMapper;

import java.io.IOException;

@Component
public class AdminInterceptor implements HandlerInterceptor {

    private final SysUserMapper sysUserMapper;

    public AdminInterceptor(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws IOException {

        if ("GET".equalsIgnoreCase(request.getMethod())
                && "/api/questions".equals(request.getServletPath())) {
            return true;
        }


        Object userIdValue = request.getAttribute("userId");
        SysUser user = userIdValue instanceof Number userId
                ? sysUserMapper.selectById(userId.longValue())
                : null;

        if (user == null
                || !Integer.valueOf(1).equals(user.getStatus())
                || !"ADMIN".equals(user.getRole())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType(
                    "application/json;charset=UTF-8");
            response.getWriter().write(
                    "{\"code\":403,\"message\":\"需要管理员权限\"}"
            );
            return false;
        }

        return true;
    }
}