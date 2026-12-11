package vn.ansinh.jobsupport.dto;

import jakarta.validation.constraints.NotNull;
import vn.ansinh.jobsupport.entity.enums.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class SeekerDtos {
    private SeekerDtos() {}

    public record SeekerSkillItem(
            Long skillId,
            String skillName,
            String category,
            ProficiencyLevel proficiencyLevel
    ) {}

    public record WorkHistoryItem(
            String company,
            String role,
            String period,
            String description
    ) {}

    public record SeekerProfileDto(
            Long id,
            Long userId,
            String fullName,
            String email,
            String phone,
            String cccdNumber,
            boolean vneidVerified,
            LocalDateTime vneidVerifiedAt,
            LocalDate dateOfBirth,
            Gender gender,
            String genderLabel,
            String province,
            String district,
            String ward,
            String addressDetail,
            Double latitude,
            Double longitude,
            EducationLevel educationLevel,
            String educationLabel,
            Integer experienceMonths,
            Long desiredIndustryId,
            String desiredIndustryName,
            String desiredJobTitle,
            Long expectedSalaryMin,
            Double desiredRadiusKm,
            String bio,
            List<WorkHistoryItem> workHistory,
            LocalDate unemploymentStartDate,
            String unemploymentReason,
            boolean receivingBhtn,
            String unemploymentProofUrl,
            VerificationStatus verificationStatus,
            String verificationStatusLabel,
            String verificationNote,
            boolean seekingJob,
            List<SeekerSkillItem> skills
    ) {}

    public record SeekerSkillInput(
            @NotNull Long skillId,
            ProficiencyLevel proficiencyLevel
    ) {}

    public record SeekerProfileUpdateRequest(
            String fullName,
            String phone,
            String cccdNumber,
            LocalDate dateOfBirth,
            Gender gender,
            String province,
            String district,
            String ward,
            String addressDetail,
            Double latitude,
            Double longitude,
            EducationLevel educationLevel,
            Integer experienceMonths,
            Long desiredIndustryId,
            String desiredJobTitle,
            Long expectedSalaryMin,
            Double desiredRadiusKm,
            String bio,
            List<WorkHistoryItem> workHistory,
            LocalDate unemploymentStartDate,
            String unemploymentReason,
            Boolean receivingBhtn,
            String unemploymentProofUrl,
            Boolean seekingJob,
            List<SeekerSkillInput> skills
    ) {}

    public record ApplyJobRequest(
            @NotNull(message = "Thiếu mã tin tuyển dụng")
            Long jobId,
            String coverNote
    ) {}

    public record InterviewDto(
            Long id,
            Long applicationId,
            LocalDateTime scheduledAt,
            InterviewType interviewType,
            String interviewTypeLabel,
            String locationOrLink,
            String interviewerName,
            String interviewerPhone,
            String notes,
            InterviewStatus status,
            String statusLabel
    ) {}

    public record ApplicationDto(
            Long id,
            Long jobId,
            String jobTitle,
            Long employerId,
            Long employerUserId,
            String companyName,
            String jobProvince,
            String jobDistrict,
            Long salaryMin,
            Long salaryMax,
            boolean salaryNegotiable,
            Long seekerId,
            Long seekerUserId,
            String seekerName,
            String seekerPhone,
            String seekerEmail,
            String seekerProvince,
            String seekerEducationLabel,
            Integer seekerExperienceMonths,
            VerificationStatus seekerVerificationStatus,
            ApplicationStatus status,
            String statusLabel,
            Double matchScore,
            Double skillScore,
            Double distanceScore,
            Double salaryScore,
            Double distanceKm,
            boolean autoFilterPassed,
            String autoFilterSummary,
            String coverNote,
            String employerNote,
            LocalDateTime appliedAt,
            LocalDateTime updatedAt,
            List<String> seekerSkills,
            List<InterviewDto> interviews
    ) {}
}
