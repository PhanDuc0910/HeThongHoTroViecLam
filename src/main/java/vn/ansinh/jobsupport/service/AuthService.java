package vn.ansinh.jobsupport.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;
import vn.ansinh.jobsupport.dto.AuthDtos.*;
import vn.ansinh.jobsupport.entity.EmployerProfile;
import vn.ansinh.jobsupport.entity.Industry;
import vn.ansinh.jobsupport.entity.JobSeekerProfile;
import vn.ansinh.jobsupport.entity.User;
import vn.ansinh.jobsupport.entity.enums.AccountStatus;
import vn.ansinh.jobsupport.entity.enums.NotificationType;
import vn.ansinh.jobsupport.entity.enums.Role;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;
import vn.ansinh.jobsupport.repository.EmployerProfileRepository;
import vn.ansinh.jobsupport.repository.IndustryRepository;
import vn.ansinh.jobsupport.repository.JobSeekerProfileRepository;
import vn.ansinh.jobsupport.repository.UserRepository;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.security.JwtTokenProvider;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JobSeekerProfileRepository seekerRepo;
    private final EmployerProfileRepository employerRepo;
    private final IndustryRepository industryRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final VneidMockService vneidMockService;
    private final NotificationService notificationService;

    public AuthService(UserRepository userRepository,
                       JobSeekerProfileRepository seekerRepo,
                       EmployerProfileRepository employerRepo,
                       IndustryRepository industryRepo,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       VneidMockService vneidMockService,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.seekerRepo = seekerRepo;
        this.employerRepo = employerRepo;
        this.industryRepo = industryRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.vneidMockService = vneidMockService;
        this.notificationService = notificationService;
    }

    @Transactional
    public AuthResponse registerSeeker(RegisterSeekerRequest req) {
        String email = req.email().trim().toLowerCase();
        String phone = req.phone().trim();
        validateUniqueEmailPhone(email, phone);

        String cccd = StringUtils.hasText(req.cccdNumber()) ? req.cccdNumber().trim() : null;
        VneidMockService.ParsedCccd parsedCccd = null;
        if (cccd != null) {
            parsedCccd = vneidMockService.parseAndValidateCccd(cccd);
            if (seekerRepo.existsByCccdNumber(cccd)) {
                throw new BusinessException("Số CCCD này đã được đăng ký trong hệ thống.");
            }
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.JOB_SEEKER);
        user.setStatus(AccountStatus.ACTIVE);
        user = userRepository.save(user);

        JobSeekerProfile profile = new JobSeekerProfile();
        profile.setUser(user);
        profile.setCccdNumber(cccd);
        if (parsedCccd != null) {
            profile.setGender(parsedCccd.gender());
            profile.setDateOfBirth(parsedCccd.suggestedBirthDate());
        }
        profile.setProvince(req.province());
        profile.setDistrict(req.district());
        profile.setLatitude(req.latitude());
        profile.setLongitude(req.longitude());
        profile.setVerificationStatus(VerificationStatus.UNSUBMITTED);
        seekerRepo.save(profile);

        notificationService.notifyUser(
                user,
                NotificationType.SYSTEM,
                "Chào mừng bạn đến với ViệcLàmAnSinh!",
                "Hãy xác thực VNeID, cập nhật kỹ năng và tải minh chứng thất nghiệp để nhận gợi ý việc làm phù hợp nhất.",
                "/seeker.html#profile"
        );

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse registerEmployer(RegisterEmployerRequest req) {
        String email = req.email().trim().toLowerCase();
        String phone = req.phone().trim();
        String taxCode = req.taxCode().trim();
        validateUniqueEmailPhone(email, phone);
        if (employerRepo.existsByTaxCode(taxCode)) {
            throw new BusinessException("Mã số thuế doanh nghiệp này đã tồn tại trên hệ thống.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.EMPLOYER);
        user.setStatus(AccountStatus.ACTIVE);
        user = userRepository.save(user);

        EmployerProfile ep = new EmployerProfile();
        ep.setUser(user);
        ep.setCompanyName(req.companyName().trim());
        ep.setTaxCode(taxCode);
        ep.setBusinessLicenseUrl(req.businessLicenseUrl());
        if (req.industryId() != null) {
            Industry ind = industryRepo.findById(req.industryId()).orElse(null);
            ep.setIndustry(ind);
        }
        ep.setContactPerson(req.fullName().trim());
        ep.setContactPhone(phone);
        ep.setProvince(req.province());
        ep.setDistrict(req.district());
        ep.setAddressDetail(req.addressDetail());
        ep.setLatitude(req.latitude());
        ep.setLongitude(req.longitude());
        ep.setVerificationStatus(VerificationStatus.PENDING);
        employerRepo.save(ep);

        notificationService.notifyAdmins(
                NotificationType.VERIFICATION,
                "Doanh nghiệp mới chờ xác thực",
                ep.getCompanyName() + " (MST: " + taxCode + ") vừa đăng ký và chờ duyệt giấy phép kinh doanh.",
                "/admin.html#employers"
        );

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String identifier = req.identifier().trim();
        User user = userRepository.findByEmailIgnoreCase(identifier)
                .or(() -> userRepository.findByPhone(identifier))
                .orElseThrow(() -> new BadCredentialsException("Email/SĐT hoặc mật khẩu không chính xác."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Email/SĐT hoặc mật khẩu không chính xác.");
        }
        if (user.getStatus() == AccountStatus.LOCKED) {
            String msg = "Tài khoản của bạn đã bị khóa."
                    + (StringUtils.hasText(user.getLockReason()) ? " Lý do: " + user.getLockReason() : "");
            throw new LockedException(msg);
        }
        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
        return toUserSummary(user);
    }

    @Transactional(readOnly = true)
    public VneidOtpResponse requestVneidOtp(Long userId, VneidOtpRequest req) {
        String cccd = req.cccdNumber().trim();
        if (seekerRepo.existsByCccdNumberAndUserIdNot(cccd, userId)) {
            throw new BusinessException("Số CCCD này đã thuộc về một tài khoản khác.");
        }
        return vneidMockService.requestOtp(userId, cccd);
    }

    @Transactional
    public UserSummaryDto verifyVneidOtp(Long userId, VneidOtpVerifyRequest req) {
        JobSeekerProfile profile = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new BusinessException("Chỉ tài khoản Người tìm việc mới có thể xác thực CCCD/VNeID.", HttpStatus.FORBIDDEN));

        String cccd = req.cccdNumber().trim();
        if (seekerRepo.existsByCccdNumberAndUserIdNot(cccd, userId)) {
            throw new BusinessException("Số CCCD này đã thuộc về một tài khoản khác.");
        }

        VneidMockService.ParsedCccd parsed = vneidMockService.verifyOtp(userId, cccd, req.otpCode());
        profile.setCccdNumber(cccd);
        profile.setVneidVerified(true);
        profile.setVneidVerifiedAt(LocalDateTime.now());
        if (profile.getGender() == null) profile.setGender(parsed.gender());
        if (profile.getDateOfBirth() == null) profile.setDateOfBirth(parsed.suggestedBirthDate());
        seekerRepo.save(profile);

        notificationService.notifyUser(
                profile.getUser(),
                NotificationType.VERIFICATION,
                "Xác thực định danh CCCD/VNeID thành công",
                "Số CCCD " + cccd + " của bạn đã được đối chiếu thành công qua cổng VNeID (mô phỏng).",
                "/seeker.html#profile"
        );
        return toUserSummary(profile.getUser());
    }

    private void validateUniqueEmailPhone(String email, String phone) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Email này đã được sử dụng.");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new BusinessException("Số điện thoại này đã được sử dụng.");
        }
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtTokenProvider.generateToken(new CustomUserDetails(user));
        return new AuthResponse(token, toUserSummary(user));
    }

    private UserSummaryDto toUserSummary(User user) {
        VerificationStatus verStatus = null;
        Boolean vneid = null;
        if (user.getRole() == Role.JOB_SEEKER) {
            var opt = seekerRepo.findDetailedByUserId(user.getId());
            if (opt.isPresent()) {
                verStatus = opt.get().getVerificationStatus();
                vneid = opt.get().isVneidVerified();
            }
        } else if (user.getRole() == Role.EMPLOYER) {
            var opt = employerRepo.findDetailedByUserId(user.getId());
            if (opt.isPresent()) {
                verStatus = opt.get().getVerificationStatus();
            }
        }
        return new UserSummaryDto(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                user.getFullName(),
                user.getRole(),
                user.getStatus(),
                verStatus,
                vneid
        );
    }
}
