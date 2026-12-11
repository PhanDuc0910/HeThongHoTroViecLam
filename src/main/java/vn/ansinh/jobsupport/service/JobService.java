package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;
import vn.ansinh.jobsupport.dto.CatalogDtos.CourseDto;
import vn.ansinh.jobsupport.dto.CatalogDtos.IndustryDto;
import vn.ansinh.jobsupport.dto.CatalogDtos.SkillDto;
import vn.ansinh.jobsupport.dto.MatchingDtos.*;
import vn.ansinh.jobsupport.entity.JobPosting;
import vn.ansinh.jobsupport.entity.JobSeekerProfile;
import vn.ansinh.jobsupport.entity.enums.EmploymentType;
import vn.ansinh.jobsupport.entity.enums.JobStatus;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;
import vn.ansinh.jobsupport.repository.*;

import java.util.*;

@Service
public class JobService {

    private final JobPostingRepository jobRepo;
    private final IndustryRepository industryRepo;
    private final SkillRepository skillRepo;
    private final CourseRepository courseRepo;
    private final JobSeekerProfileRepository seekerRepo;
    private final ApplicationRepository applicationRepo;
    private final JobMatchingService matchingService;
    private final CourseRecommendationService courseRecService;

    public JobService(JobPostingRepository jobRepo,
                      IndustryRepository industryRepo,
                      SkillRepository skillRepo,
                      CourseRepository courseRepo,
                      JobSeekerProfileRepository seekerRepo,
                      ApplicationRepository applicationRepo,
                      JobMatchingService matchingService,
                      CourseRecommendationService courseRecService) {
        this.jobRepo = jobRepo;
        this.industryRepo = industryRepo;
        this.skillRepo = skillRepo;
        this.courseRepo = courseRepo;
        this.seekerRepo = seekerRepo;
        this.applicationRepo = applicationRepo;
        this.matchingService = matchingService;
        this.courseRecService = courseRecService;
    }

