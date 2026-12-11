package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import vn.ansinh.jobsupport.dto.MatchingDtos.CourseRecommendationDto;
import vn.ansinh.jobsupport.entity.*;
import vn.ansinh.jobsupport.entity.enums.CourseFormat;
import vn.ansinh.jobsupport.entity.enums.JobStatus;
import vn.ansinh.jobsupport.repository.CourseEnrollmentRepository;
import vn.ansinh.jobsupport.repository.CourseRepository;
import vn.ansinh.jobsupport.repository.JobPostingRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CourseRecommendationService {

    private final CourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final JobPostingRepository jobPostingRepository;
    private final JobMatchingService matchingService;

    public CourseRecommendationService(CourseRepository courseRepository,
                                       CourseEnrollmentRepository enrollmentRepository,
                                       JobPostingRepository jobPostingRepository,
                                       JobMatchingService matchingService) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.jobPostingRepository = jobPostingRepository;
        this.matchingService = matchingService;
    }

    public List<CourseRecommendationDto> recommendForSeeker(JobSeekerProfile seeker, Long specificJobId) {
        Set<Long> seekerSkillIds = seeker.getSkills() == null
                ? Set.of()
                : seeker.getSkills().stream()
                        .map(SeekerSkill::getSkill)
                        .filter(Objects::nonNull)
                        .map(Skill::getId)
                        .collect(Collectors.toSet());

        List<JobPosting> candidateJobs;
        if (specificJobId != null) {
            candidateJobs = jobPostingRepository.findDetailedById(specificJobId)
                    .map(List::of)
                    .orElse(List.of());
        } else {
            List<JobPosting> allApproved = jobPostingRepository.findAllDetailedByStatus(JobStatus.APPROVED);
            // Ưu tiên phân tích kỹ năng còn thiếu trên các việc làm cùng tỉnh hoặc trong bán kính 45km hoặc cùng ngành
            candidateJobs = allApproved.stream()
                    .filter(job -> isRelevantJobForSeeker(seeker, job))
                    .toList();
            if (candidateJobs.isEmpty()) {
                candidateJobs = allApproved;
            }
        }

        // Thống kê bản đồ: skillId -> tập jobId đang yêu cầu kỹ năng đó mà seeker còn thiếu
        Map<Long, Set<Long>> missingSkillToJobIds = new HashMap<>();
        Map<Long, Integer> desiredIndustrySkillHits = new HashMap<>();
        Long desiredIndId = seeker.getDesiredIndustry() != null ? seeker.getDesiredIndustry().getId() : null;

        for (JobPosting job : candidateJobs) {
            if (job.getRequiredSkills() == null) continue;
            boolean sameIndustry = desiredIndId != null && job.getIndustry() != null
                    && desiredIndId.equals(job.getIndustry().getId());
            for (JobSkill js : job.getRequiredSkills()) {
                if (js.getSkill() == null) continue;
                Long sid = js.getSkill().getId();
                if (!seekerSkillIds.contains(sid)) {
                    missingSkillToJobIds.computeIfAbsent(sid, k -> new HashSet<>()).add(job.getId());
                    if (sameIndustry) {
                        desiredIndustrySkillHits.merge(sid, 1, Integer::sum);
                    }
                }
            }
        }

        Map<Long, CourseEnrollment> enrollmentMap = enrollmentRepository.findBySeekerIdOrderByEnrolledAtDesc(seeker.getId())
                .stream()
                .collect(Collectors.toMap(e -> e.getCourse().getId(), e -> e, (a, b) -> a));

        List<Course> activeCourses = courseRepository.findAllActiveWithSkills();
        List<ScoredCourse> scored = new ArrayList<>();

        for (Course course : activeCourses) {
            List<String> coveredMissing = new ArrayList<>();
            Set<Long> unlockedJobs = new HashSet<>();
            int desiredIndustryHits = 0;

            if (course.getSkills() != null) {
                for (Skill skill : course.getSkills()) {
                    Set<Long> jobsNeeding = missingSkillToJobIds.get(skill.getId());
                    if (jobsNeeding != null && !jobsNeeding.isEmpty()) {
                        coveredMissing.add(skill.getName());
                        unlockedJobs.addAll(jobsNeeding);
                        desiredIndustryHits += desiredIndustrySkillHits.getOrDefault(skill.getId(), 0);
                    }
                }
            }

            // Nếu người lao động đang xem một tin cụ thể, chỉ gợi ý khóa học đúng kỹ năng tin đó còn thiếu
            if (specificJobId != null && coveredMissing.isEmpty()) {
                continue;
            }

            // Nếu chưa thiếu kỹ năng nào hoặc không trùng, vẫn gợi ý các khóa học kỹ năng phổ biến mà seeker chưa có (nếu tổng thể)
            if (specificJobId == null && coveredMissing.isEmpty()) {
                List<String> newSkills = course.getSkills() == null ? List.of() : course.getSkills().stream()
                        .filter(s -> !seekerSkillIds.contains(s.getId()))
                        .map(Skill::getName)
                        .toList();
                if (newSkills.isEmpty()) continue;
                coveredMissing.addAll(newSkills);
            }

            double priority = desiredIndustryHits * 35.0 + unlockedJobs.size() * 20.0 + coveredMissing.size() * 15.0;
            if (course.isBhtnSupported()) priority += 12.0;
            if (seeker.getProvince() != null && seeker.getProvince().equalsIgnoreCase(course.getProvince())) {
                priority += 18.0;
            } else if (course.getFormat() == CourseFormat.ONLINE || "Toàn quốc".equalsIgnoreCase(course.getProvince())) {
                priority += 10.0;
            }

            CourseEnrollment enrollment = enrollmentMap.get(course.getId());
            String reason = buildReason(coveredMissing, unlockedJobs.size(), course.isBhtnSupported());

            scored.add(new ScoredCourse(priority, new CourseRecommendationDto(
                    course.getId(),
                    course.getTitle(),
                    course.getProviderName(),
                    course.getDescription(),
                    course.getFormat(),
                    course.getFormat().getLabel(),
                    course.getProvince(),
                    course.getAddress(),
                    course.getDurationWeeks(),
                    course.getTuitionFee(),
                    course.isBhtnSupported(),
                    course.getRegistrationUrl(),
                    coveredMissing,
                    unlockedJobs.size(),
                    enrollment != null,
                    enrollment != null ? enrollment.getStatus().getLabel() : null,
                    reason
            )));
        }

        return scored.stream()
                .sorted(Comparator.comparingDouble(ScoredCourse::priority).reversed())
                .map(ScoredCourse::dto)
                .toList();
    }

    private boolean isRelevantJobForSeeker(JobSeekerProfile seeker, JobPosting job) {
        if (seeker.getDesiredIndustry() != null && job.getIndustry() != null
                && Objects.equals(seeker.getDesiredIndustry().getId(), job.getIndustry().getId())) {
            return true;
        }
        if (seeker.getProvince() != null && seeker.getProvince().equalsIgnoreCase(job.getProvince())) {
            return true;
        }
        Double km = matchingService.computeDistanceKm(
                seeker.getLatitude(), seeker.getLongitude(),
                job.getLatitude(), job.getLongitude()
        );
        return km != null && km <= 45.0;
    }

    private String buildReason(List<String> skills, int unlockedJobs, boolean bhtn) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bổ sung kỹ năng: ").append(String.join(", ", skills));
        if (unlockedJobs > 0) {
            sb.append(" — giúp tăng cơ hội trúng tuyển cho ").append(unlockedJobs).append(" việc làm phù hợp");
        }
        if (bhtn) {
            sb.append(" (Hỗ trợ học nghề qua BHTN)");
        }
        return sb.toString();
    }

    private record ScoredCourse(double priority, CourseRecommendationDto dto) {}
}
