package vn.ansinh.jobsupport.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;
import vn.ansinh.jobsupport.dto.MatchingDtos.*;
import vn.ansinh.jobsupport.dto.SeekerDtos.*;
import vn.ansinh.jobsupport.entity.*;
import vn.ansinh.jobsupport.entity.enums.*;
import vn.ansinh.jobsupport.repository.*;

import java.util.*;

@Service
public class SeekerService {

    private final JobSeekerProfileRepository seekerRepo;
    private final UserRepository userRepo;
    private final IndustryRepository industryRepo;
    private final SkillRepository skillRepo;
    private final JobPostingRepository jobRepo;
    private final ApplicationRepository appRepo;
    private final InterviewRepository interviewRepo;
    private final CourseRepository courseRepo;
    private final CourseEnrollmentRepository enrollmentRepo;
    private final JobMatchingService matchingService;
    private final CourseRecommendationService courseRecService;
    private final JobService jobService;
    private final CvPdfService cvPdfService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public SeekerService(JobSeekerProfileRepository seekerRepo,
                         UserRepository userRepo,
                         IndustryRepository industryRepo,
                         SkillRepository skillRepo,
                         JobPostingRepository jobRepo,
                         ApplicationRepository appRepo,
                         InterviewRepository interviewRepo,
                         CourseRepository courseRepo,
                         CourseEnrollmentRepository enrollmentRepo,
                         JobMatchingService matchingService,
                         CourseRecommendationService courseRecService,
                         JobService jobService,
                         CvPdfService cvPdfService,
                         NotificationService notificationService,
                         ObjectMapper objectMapper) {
        this.seekerRepo = seekerRepo;
        this.userRepo = userRepo;
        this.industryRepo = industryRepo;
        this.skillRepo = skillRepo;
        this.jobRepo = jobRepo;
        this.appRepo = appRepo;
        this.interviewRepo = interviewRepo;
        this.courseRepo = courseRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.matchingService = matchingService;
        this.courseRecService = courseRecService;
        this.jobService = jobService;
        this.cvPdfService = cvPdfService;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public SeekerProfileDto getMyProfile(Long userId) {
        JobSeekerProfile profile = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        return toProfileDto(profile);
    }

    @Transactional
    public SeekerProfileDto updateMyProfile(Long userId, SeekerProfileUpdateRequest req) {
        JobSeekerProfile profile = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        User user = profile.getUser();

        if (StringUtils.hasText(req.fullName())) {
            user.setFullName(req.fullName().trim());
        }
        if (StringUtils.hasText(req.phone()) && !req.phone().trim().equals(user.getPhone())) {
            if (userRepo.existsByPhone(req.phone().trim())) {
                throw new BusinessException("Số điện thoại này đã được tài khoản khác sử dụng.");
            }
            user.setPhone(req.phone().trim());
        }
        if (StringUtils.hasText(req.cccdNumber())) {
            String cccd = req.cccdNumber().trim();
            if (!cccd.matches("^[0-9]{12}$")) {
                throw new BusinessException("Số CCCD phải gồm đúng 12 chữ số.");
            }
            if (seekerRepo.existsByCccdNumberAndUserIdNot(cccd, userId)) {
                throw new BusinessException("Số CCCD này đã được đăng ký bởi tài khoản khác.");
            }
            if (!cccd.equals(profile.getCccdNumber())) {
                profile.setCccdNumber(cccd);
                profile.setVneidVerified(false);
                profile.setVneidVerifiedAt(null);
            }
        }
        if (req.dateOfBirth() != null) profile.setDateOfBirth(req.dateOfBirth());
        if (req.gender() != null) profile.setGender(req.gender());
        if (req.province() != null) profile.setProvince(req.province());
        if (req.district() != null) profile.setDistrict(req.district());
        if (req.ward() != null) profile.setWard(req.ward());
        if (req.addressDetail() != null) profile.setAddressDetail(req.addressDetail());
        if (req.latitude() != null) profile.setLatitude(req.latitude());
        if (req.longitude() != null) profile.setLongitude(req.longitude());
        if (req.educationLevel() != null) profile.setEducationLevel(req.educationLevel());
        if (req.experienceMonths() != null) profile.setExperienceMonths(Math.max(0, req.experienceMonths()));
        if (req.desiredIndustryId() != null) {
            Industry ind = industryRepo.findById(req.desiredIndustryId()).orElse(null);
            profile.setDesiredIndustry(ind);
        }
        if (req.desiredJobTitle() != null) profile.setDesiredJobTitle(req.desiredJobTitle());
        if (req.expectedSalaryMin() != null) profile.setExpectedSalaryMin(req.expectedSalaryMin());
        if (req.desiredRadiusKm() != null && req.desiredRadiusKm() > 0) {
            profile.setDesiredRadiusKm(req.desiredRadiusKm());
        }
        if (req.bio() != null) profile.setBio(req.bio());
        if (req.workHistory() != null) {
            try {
                profile.setWorkHistoryJson(objectMapper.writeValueAsString(req.workHistory()));
            } catch (Exception ex) {
                throw new BusinessException("Không thể lưu lịch sử kinh nghiệm làm việc.");
            }
        }
        if (req.unemploymentStartDate() != null) profile.setUnemploymentStartDate(req.unemploymentStartDate());
        if (req.unemploymentReason() != null) profile.setUnemploymentReason(req.unemploymentReason());
        if (req.receivingBhtn() != null) profile.setReceivingBhtn(req.receivingBhtn());
        if (req.seekingJob() != null) profile.setSeekingJob(req.seekingJob());

        if (StringUtils.hasText(req.unemploymentProofUrl())
                && !req.unemploymentProofUrl().equals(profile.getUnemploymentProofUrl())) {
            profile.setUnemploymentProofUrl(req.unemploymentProofUrl());
            profile.setVerificationStatus(VerificationStatus.PENDING);
            profile.setVerificationNote(null);
            notificationService.notifyAdmins(
                    NotificationType.VERIFICATION,
                    "Hồ sơ thất nghiệp mới chờ xác minh",
                    user.getFullName() + " vừa tải lên minh chứng tình trạng thất nghiệp cần kiểm duyệt.",
                    "/admin.html#seekers"
            );
        }

        if (req.skills() != null) {
            profile.getSkills().clear();
            seekerRepo.saveAndFlush(profile);
            Set<Long> added = new HashSet<>();
            for (SeekerSkillInput input : req.skills()) {
                if (input.skillId() == null || !added.add(input.skillId())) continue;
                Skill skill = skillRepo.findById(input.skillId()).orElse(null);
                if (skill != null) {
                    profile.getSkills().add(new SeekerSkill(profile, skill, input.proficiencyLevel()));
                }
            }
        }

        userRepo.save(user);
        seekerRepo.save(profile);
        return toProfileDto(seekerRepo.findDetailedByUserId(userId).orElse(profile));
    }

    @Transactional
    public SeekerProfileDto submitUnemploymentProof(Long userId, String proofUrl) {
        JobSeekerProfile profile = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        profile.setUnemploymentProofUrl(proofUrl);
        profile.setVerificationStatus(VerificationStatus.PENDING);
        profile.setVerificationNote(null);
        seekerRepo.save(profile);

        notificationService.notifyAdmins(
                NotificationType.VERIFICATION,
                "Hồ sơ thất nghiệp chờ xác minh",
                profile.getUser().getFullName() + " đã nộp minh chứng thất nghiệp mới.",
                "/admin.html#seekers"
        );
        return toProfileDto(profile);
    }

    @Transactional(readOnly = true)
    public List<JobCardDto> getRecommendedJobs(Long userId, Double maxDistanceKm, Boolean noExperienceRequired) {
        JobSeekerProfile seeker = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));

