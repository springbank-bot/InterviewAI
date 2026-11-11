package com.jtlee.interview_ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jtlee.interview_ai.dto.RegisterRequest;
import com.jtlee.interview_ai.entity.SysUser;
import com.jtlee.interview_ai.mapper.SysUserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.jtlee.interview_ai.dto.LoginRequest;

@Service
public class SysUserService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailEncryptionService emailEncryption;

    public SysUserService(
            SysUserMapper sysUserMapper,
            PasswordEncoder passwordEncoder,
            EmailEncryptionService emailEncryption
    ) {
        this.sysUserMapper = sysUserMapper;
        this.passwordEncoder = passwordEncoder;
        this.emailEncryption = emailEncryption;
    }

    public boolean usernameExists(String username) {
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, username)
        );

        return count > 0;
    }

    public boolean emailExists(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }

        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getEmailHash, emailEncryption.lookupHash(email))
        );

        return count > 0;
    }

    public SysUser register(RegisterRequest request) {
        SysUser user = new SysUser();

        user.setUsername(request.getUsername().trim());
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );
        user.setRealName(request.getRealName());
        user.setEmail(emailEncryption.encrypt(request.getEmail()));
        user.setEmailHash(emailEncryption.lookupHash(request.getEmail()));
        user.setRole("USER");
        user.setStatus(1);

        sysUserMapper.insert(user);
        user.setEmail(emailEncryption.decrypt(user.getEmail()));
        return user;
    }

    public SysUser login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(
                                SysUser::getUsername,
                                request.getUsername().trim()
                        )
        );

        if (user == null) {
            return null;
        }

        boolean passwordCorrect = passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
        );

        if (!passwordCorrect) {
            return null;
        }

        user.setEmail(emailEncryption.decrypt(user.getEmail()));
        return user;
    }

    public SysUser getById(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user != null) user.setEmail(emailEncryption.decrypt(user.getEmail()));
        return user;
    }
}
