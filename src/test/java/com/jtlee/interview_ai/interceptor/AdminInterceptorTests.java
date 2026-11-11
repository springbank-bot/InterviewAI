package com.jtlee.interview_ai.interceptor;

import com.jtlee.interview_ai.entity.SysUser;
import com.jtlee.interview_ai.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminInterceptorTests {

    @Mock
    private SysUserMapper sysUserMapper;

    private AdminInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new AdminInterceptor(sysUserMapper);
    }

    @Test
    void allowsRegularUserToListQuestions() throws Exception {
        var request = request("GET", "/api/questions", 2L, "USER");
        var response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verifyNoInteractions(sysUserMapper);
    }

    @Test
    void rejectsRegularUserFromAdminGet() throws Exception {
        when(sysUserMapper.selectById(2L)).thenReturn(user(2L, "USER", 1));

        var request = request(
                "GET", "/api/admin/ai-calls/summary", 2L, "USER");
        var response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    @Test
    void allowsAdminToReadAdminGet() throws Exception {
        when(sysUserMapper.selectById(2L)).thenReturn(user(2L, "ADMIN", 1));

        var request = request(
                "GET", "/api/admin/ai-calls/summary", 2L, "ADMIN");
        var response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void rejectsOldAdminTokenWhenDatabaseRoleIsUser() throws Exception {
        when(sysUserMapper.selectById(2L)).thenReturn(user(2L, "USER", 1));

        // 模拟旧 token 仍带有 ADMIN 角色，但数据库中的当前角色已是 USER。
        var request = request(
                "GET", "/api/admin/ai-calls/summary", 2L, "ADMIN");
        var response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    @Test
    void rejectsDisabledAdminAccount() throws Exception {
        when(sysUserMapper.selectById(2L)).thenReturn(user(2L, "ADMIN", 0));

        var request = request(
                "GET", "/api/admin/ai-calls/summary", 2L, "ADMIN");
        var response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    @Test
    void rejectsRegularUserFromCreatingQuestions() throws Exception {
        when(sysUserMapper.selectById(2L)).thenReturn(user(2L, "USER", 1));

        var request = request("POST", "/api/questions", 2L, "USER");
        var response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    private MockHttpServletRequest request(
            String method, String path, Long userId, String tokenRole) {
        var request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        request.setAttribute("userId", userId);
        request.setAttribute("role", tokenRole);
        return request;
    }

    private SysUser user(Long id, String role, Integer status) {
        var user = new SysUser();
        user.setId(id);
        user.setRole(role);
        user.setStatus(status);
        return user;
    }
}