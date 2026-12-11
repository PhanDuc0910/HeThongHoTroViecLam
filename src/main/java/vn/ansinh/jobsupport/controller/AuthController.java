package vn.ansinh.jobsupport.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.ansinh.jobsupport.common.ApiResponse;
import vn.ansinh.jobsupport.dto.AuthDtos.*;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register/seeker")
    public ResponseEntity<ApiResponse<AuthResponse>> registerSeeker(@Valid @RequestBody RegisterSeekerRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Đăng ký tài khoản người tìm việc thành công!", authService.registerSeeker(req)));
    }

    @PostMapping("/register/employer")
    public ResponseEntity<ApiResponse<AuthResponse>> registerEmployer(@Valid @RequestBody RegisterEmployerRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Đăng ký doanh nghiệp thành công! Hồ sơ đang chờ Cán bộ xác thực.", authService.registerEmployer(req)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công!", authService.login(req)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserSummaryDto>> me(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser(user.getId())));
    }

    @PostMapping("/vneid/request-otp")
    public ResponseEntity<ApiResponse<VneidOtpResponse>> requestVneidOtp(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody VneidOtpRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Đã gửi mã xác thực VNeID (mô phỏng).", authService.requestVneidOtp(user.getId(), req)));
    }

    @PostMapping("/vneid/verify-otp")
    public ResponseEntity<ApiResponse<UserSummaryDto>> verifyVneidOtp(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody VneidOtpVerifyRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Xác thực định danh CCCD/VNeID thành công!", authService.verifyVneidOtp(user.getId(), req)));
    }
}