    @Transactional(readOnly = true)
    public List<IndustryDto> getAllIndustries() {
        return industryRepo.findAllByOrderByNameAsc().stream()
                .map(i -> new IndustryDto(i.getId(), i.getCode(), i.getName(), i.getDescription()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SkillDto> getAllSkills() {
        return skillRepo.findAllByOrderByCategoryAscNameAsc().stream()
                .map(s -> new SkillDto(s.getId(), s.getName(), s.getCategory(), s.getDescription()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CourseDto> getAllPublicCourses() {
        return courseRepo.findAllActiveWithSkills().stream()
                .map(c -> new CourseDto(
                        c.getId(), c.getTitle(), c.getProviderName(), c.getDescription(),
                        c.getFormat(), c.getFormat().getLabel(), c.getProvince(), c.getAddress(),
                        c.getDurationWeeks(), c.getTuitionFee(), c.isBhtnSupported(), c.getRegistrationUrl(),
                        c.isActive(),
                        c.getSkills().stream().map(s -> new SkillDto(s.getId(), s.getName(), s.getCategory(), s.getDescription())).toList()
                )).toList();
    }

    @Transactional(readOnly = true)
    public List<JobCardDto> searchApprovedJobs(
            String keyword,
            Long industryId,
            String province,
            Boolean noExperienceRequired,
            Long minSalary,
            EmploymentType employmentType,
            Double lat,
            Double lng,
            Double radiusKm,
            Long currentSeekerUserId) {

        JobSeekerProfile seeker = currentSeekerUserId != null
                ? seekerRepo.findDetailedByUserId(currentSeekerUserId).orElse(null)
                : null;

        // Nếu người dùng bật lọc bán kính nhưng không gửi lat/lng từ GPS trình duyệt -> dùng tọa độ trong hồ sơ
        Double refLat = lat != null ? lat : (seeker != null ? seeker.getLatitude() : null);
        Double refLng = lng != null ? lng : (seeker != null ? seeker.getLongitude() : null);

        Set<Long> appliedJobIds = seeker != null
                ? applicationRepo.findAllDetailedBySeekerId(seeker.getId()).stream()
                        .map(a -> a.getJob().getId())
                        .collect(java.util.stream.Collectors.toSet())
                : Set.of();

        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;

        List<JobPosting> jobs = jobRepo.findAllDetailedByStatus(JobStatus.APPROVED);
        List<JobCardDto> results = new ArrayList<>();

        for (JobPosting job : jobs) {
            if (kw != null) {
                String haystack = (job.getTitle() + " " + job.getDescription() + " "
                        + job.getEmployer().getCompanyName() + " " + job.getWorkAddress()).toLowerCase(Locale.ROOT);
                if (!haystack.contains(kw)) continue;
            }
            if (industryId != null && (job.getIndustry() == null || !industryId.equals(job.getIndustry().getId()))) {
                continue;
            }
            if (StringUtils.hasText(province) && !province.equalsIgnoreCase(job.getProvince())) {
                continue;
            }
            if (Boolean.TRUE.equals(noExperienceRequired) && !job.isNoExperienceRequired()) {
                continue;
            }
            if (employmentType != null && job.getEmploymentType() != employmentType) {
                continue;
            }
            if (minSalary != null && minSalary > 0) {
                long jobTop = job.getSalaryMax() != null ? job.getSalaryMax() : (job.getSalaryMin() != null ? job.getSalaryMin() : 0L);
                if (!job.isSalaryNegotiable() && jobTop < minSalary) continue;
            }
            if (radiusKm != null && radiusKm > 0 && refLat != null && refLng != null) {
                Double km = matchingService.computeDistanceKm(refLat, refLng, job.getLatitude(), job.getLongitude());
                if (km == null || km > radiusKm) continue;
            }

            MatchBreakdownDto match = seeker != null ? matchingService.evaluate(seeker, job) : null;
            if (match == null && refLat != null && refLng != null) {
                Double km = matchingService.computeDistanceKm(refLat, refLng, job.getLatitude(), job.getLongitude());
                if (km != null) {
                    double roundedKm = Math.round(km * 10.0) / 10.0;
                    match = new MatchBreakdownDto(0, 0, 0, 0, roundedKm, List.of(), List.of(), List.of(), null, "Cách vị trí của bạn " + roundedKm + " km");
                }
            }

            results.add(toJobCardDto(job, match, appliedJobIds.contains(job.getId())));
        }

        if (seeker != null) {
            results.sort(Comparator.comparingDouble((JobCardDto dto) ->
                    dto.matching() != null ? dto.matching().totalScore() : 0.0).reversed());
        }
        return results;
    }

    @Transactional
    public JobDetailDto getJobDetail(Long jobId, Long currentSeekerUserId) {
        JobPosting job = jobRepo.findDetailedById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng #" + jobId));
        job.setViewsCount((job.getViewsCount() != null ? job.getViewsCount() : 0) + 1);
        jobRepo.save(job);

        JobSeekerProfile seeker = currentSeekerUserId != null
                ? seekerRepo.findDetailedByUserId(currentSeekerUserId).orElse(null)
                : null;

        MatchBreakdownDto match = seeker != null ? matchingService.evaluate(seeker, job) : null;
        boolean applied = seeker != null && applicationRepo.existsByJobIdAndSeekerId(job.getId(), seeker.getId());
        List<CourseRecommendationDto> suggestedCourses = seeker != null
                ? courseRecService.recommendForSeeker(seeker, job.getId())
                : List.of();

        return new JobDetailDto(
                toJobCardDto(job, match, applied),
                job.getDescription(),
                job.getRequirements(),
                job.getBenefits(),
                job.getEmployer().getDescription(),
                job.getEmployer().getCompanySize(),
                job.getEmployer().getContactPerson(),
                job.getEmployer().getContactPhone(),
                job.getAutoFilterMaxDistanceKm(),
                job.getAutoFilterMinMatchScore(),
                job.isRequireVerifiedUnemployment(),
                suggestedCourses
        );
    }

    public JobCardDto toJobCardDto(JobPosting job, MatchBreakdownDto matching, boolean alreadyApplied) {
        List<JobSkillDto> skillDtos = job.getRequiredSkills() == null ? List.of() : job.getRequiredSkills().stream()
                .filter(js -> js.getSkill() != null)
                .map(js -> new JobSkillDto(js.getSkill().getId(), js.getSkill().getName(), js.isRequired()))
                .toList();

        return new JobCardDto(
                job.getId(),
                job.getEmployer().getId(),
                job.getEmployer().getUser().getId(),
                job.getEmployer().getCompanyName(),
                job.getEmployer().getVerificationStatus() == VerificationStatus.VERIFIED,
                job.getIndustry() != null ? job.getIndustry().getId() : null,
                job.getIndustry() != null ? job.getIndustry().getName() : null,
                job.getTitle(),
                job.getEmploymentType(),
                job.getEmploymentType().getLabel(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.isSalaryNegotiable(),
                job.getPositionsCount(),
                job.getProvince(),
                job.getDistrict(),
                job.getWorkAddress(),
                job.getLatitude(),
                job.getLongitude(),
                job.isNoExperienceRequired(),
                job.getMinExperienceMonths(),
                job.getMinEducationLevel(),
                job.getMinEducationLevel().getLabel(),
                job.getDeadline(),
                job.getStatus(),
                job.getStatus().getLabel(),
                job.getModerationNote(),
                job.getScamWarningFlags(),
                job.getViewsCount(),
                applicationRepo.countByJobId(job.getId()),
                job.getCreatedAt(),
                skillDtos,
                matching,
                alreadyApplied
        );
    }
}