        Set<Long> appliedJobIds = appRepo.findAllDetailedBySeekerId(seeker.getId()).stream()
                .map(a -> a.getJob().getId())
                .collect(java.util.stream.Collectors.toSet());

        List<JobPosting> approvedJobs = jobRepo.findAllDetailedByStatus(JobStatus.APPROVED);
        List<JobCardDto> cards = new ArrayList<>();

        for (JobPosting job : approvedJobs) {
            if (Boolean.TRUE.equals(noExperienceRequired) && !job.isNoExperienceRequired()) {
                continue;
            }
            MatchBreakdownDto match = matchingService.evaluate(seeker, job);
            if (maxDistanceKm != null && maxDistanceKm > 0) {
                if (match.distanceKm() == null || match.distanceKm() > maxDistanceKm) {
                    continue;
                }
            }
            cards.add(jobService.toJobCardDto(job, match, appliedJobIds.contains(job.getId())));
        }

        cards.sort(Comparator.comparingDouble((JobCardDto c) -> c.matching() != null ? c.matching().totalScore() : 0.0).reversed());
        return cards;
    }

    @Transactional
    public ApplicationDto applyOneClick(Long userId, ApplyJobRequest req) {
        JobSeekerProfile seeker = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        JobPosting job = jobRepo.findDetailedById(req.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng."));

        if (job.getStatus() != JobStatus.APPROVED) {
            throw new BusinessException("Tin tuyển dụng này hiện không còn mở nhận hồ sơ.");
        }
        if (appRepo.existsByJobIdAndSeekerId(job.getId(), seeker.getId())) {
            throw new BusinessException("Bạn đã ứng tuyển công việc này trước đó rồi.");
        }

        MatchBreakdownDto match = matchingService.evaluate(seeker, job);

        Application app = new Application();
        app.setJob(job);
        app.setSeeker(seeker);
        app.setStatus(ApplicationStatus.SUBMITTED);
        app.setMatchScore(match.totalScore());
        app.setSkillScore(match.skillScore());
        app.setDistanceScore(match.distanceScore());
        app.setSalaryScore(match.salaryScore());
        app.setDistanceKm(match.distanceKm());
        app.setAutoFilterPassed(match.autoFilter().passed());
        app.setAutoFilterSummary(match.autoFilter().summary());
        app.setCoverNote(StringUtils.hasText(req.coverNote())
                ? req.coverNote().trim()
                : "Ứng tuyển nhanh 1-click từ hồ sơ ViệcLàmAnSinh.");

        Application saved = appRepo.save(app);

        notificationService.notifyUser(
                job.getEmployer().getUser(),
                NotificationType.APPLICATION_STATUS,
                "Có ứng viên mới ứng tuyển!",
                seeker.getUser().getFullName() + " (phù hợp " + match.totalScore() + "%) vừa ứng tuyển vào vị trí \"" + job.getTitle() + "\".",
                "/employer.html#applications"
        );

        return toApplicationDto(appRepo.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional(readOnly = true)
    public List<ApplicationDto> getMyApplications(Long userId) {
        JobSeekerProfile seeker = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        return appRepo.findAllDetailedBySeekerId(seeker.getId()).stream()
                .map(this::toApplicationDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] generateMyCvPdf(Long userId) {
        JobSeekerProfile seeker = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        return cvPdfService.generateCvPdf(seeker);
    }

    @Transactional(readOnly = true)
    public List<CourseRecommendationDto> getRecommendedCourses(Long userId, Long jobId) {
        JobSeekerProfile seeker = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        return courseRecService.recommendForSeeker(seeker, jobId);
    }

    @Transactional
    public void enrollCourse(Long userId, Long courseId) {
        JobSeekerProfile seeker = seekerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ người tìm việc."));
        Course course = courseRepo.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khóa học nghề."));
        if (enrollmentRepo.existsByCourseIdAndSeekerId(courseId, seeker.getId())) {
            throw new BusinessException("Bạn đã đăng ký khóa học này rồi.");
        }
        CourseEnrollment ce = new CourseEnrollment();
        ce.setCourse(course);
        ce.setSeeker(seeker);
        ce.setStatus(EnrollmentStatus.REGISTERED);
        enrollmentRepo.save(ce);

        notificationService.notifyUser(
                seeker.getUser(),
                NotificationType.SYSTEM,
                "Đăng ký khóa học nghề thành công",
                "Bạn đã đăng ký tham gia khóa học \"" + course.getTitle() + "\" tại " + course.getProviderName() + ".",
                "/seeker.html#courses"
        );
    }

    public SeekerProfileDto toProfileDto(JobSeekerProfile p) {
        List<SeekerSkillItem> skillItems = p.getSkills() == null ? List.of() : p.getSkills().stream()
                .filter(ss -> ss.getSkill() != null)
                .map(ss -> new SeekerSkillItem(
                        ss.getSkill().getId(),
                        ss.getSkill().getName(),
                        ss.getSkill().getCategory(),
                        ss.getProficiencyLevel()
                )).toList();

        return new SeekerProfileDto(
                p.getId(),
                p.getUser().getId(),
                p.getUser().getFullName(),
                p.getUser().getEmail(),
                p.getUser().getPhone(),
                p.getCccdNumber(),
                p.isVneidVerified(),
                p.getVneidVerifiedAt(),
                p.getDateOfBirth(),
                p.getGender(),
                p.getGender() != null ? p.getGender().getLabel() : null,
                p.getProvince(),
                p.getDistrict(),
                p.getWard(),
                p.getAddressDetail(),
                p.getLatitude(),
                p.getLongitude(),
                p.getEducationLevel(),
                p.getEducationLevel().getLabel(),
                p.getExperienceMonths(),
                p.getDesiredIndustry() != null ? p.getDesiredIndustry().getId() : null,
                p.getDesiredIndustry() != null ? p.getDesiredIndustry().getName() : null,
                p.getDesiredJobTitle(),
                p.getExpectedSalaryMin(),
                p.getDesiredRadiusKm(),
                p.getBio(),
                cvPdfService.parseWorkHistory(p.getWorkHistoryJson()),
                p.getUnemploymentStartDate(),
                p.getUnemploymentReason(),
                p.isReceivingBhtn(),
                p.getUnemploymentProofUrl(),
                p.getVerificationStatus(),
                p.getVerificationStatus().getLabel(),
                p.getVerificationNote(),
                p.isSeekingJob(),
                skillItems
        );
    }

    public ApplicationDto toApplicationDto(Application a) {
        List<InterviewDto> interviews = interviewRepo.findByApplicationIdOrderByScheduledAtDesc(a.getId()).stream()
                .map(i -> new InterviewDto(
                        i.getId(),
                        a.getId(),
                        i.getScheduledAt(),
                        i.getInterviewType(),
                        i.getInterviewType().getLabel(),
                        i.getLocationOrLink(),
                        i.getInterviewerName(),
                        i.getInterviewerPhone(),
                        i.getNotes(),
                        i.getStatus(),
                        i.getStatus().getLabel()
                )).toList();

        List<String> seekerSkills = a.getSeeker().getSkills() == null ? List.of() : a.getSeeker().getSkills().stream()
                .filter(ss -> ss.getSkill() != null)
                .map(ss -> ss.getSkill().getName())
                .toList();

        return new ApplicationDto(
                a.getId(),
                a.getJob().getId(),
                a.getJob().getTitle(),
                a.getJob().getEmployer().getId(),
                a.getJob().getEmployer().getUser().getId(),
                a.getJob().getEmployer().getCompanyName(),
                a.getJob().getProvince(),
                a.getJob().getDistrict(),
                a.getJob().getSalaryMin(),
                a.getJob().getSalaryMax(),
                a.getJob().isSalaryNegotiable(),
                a.getSeeker().getId(),
                a.getSeeker().getUser().getId(),
                a.getSeeker().getUser().getFullName(),
                a.getSeeker().getUser().getPhone(),
                a.getSeeker().getUser().getEmail(),
                a.getSeeker().getProvince(),
                a.getSeeker().getEducationLevel().getLabel(),
                a.getSeeker().getExperienceMonths(),
                a.getSeeker().getVerificationStatus(),
                a.getStatus(),
                a.getStatus().getLabel(),
                a.getMatchScore(),
                a.getSkillScore(),
                a.getDistanceScore(),
                a.getSalaryScore(),
                a.getDistanceKm(),
                a.isAutoFilterPassed(),
                a.getAutoFilterSummary(),
                a.getCoverNote(),
                a.getEmployerNote(),
                a.getAppliedAt(),
                a.getUpdatedAt(),
                seekerSkills,
                interviews
        );
    }
}
