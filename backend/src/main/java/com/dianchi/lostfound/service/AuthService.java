package com.dianchi.lostfound.service;

import com.dianchi.lostfound.common.BusinessException;
import com.dianchi.lostfound.dto.AuthResponse;
import com.dianchi.lostfound.dto.LoginRequest;
import com.dianchi.lostfound.dto.RegisterRequest;
import com.dianchi.lostfound.dto.UserVO;
import com.dianchi.lostfound.entity.User;
import com.dianchi.lostfound.repository.UserRepository;
import com.dianchi.lostfound.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final com.dianchi.lostfound.repository.ItemRepository itemRepository;
    private final com.dianchi.lostfound.repository.ClaimRepository claimRepository;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       com.dianchi.lostfound.repository.ItemRepository itemRepository,
                       com.dianchi.lostfound.repository.ClaimRepository claimRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.itemRepository = itemRepository;
        this.claimRepository = claimRepository;
    }

    /** 个人中心资料（含手机号与发布/认领统计） */
    @Transactional(readOnly = true)
    public com.dianchi.lostfound.dto.ProfileVO profile(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
        return new com.dianchi.lostfound.dto.ProfileVO(
                user.getId(), user.getUsername(), user.getNickname(), user.getPhone(), user.getRole(),
                user.getCreatedAt(),
                itemRepository.countByUserId(user.getId()),
                claimRepository.countByApplicantId(user.getId()));
    }

    /** 修改昵称、手机号 */
    @Transactional
    public com.dianchi.lostfound.dto.ProfileVO updateProfile(Long id, com.dianchi.lostfound.dto.ProfileUpdateRequest request) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
        if (request.nickname() != null) {
            if (request.nickname().isBlank()) {
                throw new BusinessException("昵称不能为空");
            }
            user.setNickname(request.nickname().trim());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        userRepository.save(user);
        return profile(id);
    }

    /** 修改密码：需校验原密码，新密码不能与原密码相同 */
    @Transactional
    public void changePassword(Long id, com.dianchi.lostfound.dto.PasswordChangeRequest request) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException("该用户名已被注册");
        }
        User user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname() == null || request.nickname().isBlank()
                ? request.username() : request.nickname());
        user.setPhone(request.phone());
        user.setRole("USER");
        userRepository.save(user);
        return toAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (!user.getEnabled()) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }
        return toAuthResponse(user);
    }

    public UserVO getUser(Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new BusinessException("用户不存在"));
        return new UserVO(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
    }

    private AuthResponse toAuthResponse(User user) {
        String token = jwtService.generateToken(user.getId(), user.getUsername(), user.getRole());
        UserVO vo = new UserVO(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
        return new AuthResponse(token, vo);
    }
}
