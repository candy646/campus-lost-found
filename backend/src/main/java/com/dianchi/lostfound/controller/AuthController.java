package com.dianchi.lostfound.controller;

import com.dianchi.lostfound.common.ApiResponse;
import com.dianchi.lostfound.dto.AuthResponse;
import com.dianchi.lostfound.dto.LoginRequest;
import com.dianchi.lostfound.dto.RegisterRequest;
import com.dianchi.lostfound.dto.UserVO;
import com.dianchi.lostfound.security.CurrentUser;
import com.dianchi.lostfound.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserVO> me() {
        return ApiResponse.ok(authService.getUser(CurrentUser.id()));
    }

    /** 个人中心：资料 + 发布/认领统计 */
    @GetMapping("/profile")
    public ApiResponse<com.dianchi.lostfound.dto.ProfileVO> profile() {
        return ApiResponse.ok(authService.profile(CurrentUser.id()));
    }

    /** 修改昵称与手机号 */
    @PutMapping("/profile")
    public ApiResponse<com.dianchi.lostfound.dto.ProfileVO> updateProfile(
            @Valid @RequestBody com.dianchi.lostfound.dto.ProfileUpdateRequest request) {
        return ApiResponse.ok(authService.updateProfile(CurrentUser.id(), request));
    }

    /** 修改密码（校验原密码） */
    @PutMapping("/password")
    public ApiResponse<Void> changePassword(
            @Valid @RequestBody com.dianchi.lostfound.dto.PasswordChangeRequest request) {
        authService.changePassword(CurrentUser.id(), request);
        return ApiResponse.ok(null);
    }
}
