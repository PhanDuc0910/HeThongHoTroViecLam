package vn.ansinh.jobsupport.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;
import vn.ansinh.jobsupport.dto.EmployerDtos.*;
import vn.ansinh.jobsupport.dto.MatchingDtos.JobCardDto;
import vn.ansinh.jobsupport.dto.SeekerDtos.ApplicationDto;
import vn.ansinh.jobsupport.dto.SeekerDtos.InterviewDto;
import vn.ansinh.jobsupport.entity.*;
import vn.ansinh.jobsupport.entity.enums.*;
import vn.ansinh.jobsupport.repository.*;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class EmployerService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private final EmployerProfileRepository employerRepo;
    private final IndustryRepository industryRepo;
    private final SkillRepository skillRepo;
    private final JobPostingRepository jobRepo;
    private final ApplicationRepository appRepo;
    private final InterviewRepository interviewRepo;
    private final JobSeekerProfileRepository seekerRepo;
    private final AntiScamService antiScamService;
    private final JobService jobService;
    private final SeekerService seekerService;
    private final JobMatchingService matchingService;
    private final CvPdfService cvPdfService;
    private final NotificationService notificationService;

    public EmployerService(EmployerProfileRepository employerRepo,
                           IndustryRepository industryRepo,
                           SkillRepository skillRepo,
                           JobPostingRepository jobRepo,
                           ApplicationRepository appRepo,
                           InterviewRepository interviewRepo,
                           JobSeekerProfileRepository seekerRepo,
                           AntiScamService antiScamService,
                           JobService jobService,
                           SeekerService seekerService,
                           JobMatchingService matchingService,
                           CvPdfService cvPdfService,
                           NotificationService notificationService) {
        this.employerRepo = employerRepo;
        this.industryRepo = industryRepo;
        this.skillRepo = skillRepo;
        this.jobRepo = jobRepo;
        this.appRepo = appRepo;
        this.interviewRepo = interviewRepo;
        this.seekerRepo = seekerRepo;
        this.antiScamService = antiScamService;
        this.jobService = jobService;
        this.seekerService = seekerService;
        this.matchingService = matchingService;
        this.cvPdfService = cvPdfService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public EmployerProfileDto getMyProfile(Long userId) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        return toProfileDto(ep);
    }

    @Transactional
    public EmployerProfileDto updateMyProfile(Long userId, EmployerProfileUpdateRequest req) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));

        if (StringUtils.hasText(req.companyName())) ep.setCompanyName(req.companyName().trim());
        if (StringUtils.hasText(req.taxCode()) && !req.taxCode().trim().equals(ep.getTaxCode())) {
            String tax = req.taxCode().trim();
            if (employerRepo.existsByTaxCodeAndUserIdNot(tax, userId)) {
                throw new BusinessException("Mã số thuế này đã thuộc doanh nghiệp khác.");
            }
            ep.setTaxCode(tax);
            ep.setVerificationStatus(VerificationStatus.PENDING);
        }
        if (req.industryId() != null) {
            ep.setIndustry(industryRepo.findById(req.industryId()).orElse(null));
        }
        if (req.companySize() != null) ep.setCompanySize(req.companySize());
        if (req.contactPerson() != null) ep.setContactPerson(req.contactPerson());
        if (req.contactPhone() != null) ep.setContactPhone(req.contactPhone());
        if (req.website() != null) ep.setWebsite(req.website());
        if (req.province() != null) ep.setProvince(req.province());
        if (req.district() != null) ep.setDistrict(req.district());
        if (req.addressDetail() != null) ep.setAddressDetail(req.addressDetail());
        if (req.latitude() != null) ep.setLatitude(req.latitude());
        if (req.longitude() != null) ep.setLongitude(req.longitude());
        if (req.description() != null) ep.setDescription(req.description());

        if (StringUtils.hasText(req.businessLicenseUrl())
                && !req.businessLicenseUrl().equals(ep.getBusinessLicenseUrl())) {
            ep.setBusinessLicenseUrl(req.businessLicenseUrl());
            if (ep.getVerificationStatus() != VerificationStatus.VERIFIED) {
                ep.setVerificationStatus(VerificationStatus.PENDING);
                ep.setVerificationNote(null);
            }
            notificationService.notifyAdmins(
                    NotificationType.VERIFICATION,
                    "Doanh nghiệp cập nhật GPKD chờ duyệt",
                    ep.getCompanyName() + " (MST: " + ep.getTaxCode() + ") vừa tải lên Giấy phép kinh doanh mới.",
                    "/admin.html#employers"
            );
        }

        employerRepo.save(ep);
        return toProfileDto(employerRepo.findDetailedByUserId(userId).orElse(ep));
    }

    @Transactional
    public EmployerProfileDto submitBusinessLicense(Long userId, String licenseUrl) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        ep.setBusinessLicenseUrl(licenseUrl);
        if (ep.getVerificationStatus() != VerificationStatus.VERIFIED) {
            ep.setVerificationStatus(VerificationStatus.PENDING);
            ep.setVerificationNote(null);
        }
        employerRepo.save(ep);
        notificationService.notifyAdmins(
                NotificationType.VERIFICATION,
                "Doanh nghiệp nộp Giấy phép kinh doanh",
                ep.getCompanyName() + " vừa tải lên GPKD cần xác thực.",
                "/admin.html#employers"
        );
        return toProfileDto(ep);
    }

    @Transactional(readOnly = true)
    public List<JobCardDto> getMyJobs(Long userId) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        return jobRepo.findAllDetailedByEmployerId(ep.getId()).stream()
                .map(j -> jobService.toJobCardDto(j, null, false))
                .toList();
    }

    @Transactional
    public JobCardDto createJob(Long userId, JobPostingUpsertRequest req) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        if (ep.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BusinessException("Doanh nghiệp cần được Cán bộ quản lý xác thực GPKD/MST trước khi đăng tin tuyển dụng.", HttpStatus.FORBIDDEN);
        }

        JobPosting job = new JobPosting();
        job.setEmployer(ep);
        applyJobRequestFields(job, req, ep);
        job.setStatus(JobStatus.PENDING_APPROVAL);
        job.setScamWarningFlags(antiScamService.scanJobPosting(job));

        job = jobRepo.save(job);
        syncJobSkills(job, req.skills());
        job = jobRepo.save(job);

        notificationService.notifyAdmins(
                NotificationType.JOB_MODERATION,
                "Tin tuyển dụng mới chờ kiểm duyệt",
                ep.getCompanyName() + " vừa đăng tin \"" + job.getTitle() + "\""
                        + (job.getScamWarningFlags() != null ? " [CÓ CẢNH BÁO RỦI RO]" : ""),
                "/admin.html#moderation"
        );

        return jobService.toJobCardDto(jobRepo.findDetailedById(job.getId()).orElse(job), null, false);
    }

    @Transactional
    public JobCardDto updateJob(Long userId, Long jobId, JobPostingUpsertRequest req) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        JobPosting job = jobRepo.findDetailedById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng."));
        if (!job.getEmployer().getId().equals(ep.getId())) {
            throw new BusinessException("Bạn không có quyền chỉnh sửa tin tuyển dụng này.", HttpStatus.FORBIDDEN);
        }

        applyJobRequestFields(job, req, ep);
        job.setScamWarningFlags(antiScamService.scanJobPosting(job));
        if (job.getStatus() == JobStatus.REJECTED) {
            // Sửa lại tin bị từ chối -> gửi duyệt lại
            job.setStatus(JobStatus.PENDING_APPROVAL);
            job.setModerationNote(null);
        }

        syncJobSkills(job, req.skills());
        job = jobRepo.save(job);
        return jobService.toJobCardDto(jobRepo.findDetailedById(job.getId()).orElse(job), null, false);
    }

    @Transactional
    public JobCardDto closeOrReopenJob(Long userId, Long jobId, boolean close) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        JobPosting job = jobRepo.findDetailedById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng."));
        if (!job.getEmployer().getId().equals(ep.getId())) {
            throw new BusinessException("Bạn không có quyền thao tác tin tuyển dụng này.", HttpStatus.FORBIDDEN);
        }

        if (close) {
            job.setStatus(JobStatus.CLOSED);
        } else {
            if (job.getModeratedBy() != null && job.getStatus() == JobStatus.CLOSED) {
                job.setStatus(JobStatus.APPROVED);
            } else {
                job.setStatus(JobStatus.PENDING_APPROVAL);
            }
        }
        jobRepo.save(job);
        return jobService.toJobCardDto(job, null, false);
    }

    @Transactional(readOnly = true)
    public List<ApplicationDto> getApplicantsForJob(Long userId, Long jobId, Boolean onlyPassedAutoFilter) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        JobPosting job = jobRepo.findDetailedById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng."));
        if (!job.getEmployer().getId().equals(ep.getId())) {
            throw new BusinessException("Bạn không có quyền xem ứng viên của tin này.", HttpStatus.FORBIDDEN);
        }

        return appRepo.findAllDetailedByJobId(jobId).stream()
                .filter(a -> !Boolean.TRUE.equals(onlyPassedAutoFilter) || a.isAutoFilterPassed())
                .map(seekerService::toApplicationDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationDto> getAllMyApplicants(Long userId, Boolean onlyPassedAutoFilter) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        List<JobPosting> jobs = jobRepo.findAllDetailedByEmployerId(ep.getId());
        List<ApplicationDto> all = new ArrayList<>();
        for (JobPosting j : jobs) {
            for (Application a : appRepo.findAllDetailedByJobId(j.getId())) {
                if (Boolean.TRUE.equals(onlyPassedAutoFilter) && !a.isAutoFilterPassed()) continue;
                all.add(seekerService.toApplicationDto(a));
            }
        }
        all.sort(Comparator.comparing(ApplicationDto::appliedAt).reversed());
        return all;
    }

    @Transactional
    public ApplicationDto updateApplicationStatus(Long userId, Long applicationId, ApplicationStatusUpdateRequest req) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        Application app = appRepo.findDetailedById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn ứng tuyển."));
        if (!app.getJob().getEmployer().getId().equals(ep.getId())) {
            throw new BusinessException("Bạn không có quyền cập nhật đơn ứng tuyển này.", HttpStatus.FORBIDDEN);
        }

        app.setStatus(req.status());
        if (req.employerNote() != null) {
            app.setEmployerNote(req.employerNote().trim());
        }
        appRepo.save(app);

        String title = switch (req.status()) {
            case VIEWED -> "Nhà tuyển dụng đã xem hồ sơ của bạn";
            case INTERVIEW -> "Bạn được mời phỏng vấn!";
            case ACCEPTED -> "Chúc mừng! Bạn đã được nhận việc!";
            case REJECTED -> "Cập nhật kết quả ứng tuyển";
            default -> "Cập nhật trạng thái đơn ứng tuyển";
        };
        String content = ep.getCompanyName() + " đã chuyển trạng thái đơn ứng tuyển vị trí \""
                + app.getJob().getTitle() + "\" sang: " + req.status().getLabel()
                + (StringUtils.hasText(app.getEmployerNote()) ? ". Ghi chú: " + app.getEmployerNote() : "");

        notificationService.notifyUser(
                app.getSeeker().getUser(),
                NotificationType.APPLICATION_STATUS,
                title,
                content,
                "/seeker.html#applications"
        );
        return seekerService.toApplicationDto(app);
    }

    @Transactional
    public InterviewDto scheduleInterview(Long userId, Long applicationId, InterviewCreateRequest req) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));
        Application app = appRepo.findDetailedById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn ứng tuyển."));
        if (!app.getJob().getEmployer().getId().equals(ep.getId())) {
            throw new BusinessException("Bạn không có quyền đặt lịch phỏng vấn cho đơn này.", HttpStatus.FORBIDDEN);
        }

        Interview iv = new Interview();
        iv.setApplication(app);
        iv.setScheduledAt(req.scheduledAt());
        iv.setInterviewType(req.interviewType() != null ? req.interviewType() : InterviewType.IN_PERSON);
        iv.setLocationOrLink(req.locationOrLink().trim());
        iv.setInterviewerName(StringUtils.hasText(req.interviewerName()) ? req.interviewerName().trim() : ep.getContactPerson());
        iv.setInterviewerPhone(StringUtils.hasText(req.interviewerPhone()) ? req.interviewerPhone().trim() : ep.getContactPhone());
        iv.setNotes(req.notes());
        iv.setStatus(InterviewStatus.SCHEDULED);
        iv = interviewRepo.save(iv);

        app.setStatus(ApplicationStatus.INTERVIEW);
        appRepo.save(app);

        notificationService.notifyUser(
                app.getSeeker().getUser(),
                NotificationType.INTERVIEW_SCHEDULED,
                "Lịch phỏng vấn mới từ " + ep.getCompanyName(),
                "Vị trí \"" + app.getJob().getTitle() + "\" vào lúc " + iv.getScheduledAt().format(DT_FMT)
                        + " (" + iv.getInterviewType().getLabel() + ") tại: " + iv.getLocationOrLink(),
                "/seeker.html#applications"
        );

        return new InterviewDto(
                iv.getId(),
                app.getId(),
                iv.getScheduledAt(),
                iv.getInterviewType(),
                iv.getInterviewType().getLabel(),
                iv.getLocationOrLink(),
                iv.getInterviewerName(),
                iv.getInterviewerPhone(),
                iv.getNotes(),
                iv.getStatus(),
                iv.getStatus().getLabel()
        );
    }

    @Transactional(readOnly = true)
    public List<CandidateCardDto> searchCandidates(Long userId, String keyword, String province, Long skillId, Boolean verifiedOnly) {
        EmployerProfile ep = employerRepo.findDetailedByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ doanh nghiệp."));

        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        List<JobSeekerProfile> seekers = seekerRepo.findAllActiveSeeking();
        List<CandidateCardDto> result = new ArrayList<>();

        for (JobSeekerProfile s : seekers) {
            if (StringUtils.hasText(province) && !province.equalsIgnoreCase(s.getProvince())) continue;
            if (Boolean.TRUE.equals(verifiedOnly) && s.getVerificationStatus() != VerificationStatus.VERIFIED) continue;

            List<String> skillNames = s.getSkills() == null ? List.of() : s.getSkills().stream()
                    .filter(ss -> ss.getSkill() != null)
                    .map(ss -> ss.getSkill().getName())
                    .toList();

            if (skillId != null) {
                boolean hasSkill = s.getSkills() != null && s.getSkills().stream()
                        .anyMatch(ss -> ss.getSkill() != null && skillId.equals(ss.getSkill().getId()));
                if (!hasSkill) continue;
            }
            if (kw != null) {
                String haystack = (s.getUser().getFullName() + " " + safe(s.getDesiredJobTitle())
                        + " " + safe(s.getBio()) + " " + String.join(" ", skillNames)).toLowerCase(Locale.ROOT);
                if (!haystack.contains(kw)) continue;
            }

            Integer age = s.getDateOfBirth() != null ? Period.between(s.getDateOfBirth(), LocalDate.now()).getYears() : null;
            Double km = matchingService.computeDistanceKm(ep.getLatitude(), ep.getLongitude(), s.getLatitude(), s.getLongitude());
            Double roundedKm = km != null ? Math.round(km * 10.0) / 10.0 : null;

            result.add(new CandidateCardDto(
                    s.getId(),
                    s.getUser().getId(),
                    s.getUser().getFullName(),
                    s.getUser().getPhone(),
                    s.getUser().getEmail(),
                    s.getGender() != null ? s.getGender().getLabel() : "Chưa rõ",
                    age,
                    s.getProvince(),
                    s.getDistrict(),
                    s.getEducationLevel().getLabel(),
                    s.getExperienceMonths(),
                    s.getDesiredJobTitle(),
                    s.getExpectedSalaryMin(),
                    s.getVerificationStatus(),
                    s.isVneidVerified(),
                    s.isReceivingBhtn(),
                    skillNames,
                    roundedKm
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public byte[] getCandidateCvPdf(Long seekerProfileId) {
        JobSeekerProfile seeker = seekerRepo.findDetailedById(seekerProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ ứng viên."));
        return cvPdfService.generateCvPdf(seeker);
    }

    private void applyJobRequestFields(JobPosting job, JobPostingUpsertRequest req, EmployerProfile ep) {
        job.setTitle(req.title().trim());
        job.setIndustry(req.industryId() != null ? industryRepo.findById(req.industryId()).orElse(ep.getIndustry()) : ep.getIndustry());
        job.setDescription(req.description().trim());
        job.setRequirements(req.requirements());
        job.setBenefits(req.benefits());
        job.setEmploymentType(req.employmentType() != null ? req.employmentType() : EmploymentType.FULL_TIME);
        job.setSalaryMin(req.salaryMin());
        job.setSalaryMax(req.salaryMax());
        job.setSalaryNegotiable(Boolean.TRUE.equals(req.salaryNegotiable()));
        job.setPositionsCount(req.positionsCount() != null && req.positionsCount() > 0 ? req.positionsCount() : 1);
        job.setProvince(req.province().trim());
        job.setDistrict(req.district());
        job.setWorkAddress(req.workAddress().trim());
        job.setLatitude(req.latitude() != null ? req.latitude() : ep.getLatitude());
        job.setLongitude(req.longitude() != null ? req.longitude() : ep.getLongitude());
        boolean noExp = req.noExperienceRequired() != null ? req.noExperienceRequired() : true;
        job.setNoExperienceRequired(noExp);
        job.setMinExperienceMonths(noExp ? 0 : (req.minExperienceMonths() != null ? Math.max(0, req.minExperienceMonths()) : 0));
        job.setMinEducationLevel(req.minEducationLevel() != null ? req.minEducationLevel() : EducationLevel.NONE);
        job.setAutoFilterMaxDistanceKm(req.autoFilterMaxDistanceKm());
        job.setAutoFilterMinMatchScore(req.autoFilterMinMatchScore());
        job.setRequireVerifiedUnemployment(Boolean.TRUE.equals(req.requireVerifiedUnemployment()));
        job.setDeadline(req.deadline());
    }

    private void syncJobSkills(JobPosting job, List<JobSkillRequest> skillReqs) {
        if (skillReqs == null) return;
        job.getRequiredSkills().clear();
        jobRepo.saveAndFlush(job);
        Set<Long> added = new HashSet<>();
        for (JobSkillRequest sr : skillReqs) {
            if (sr.skillId() == null || !added.add(sr.skillId())) continue;
            Skill skill = skillRepo.findById(sr.skillId()).orElse(null);
            if (skill != null) {
                job.getRequiredSkills().add(new JobSkill(job, skill, sr.required()));
            }
        }
    }

    public EmployerProfileDto toProfileDto(EmployerProfile ep) {
        return new EmployerProfileDto(
                ep.getId(),
                ep.getUser().getId(),
                ep.getUser().getEmail(),
                ep.getUser().getFullName(),
                ep.getCompanyName(),
                ep.getTaxCode(),
                ep.getBusinessLicenseUrl(),
                ep.getIndustry() != null ? ep.getIndustry().getId() : null,
                ep.getIndustry() != null ? ep.getIndustry().getName() : null,
                ep.getCompanySize(),
                ep.getContactPerson(),
                ep.getContactPhone(),
                ep.getWebsite(),
                ep.getProvince(),
                ep.getDistrict(),
                ep.getAddressDetail(),
                ep.getLatitude(),
                ep.getLongitude(),
                ep.getDescription(),
                ep.getVerificationStatus(),
                ep.getVerificationStatus().getLabel(),
                ep.getVerificationNote(),
                ep.getVerifiedAt()
        );
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
