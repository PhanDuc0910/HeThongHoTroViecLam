package vn.ansinh.jobsupport.dto;

import vn.ansinh.jobsupport.entity.enums.CourseFormat;
import vn.ansinh.jobsupport.entity.enums.EducationLevel;
import vn.ansinh.jobsupport.entity.enums.EmploymentType;
import vn.ansinh.jobsupport.entity.enums.JobStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class MatchingDtos {
    private MatchingDtos() {}

    public record MatchBreakdownDto(
            double totalScore,
            double skillScore,
            double distanceScore,
            double salaryScore,
            Double distanceKm,
            List<String> matchedSkills,
            List<String> missingSkills,
            List<Long> missingSkillIds,
            AutoFilterResultDto autoFilter,
            String explanation
    ) {}

    public record AutoFilterResultDto(
            boolean passed,
            String summary,
            List<String> failedReasons
    ) {}

    public record JobSkillDto(Long skillId, String skillName, boolean required) {}

    public record JobCardDto(
            Long id,
            Long employerId,
            Long employerUserId,
            String companyName,
            boolean companyVerified,
            Long industryId,
            String industryName,
            String title,
            EmploymentType employmentType,
            String employmentTypeLabel,
            Long salaryMin,
            Long salaryMax,
            boolean salaryNegotiable,
            Integer positionsCount,
            String province,
            String district,
            String workAddress,
            Double latitude,
            Double longitude,
            boolean noExperienceRequired,
            Integer minExperienceMonths,
            EducationLevel minEducationLevel,
            String minEducationLabel,
            LocalDate deadline,
            JobStatus status,
            String statusLabel,
            String moderationNote,
            String scamWarningFlags,
            Integer viewsCount,
            long applicantCount,
            LocalDateTime createdAt,
            List<JobSkillDto> requiredSkills,
            MatchBreakdownDto matching,
            boolean alreadyApplied
    ) {}

    public record JobDetailDto(
            JobCardDto summary,
            String description,
            String requirements,
            String benefits,
            String companyDescription,
            String companySize,
            String contactPerson,
            String contactPhone,
            Double autoFilterMaxDistanceKm,
            Integer autoFilterMinMatchScore,
            boolean requireVerifiedUnemployment,
            List<CourseRecommendationDto> suggestedCourses
    ) {}

    public record CourseRecommendationDto(
            Long courseId,
            String title,
            String providerName,
            String description,
            CourseFormat format,
            String formatLabel,
            String province,
            String address,
            Integer durationWeeks,
            Long tuitionFee,
            boolean bhtnSupported,
            String registrationUrl,
            List<String> coveredMissingSkills,
            int unlockedJobsCount,
            boolean enrolled,
            String enrollmentStatus,
            String reason
    ) {}
}
