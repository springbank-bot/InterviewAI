package com.jtlee.interview_ai.service;

import com.jtlee.interview_ai.dto.RegisterRequest;
import com.jtlee.interview_ai.dto.LoginRequest;
import com.jtlee.interview_ai.entity.SysUser;
import com.jtlee.interview_ai.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class SysUserServiceTests {
    private final SysUserMapper mapper = mock(SysUserMapper.class);
    private final EmailEncryptionService encryption = new EmailEncryptionService(
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final SysUserService service = new SysUserService(mapper, passwords, encryption);

    @Test void registrationStoresCiphertextButReturnsReadableEmail() {
        doAnswer(call -> {
            SysUser stored = call.getArgument(0);
            assertTrue(encryption.isEncrypted(stored.getEmail()));
            assertEquals(encryption.lookupHash("test@example.com"), stored.getEmailHash());
            assertTrue(passwords.matches("Test12345!", stored.getPassword()));
            return 1;
        }).when(mapper).insert(any(SysUser.class));
        RegisterRequest request = new RegisterRequest();
        request.setUsername("test"); request.setPassword("Test12345!"); request.setEmail("Test@Example.com");
        assertEquals("test@example.com", service.register(request).getEmail());
    }

    @Test void loginAndProfileDecryptStoredEmail() {
        SysUser stored = new SysUser();
        stored.setEmail(encryption.encrypt("test@example.com"));
        stored.setPassword(passwords.encode("Test12345!"));
        when(mapper.selectOne(any())).thenReturn(stored);
        LoginRequest request = new LoginRequest(); request.setUsername("test"); request.setPassword("Test12345!");
        assertEquals("test@example.com", service.login(request).getEmail());
        stored.setEmail(encryption.encrypt("test@example.com"));
        when(mapper.selectById(1L)).thenReturn(stored);
        assertEquals("test@example.com", service.getById(1L).getEmail());
    }
}
