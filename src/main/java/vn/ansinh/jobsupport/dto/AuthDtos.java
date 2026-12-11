package vn.ansinh.jobsupport.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.ansinh.jobsupport.entity.enums.AccountStatus;
import vn.ansinh.jobsupport.entity.enums.Role;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;

import java.time.LocalDate;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank(message = "Vui lòng nhập email hoặc số điện thoại")
            String identifier,
            @NotBlank(message = "Vui lòng nhập mật khẩu")
            String password
    ) {}

    public record RegisterSeekerRequest(
            @NotBlank(message = "Họ và tên không được để trống")
            @Size(max = 150)
            String fullName,
            @NotBlank(message = "Email không được để trống")
            @Email(message = "Email không đúng định dạng")
            String email,
            @NotBlank(message = "Số điện thoại không được để trống")
            @Pattern(regexp = "^0[0-9]{9,10}$", message = "Số điện thoại Việt Nam phải bắt đầu bằng 0 và gồm 10-11 chữ số")
            String phone,
            @NotBlank(message = "Mật khẩu không được để trống")
            @Size(min = 6, max = 100, message = "Mật khẩu tối thiểu 6 ký tự")
            String password,
            @Pattern(regexp = "^$|^[0-9]{12}$", message = "Số CCCD phải gồm đúng 12 chữ số")
            String cccdNumber,
            String province,
            String district,
            Double latitude,
            Double longitude
    ) {}

    public record RegisterEmployerRequest(
            @NotBlank(message = "Tên người đại diện / liên hệ không được để trống")
            String fullName,
            @NotBlank(message = "Email không được để trống")
            @Email(message = "Email không đúng định dạng")
            String email,
            @NotBlank(message = "Số điện thoại không được để trống")
            @Pattern(regexp = "^0[0-9]{9,10}$", message = "Số điện thoại không đúng định dạng")
            String phone,
            @NotBlank(message = "Mật khẩu không được để trống")
            @Size(min = 6, max = 100, message = "Mật khẩu tối thiểu 6 ký tự")
            String password,
            @NotBlank(message = "Tên doanh nghiệp không được để trống")
            String companyName,
            @NotBlank(message = "Mã số thuế không được để trống")
            @Pattern(regexp = "^[0-9]{10}(-[0-9]{3})?$", message = "Mã số thuế phải gồm 10 số hoặc định dạng 10-3 số")
            String taxCode,
            Long industryId,
            String province,
            String district,
            String addressDetail,
            Double latitude,
            Double longitude,
            String businessLicenseUrl
    ) {}

    public record VneidOtpRequest(
            @NotBlank(message = "Vui lòng nhập số CCCD 12 chữ số")
            @Pattern(regexp = "^[0-9]{12}$", message = "Số CCCD phải gồm đúng 12 chữ số")
            String cccdNumber
    ) {}

    public record VneidOtpVerifyRequest(
            @NotBlank(message = "Vui lòng nhập số CCCD")
            @Pattern(regexp = "^[0-9]{12}$", message = "Số CCCD phải gồm đúng 12 chữ số")
            String cccdNumber,
            @NotBlank(message = "Vui lòng nhập mã OTP VNeID 6 chữ số")
            String otpCode
    ) {}

    public record VneidOtpResponse(
            String cccdNumber,
            String demoOtp,
            String parsedGender,
            Integer parsedBirthYear,
            LocalDate suggestedBirthDate,
            String message
    ) {}

    public record UserSummaryDto(
            Long id,
            String email,
            String phone,
            String fullName,
            Role role,
            AccountStatus status,
            VerificationStatus verificationStatus,
            Boolean vneidVerified
    ) {}

    public record AuthResponse(
            String token,
            UserSummaryDto user
    ) {}
}
