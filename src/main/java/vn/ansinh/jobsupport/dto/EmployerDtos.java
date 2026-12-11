package vn.ansinh.jobsupport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.ansinh.jobsupport.entity.enums.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class EmployerDtos {
    private EmployerDtos() {}

    public record EmployerProfileDto(
            Long id,
            Long userId,
            String email,
            String fullName,
            String companyName,
            String taxCode,
            String businessLicenseUrl,
            Long industryId,
            String industryName,
            String companySize,
            String contactPerson,
            String contactPhone,
            String website,
            String province,
            String district,
            String addressDetail,
            Double latitude,
            Double longitude,
            String description,
            VerificationStatus verificationStatus,
            String verificationStatusLabel,
            String verificationNote,
            LocalDateTime verifiedAt
    ) {}

    public record EmployerProfileUpdateRequest(
            String companyName,
            String taxCode,
            String businessLicenseUrl,
            Long industryId,
            String companySize,
            String contactPerson,
            String contactPhone,
            String website,
            String province,
            String district,
            String addressDetail,
            Double latitude,
            Double longitude,
            String description
    ) {}

    public record JobSkillRequest(
            @NotNull Long skillId,
            boolean required
    ) {}

    public record JobPostingUpsertRequest(
            @NotBlank(message = "Tiêu đề tin tuyển dụng không được để trống")
            String title,
            Long industryId,
            @NotBlank(message = "Mô tả công việc không được để trống")
            String description,
            String requirements,
            String benefits,
            EmploymentType employmentType,
            Long salaryMin,
            Long salaryMax,
            Boolean salaryNegotiable,
            Integer positionsCount,
            @NotBlank(message = "Tỉnh/Thành phố không được để trống")
            String province,
            String district,
            @NotBlank(message = "Địa chỉ làm việc cụ thể không được để trống")
            String workAddress,
            Double latitude,
            Double longitude,
            Boolean noExperienceRequired,
            Integer minExperienceMonths,
            EducationLevel minEducationLevel,
            Double autoFilterMaxDistanceKm,
            Integer autoFilterMinMatchScore,
            Boolean requireVerifiedUnemployment,
            LocalDate deadline,
            List<JobSkillRequest> skills
    ) {}

    public record ApplicationStatusUpdateRequest(
            @NotNull(message = "Vui lòng chọn trạng thái đơn")
            ApplicationStatus status,
            String employerNote
    ) {}

    public record InterviewCreateRequest(
            @NotNull(message = "Vui lòng chọn thời gian phỏng vấn")
            LocalDateTime scheduledAt,
            InterviewType interviewType,
            @NotBlank(message = "Vui lòng nhập địa điểm hoặc đường link phỏng vấn")
            String locationOrLink,
            String interviewerName,
            String interviewerPhone,
            String notes
    ) {}

    public record CandidateCardDto(
            Long seekerId,
            Long userId,
            String fullName,
            String phone,
            String email,
            String genderLabel,
            Integer age,
            String province,
            String district,
            String educationLabel,
            Integer experienceMonths,
            String desiredJobTitle,
            Long expectedSalaryMin,
            VerificationStatus verificationStatus,
            boolean vneidVerified,
            boolean receivingBhtn,
            List<String> skills,
            Double distanceKm
    ) {}
}
