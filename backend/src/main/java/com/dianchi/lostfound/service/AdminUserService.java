package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.common.PageResult;
import com.dianchi.lostfound.dto.UserAdminVO;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.LoginUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 管理后台用户管理：查看用户、禁用/解禁、重置密码 */
@Service
public class AdminUserService {

    /** 重置后的默认密码，与示例学生账号保持一致 */
    public static final String DEFAULT_PASSWORD = "123456";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResult<UserAdminVO> page(String keyword, int page, int size) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        PageRequest pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.ASC, "id"));
        Page<User> result = userRepository.search(kw, pageable);
        List<UserAdminVO> list = result.getContent().stream().map(UserAdminVO::from).toList();
        return new PageResult<>(list, result.getTotalElements(), Math.max(page, 1), Math.max(size, 1));
    }

    /** 禁用或解禁账号；管理员自己的账号不允许禁用，避免把后台锁死 */
    @Transactional
    public UserAdminVO setEnabled(LoginUser operator, Long userId, Boolean enabled) {
        requireAdmin(operator);
        if (operator.id().equals(userId) && Boolean.FALSE.equals(enabled)) {
            throw new BusinessException("不能禁用当前登录的管理员账号");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException("用户不存在"));
        user.setEnabled(!Boolean.FALSE.equals(enabled));
        userRepository.save(user);
        return UserAdminVO.from(user);
    }

    /** 重置密码为 123456，返回被重置的账号名 */
    @Transactional
    public String resetPassword(LoginUser operator, Long userId) {
        requireAdmin(operator);
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException("用户不存在"));
        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        userRepository.save(user);
        return user.getUsername();
    }

    private void requireAdmin(LoginUser operator) {
        if (operator == null || !"ADMIN".equals(operator.role())) {
            throw new BusinessException(403, "只有管理员可以管理用户");
        }
    }
}
