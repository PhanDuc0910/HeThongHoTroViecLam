package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;
import vn.ansinh.jobsupport.dto.AdminDtos.*;
import vn.ansinh.jobsupport.dto.CatalogDtos.CourseDto;
import vn.ansinh.jobsupport.dto.CatalogDtos.CourseUpsertRequest;
import vn.ansinh.jobsupport.dto.CatalogDtos.SkillDto;
import vn.ansinh.jobsupport.dto.EmployerDtos.EmployerProfileDto;
import vn.ansinh.jobsupport.dto.MatchingDtos.JobCardDto;
import vn.ansinh.jobsupport.dto.SeekerDtos.SeekerProfileDto;
import vn.ansinh.jobsupport.entity.*;
import vn.ansinh.jobsupport.entity.enums.*;
import vn.ansinh.jobsupport.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AdminService {

    private final UserRepository userRepo;
    private final JobSeekerProfileRepository seekerRepo;
    private final EmployerProfileRepository employerRepo;
    private final JobPostingRepository jobRepo;
    private final ApplicationRepository appRepo;
    private final IndustryRepository industryRepo;
    private final CourseRepository courseRepo;
    private final SkillRepository skillRepo;
    private final JobService jobService;
    private final EmployerService employerService;
    private final SeekerService seekerService;
    private final ReportExportService reportExportService;
    private final NotificationService notificationService;

    public AdminService(UserRepository userRepo,
                        JobSeekerProfileRepository seekerRepo,
                        EmployerProfileRepository employerRepo,
                        JobPostingRepository jobRepo,
                        ApplicationRepository appRepo,
                        IndustryRepository industryRepo,
                        CourseRepository courseRepo,
                        SkillRepository skillRepo,
                        JobService jobService,
                        EmployerService employerService,
                        SeekerService seekerService,
                        ReportExportService reportExportService,
                        NotificationService notificationService) {
        this.userRepo = userRepo;
        this.seekerRepo = seekerRepo;
        this.employerRepo = employerRepo;
        this.jobRepo = jobRepo;
        this.appRepo = appRepo;
        this.industryRepo = industryRepo;
        this.courseRepo = courseRepo;
        this.skillRepo = skillRepo;
        this.jobService = jobService;
        this.employerService = employerService;
        this.seekerService = seekerService;
        this.reportExportService = reportExportService;
        this.notificationService = notificationService;
    }

    // --- 1. Kiểm duyệt tin tuyển dụng ---
    @Transactional(readOnly = true)
    public List<JobCardDto> listJobsForModeration(JobStatus status) {
        List<JobPosting> jobs = status != null
                ? jobRepo.findAllDetailedByStatus(status)
                : jobRepo.findAllDetailed();
        return jobs.stream()
                .map(j -> jobService.toJobCardDto(j, null, false))
                .toList();
    }

    @Transactional
    public JobCardDto moderateJob(Long adminUserId, Long jobId, ModerationDecisionRequest req) {
        User admin = userRepo.findById(adminUserId).orElseThrow();
        JobPosting job = jobRepo.findDetailedById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng."));

        if (!Boolean.TRUE.equals(req.approved()) && !StringUtils.hasText(req.reason())) {
            throw new BusinessException("Vui lòng nhập lý do từ chối tin tuyển dụng (phục vụ chống lừa đảo và phản hồi doanh nghiệp).");
        }

        job.setStatus(Boolean.TRUE.equals(req.approved()) ? JobStatus.APPROVED : JobStatus.REJECTED);
        job.setModerationNote(StringUtils.hasText(req.reason())
                ? req.reason().trim()
                : (Boolean.TRUE.equals(req.approved()) ? "Tin tuyển dụng hợp lệ, đã duyệt hiển thị." : ""));
        job.setModeratedBy(admin);
        job.setModeratedAt(LocalDateTime.now());
        jobRepo.save(job);

        notificationService.notifyUser(
                job.getEmployer().getUser(),
                NotificationType.JOB_MODERATION,
                Boolean.TRUE.equals(req.approved()) ? "Tin tuyển dụng đã được duyệt" : "Tin tuyển dụng bị từ chối",
                "Tin \"" + job.getTitle() + "\" "
                        + (Boolean.TRUE.equals(req.approved())
                        ? "đã được duyệt và hiển thị công khai tới người lao động."
                        : "bị từ chối. Lý do: " + job.getModerationNote()),
                "/employer.html#jobs"
        );
        return jobService.toJobCardDto(job, null, false);
    }

    // --- 2. Xác thực Doanh nghiệp ---
    @Transactional(readOnly = true)
    public List<EmployerProfileDto> listEmployers(VerificationStatus status) {
        return employerRepo.findAllDetailed().stream()
                .filter(e -> status == null || e.getVerificationStatus() == status)
                .map(employerService::toProfileDto)
                .toList();
    }

    @Transactional
    public EmployerProfileDto verifyEmployer(Long adminUserId, Long employerId, VerificationDecisionRequest req) {
        User admin = userRepo.findById(adminUserId).orElseThrow();
        EmployerProfile ep = employerRepo.findDetailedById(employerId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));

        if (!Boolean.TRUE.equals(req.approved()) && !StringUtils.hasText(req.note())) {
            throw new BusinessException("Vui lòng nhập lý do từ chối xác thực doanh nghiệp.");
        }

        ep.setVerificationStatus(Boolean.TRUE.equals(req.approved()) ? VerificationStatus.VERIFIED : VerificationStatus.REJECTED);
        ep.setVerificationNote(StringUtils.hasText(req.note()) ? req.note().trim() : "Đã xác thực Giấy phép kinh doanh & MST hợp lệ.");
        ep.setVerifiedBy(admin);
        ep.setVerifiedAt(LocalDateTime.now());
        employerRepo.save(ep);

        notificationService.notifyUser(
                ep.getUser(),
                NotificationType.VERIFICATION,
                Boolean.TRUE.equals(req.approved()) ? "Doanh nghiệp đã được xác thực!" : "Hồ sơ doanh nghiệp bị từ chối",
                Boolean.TRUE.equals(req.approved())
                        ? "Doanh nghiệp " + ep.getCompanyName() + " đã được xác thực hợp lệ và có thể đăng tin tuyển dụng ngay."
                        : "Hồ sơ xác thực doanh nghiệp bị từ chối. Lý do: " + ep.getVerificationNote(),
                "/employer.html#profile"
        );
        return employerService.toProfileDto(ep);
    }

    // --- 3. Xác minh trạng thái thất nghiệp ---
    @Transactional(readOnly = true)
    public List<SeekerProfileDto> listSeekers(VerificationStatus status) {
        return seekerRepo.findAllDetailed().stream()
                .filter(s -> status == null || s.getVerificationStatus() == status)
                .map(seekerService::toProfileDto)
                .toList();
    }

    @Transactional
    public SeekerProfileDto verifySeeker(Long adminUserId, Long seekerId, VerificationDecisionRequest req) {
        User admin = userRepo.findById(adminUserId).orElseThrow();
        JobSeekerProfile sp = seekerRepo.findDetailedById(seekerId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người thất nghiệp."));

        if (!Boolean.TRUE.equals(req.approved()) && !StringUtils.hasText(req.note())) {
            throw new BusinessException("Vui lòng nhập lý do từ chối xác minh hồ sơ thất nghiệp.");
        }

        sp.setVerificationStatus(Boolean.TRUE.equals(req.approved()) ? VerificationStatus.VERIFIED : VerificationStatus.REJECTED);
        sp.setVerificationNote(StringUtils.hasText(req.note()) ? req.note().trim() : "Đã xác minh tình trạng thất nghiệp hợp lệ.");
        sp.setVerifiedBy(admin);
        sp.setVerifiedAt(LocalDateTime.now());
        seekerRepo.save(sp);

        notificationService.notifyUser(
                sp.getUser(),
                NotificationType.VERIFICATION,
                Boolean.TRUE.equals(req.approved()) ? "Hồ sơ thất nghiệp đã được xác minh!" : "Minh chứng thất nghiệp cần bổ sung",
                Boolean.TRUE.equals(req.approved())
                        ? "Hồ sơ của bạn đã được Cán bộ quản lý xác minh. Bạn được gắn huy hiệu ưu tiên khi ứng tuyển."
                        : "Minh chứng thất nghiệp chưa đạt yêu cầu. Lý do: " + sp.getVerificationNote(),
                "/seeker.html#profile"
        );
        return seekerService.toProfileDto(sp);
    }

    // --- 4. Quản lý Tài khoản (Khóa / Mở) ---
    @Transactional(readOnly = true)
    public List<AdminUserDto> listUsers(Role role, AccountStatus status, String keyword) {
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        return userRepo.findAllByOrderByCreatedAtDesc().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> status == null || u.getStatus() == status)
                .filter(u -> kw == null
                        || u.getFullName().toLowerCase(Locale.ROOT).contains(kw)
                        || u.getEmail().toLowerCase(Locale.ROOT).contains(kw)
                        || u.getPhone().contains(kw))
                .map(u -> new AdminUserDto(
                        u.getId(), u.getEmail(), u.getPhone(), u.getFullName(),
                        u.getRole(), u.getRole().getLabel(),
                        u.getStatus(), u.getStatus().getLabel(),
                        u.getLockReason(), u.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public AdminUserDto updateAccountStatus(Long adminUserId, Long targetUserId, AccountStatusRequest req) {
        if (adminUserId.equals(targetUserId)) {
            throw new BusinessException("Không thể tự khóa tài khoản quản trị đang đăng nhập.");
        }
        User user = userRepo.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản."));
        user.setStatus(req.status());
        user.setLockReason(req.status() == AccountStatus.LOCKED
                ? (StringUtils.hasText(req.reason()) ? req.reason().trim() : "Vi phạm quy định sử dụng hệ thống")
                : null);
        userRepo.save(user);

        return new AdminUserDto(
                user.getId(), user.getEmail(), user.getPhone(), user.getFullName(),
                user.getRole(), user.getRole().getLabel(),
                user.getStatus(), user.getStatus().getLabel(),
                user.getLockReason(), user.getCreatedAt()
        );
    }

    // --- 5. Thống kê Dashboard & Xuất báo cáo Excel/PDF ---
    @Transactional(readOnly = true)
    public DashboardStatsDto getDashboardStats() {
        List<JobSeekerProfile> seekers = seekerRepo.findAllDetailed();
        List<EmployerProfile> employers = employerRepo.findAllDetailed();
        List<JobPosting> jobs = jobRepo.findAllDetailed();
        List<Application> applications = appRepo.findAllDetailed();

        long totalSeekers = seekers.size();
        long verifiedSeekers = seekers.stream().filter(s -> s.getVerificationStatus() == VerificationStatus.VERIFIED).count();
        long pendingSeekers = seekers.stream().filter(s -> s.getVerificationStatus() == VerificationStatus.PENDING).count();

        long totalEmployers = employers.size();
        long verifiedEmployers = employers.stream().filter(e -> e.getVerificationStatus() == VerificationStatus.VERIFIED).count();
        long pendingEmployers = employers.stream().filter(e -> e.getVerificationStatus() == VerificationStatus.PENDING).count();

        long totalJobs = jobs.size();
        long approvedJobs = jobs.stream().filter(j -> j.getStatus() == JobStatus.APPROVED).count();
        long pendingJobs = jobs.stream().filter(j -> j.getStatus() == JobStatus.PENDING_APPROVAL).count();

        long totalApplications = applications.size();
        long acceptedApplications = applications.stream().filter(a -> a.getStatus() == ApplicationStatus.ACCEPTED).count();
        long employedSeekers = applications.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.ACCEPTED)
                .map(a -> a.getSeeker().getId())
                .distinct()
                .count();

        double appSuccessRate = totalApplications > 0 ? round1((acceptedApplications * 100.0) / totalApplications) : 0.0;
        double seekerPlacementRate = totalSeekers > 0 ? round1((employedSeekers * 100.0) / totalSeekers) : 0.0;

        // Phân bố độ tuổi
        Map<String, Long> ageBuckets = new LinkedHashMap<>();
        ageBuckets.put("18 - 25 tuổi", 0L);
        ageBuckets.put("26 - 35 tuổi", 0L);
        ageBuckets.put("36 - 45 tuổi", 0L);
        ageBuckets.put("46 - 55 tuổi", 0L);
        ageBuckets.put("Trên 55 tuổi", 0L);
        ageBuckets.put("Chưa khai báo", 0L);

        LocalDate today = LocalDate.now();
        for (JobSeekerProfile s : seekers) {
            if (s.getDateOfBirth() == null) {
                ageBuckets.merge("Chưa khai báo", 1L, Long::sum);
                continue;
            }
            int age = Period.between(s.getDateOfBirth(), today).getYears();
            if (age <= 25) ageBuckets.merge("18 - 25 tuổi", 1L, Long::sum);
            else if (age <= 35) ageBuckets.merge("26 - 35 tuổi", 1L, Long::sum);
            else if (age <= 45) ageBuckets.merge("36 - 45 tuổi", 1L, Long::sum);
            else if (age <= 55) ageBuckets.merge("46 - 55 tuổi", 1L, Long::sum);
            else ageBuckets.merge("Trên 55 tuổi", 1L, Long::sum);
        }
        List<LabelCountDto> ageDist = ageBuckets.entrySet().stream()
                .filter(e -> e.getValue() > 0 || !e.getKey().equals("Chưa khai báo"))
                .map(e -> new LabelCountDto(e.getKey(), e.getValue()))
                .toList();

        // Phân bố giới tính
        Map<String, Long> genderMap = new LinkedHashMap<>();
        genderMap.put("Nam", 0L);
        genderMap.put("Nữ", 0L);
        genderMap.put("Khác / Chưa rõ", 0L);
        for (JobSeekerProfile s : seekers) {
            if (s.getGender() == Gender.MALE) genderMap.merge("Nam", 1L, Long::sum);
            else if (s.getGender() == Gender.FEMALE) genderMap.merge("Nữ", 1L, Long::sum);
            else genderMap.merge("Khác / Chưa rõ", 1L, Long::sum);
        }
        List<LabelCountDto> genderDist = genderMap.entrySet().stream()
                .filter(e -> e.getValue() > 0 || !e.getKey().startsWith("Khác"))
                .map(e -> new LabelCountDto(e.getKey(), e.getValue()))
                .toList();

        // Phân bố theo khu vực (Tỉnh / Thành phố)
        Map<String, Long> provMap = new HashMap<>();
        for (JobSeekerProfile s : seekers) {
            String p = StringUtils.hasText(s.getProvince()) ? s.getProvince() : "Chưa cập nhật";
            provMap.merge(p, 1L, Long::sum);
        }
        List<LabelCountDto> provinceDist = provMap.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new LabelCountDto(e.getKey(), e.getValue()))
                .toList();

        // Thống kê theo ngành nghề
        List<Industry> industries = industryRepo.findAllByOrderByNameAsc();
        List<IndustryStatDto> industryStats = new ArrayList<>();
        for (Industry ind : industries) {
            long openJobs = jobs.stream()
                    .filter(j -> j.getStatus() == JobStatus.APPROVED && j.getIndustry() != null && ind.getId().equals(j.getIndustry().getId()))
                    .count();
            long appsInInd = applications.stream()
                    .filter(a -> a.getJob().getIndustry() != null && ind.getId().equals(a.getJob().getIndustry().getId()))
                    .count();
            long accInInd = applications.stream()
                    .filter(a -> a.getStatus() == ApplicationStatus.ACCEPTED
                            && a.getJob().getIndustry() != null && ind.getId().equals(a.getJob().getIndustry().getId()))
                    .count();
            if (openJobs > 0 || appsInInd > 0) {
                industryStats.add(new IndustryStatDto(ind.getName(), openJobs, appsInInd, accInInd));
            }
        }
        industryStats.sort(Comparator.comparingLong(IndustryStatDto::totalApplications).reversed());

        // Phân bố trạng thái ứng tuyển
        List<LabelCountDto> appStatusDist = Arrays.stream(ApplicationStatus.values())
                .map(st -> new LabelCountDto(
                        st.getLabel(),
                        applications.stream().filter(a -> a.getStatus() == st).count()))
                .toList();

        // Xu hướng ứng tuyển & kết nối theo tháng
        DateTimeFormatter ymFmt = DateTimeFormatter.ofPattern("MM/yyyy");
        Map<String, long[]> monthMap = new TreeMap<>();
        for (Application a : applications) {
            if (a.getAppliedAt() == null) continue;
            String key = a.getAppliedAt().format(DateTimeFormatter.ofPattern("yyyy-MM")) + "|" + a.getAppliedAt().format(ymFmt);
            long[] pair = monthMap.computeIfAbsent(key, k -> new long[2]);
            pair[0]++;
            if (a.getStatus() == ApplicationStatus.ACCEPTED) pair[1]++;
        }
        List<MonthlyTrendDto> trends = monthMap.entrySet().stream()
                .map(e -> new MonthlyTrendDto(e.getKey().split("\\|")[1], e.getValue()[0], e.getValue()[1]))
                .toList();

        return new DashboardStatsDto(
                totalSeekers, verifiedSeekers, pendingSeekers,
                totalEmployers, verifiedEmployers, pendingEmployers,
                totalJobs, approvedJobs, pendingJobs,
                totalApplications, acceptedApplications, employedSeekers,
                appSuccessRate, seekerPlacementRate,
                ageDist, genderDist, provinceDist, industryStats, appStatusDist, trends
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportExcelReport() {
        DashboardStatsDto stats = getDashboardStats();
        List<Application> apps = appRepo.findAllDetailed();
        return reportExportService.exportExcelReport(stats, apps);
    }

    @Transactional(readOnly = true)
    public byte[] exportPdfReport() {
        return reportExportService.exportPdfReport(getDashboardStats());
    }

    // --- 6. Quản lý danh mục khóa học nghề ---
    @Transactional(readOnly = true)
    public List<CourseDto> listAllCourses() {
        return courseRepo.findAllWithSkills().stream().map(this::toCourseDto).toList();
    }

    @Transactional
    public CourseDto createCourse(CourseUpsertRequest req) {
        Course c = new Course();
        applyCourseFields(c, req);
        return toCourseDto(courseRepo.save(c));
    }

    @Transactional
    public CourseDto updateCourse(Long courseId, CourseUpsertRequest req) {
        Course c = courseRepo.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học."));
        applyCourseFields(c, req);
        return toCourseDto(courseRepo.save(c));
    }

    @Transactional
    public void deleteCourse(Long courseId) {
        if (!courseRepo.existsById(courseId)) {
            throw new ResourceNotFoundException("Không tìm thấy khóa học.");
        }
        courseRepo.deleteById(courseId);
    }

    private void applyCourseFields(Course c, CourseUpsertRequest req) {
        c.setTitle(req.title().trim());
        c.setProviderName(req.providerName().trim());
        c.setDescription(req.description());
        c.setFormat(req.format() != null ? req.format() : CourseFormat.OFFLINE);
        c.setProvince(req.province());
        c.setAddress(req.address());
        c.setDurationWeeks(req.durationWeeks() != null && req.durationWeeks() > 0 ? req.durationWeeks() : 4);
        c.setTuitionFee(req.tuitionFee() != null && req.tuitionFee() >= 0 ? req.tuitionFee() : 0L);
        c.setBhtnSupported(req.bhtnSupported() == null || req.bhtnSupported());
        c.setRegistrationUrl(req.registrationUrl());
        c.setActive(req.active() == null || req.active());
        if (req.skillIds() != null) {
            Set<Skill> skillSet = new HashSet<>(skillRepo.findAllById(req.skillIds()));
            c.setSkills(skillSet);
        }
    }

    private CourseDto toCourseDto(Course c) {
        return new CourseDto(
                c.getId(), c.getTitle(), c.getProviderName(), c.getDescription(),
                c.getFormat(), c.getFormat().getLabel(), c.getProvince(), c.getAddress(),
                c.getDurationWeeks(), c.getTuitionFee(), c.isBhtnSupported(), c.getRegistrationUrl(),
                c.isActive(),
                c.getSkills().stream().map(s -> new SkillDto(s.getId(), s.getName(), s.getCategory(), s.getDescription())).toList()
        );
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
