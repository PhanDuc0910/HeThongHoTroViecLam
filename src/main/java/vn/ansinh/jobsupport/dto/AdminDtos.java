package vn.ansinh.jobsupport.dto;

import jakarta.validation.constraints.NotNull;
import vn.ansinh.jobsupport.entity.enums.AccountStatus;
import vn.ansinh.jobsupport.entity.enums.Role;

import java.time.LocalDateTime;
import java.util.List;

public final class AdminDtos {
    private AdminDtos() {}

    public record ModerationDecisionRequest(
            @NotNull Boolean approved,
            String reason
    ) {}

    public record VerificationDecisionRequest(
            @NotNull Boolean approved,
            String note
    ) {}

    public record AccountStatusRequest(
            @NotNull AccountStatus status,
            String reason
    ) {}

    public record AdminUserDto(
            Long id,
            String email,
            String phone,
            String fullName,
            Role role,
            String roleLabel,
            AccountStatus status,
            String statusLabel,
            String lockReason,
            LocalDateTime createdAt
    ) {}

    public record LabelCountDto(String label, long count) {}

    public record IndustryStatDto(
            String industryName,
            long openJobs,
            long totalApplications,
            long acceptedApplications
    ) {}

    public record MonthlyTrendDto(
            String month,
            long applications,
            long accepted
    ) {}

    public record DashboardStatsDto(
            long totalSeekers,
            long verifiedSeekers,
            long pendingSeekers,
            long totalEmployers,
            long verifiedEmployers,
            long pendingEmployers,
            long totalJobs,
            long approvedJobs,
            long pendingJobs,
            long totalApplications,
            long acceptedApplications,
            long employedSeekersCount,
            double applicationSuccessRate,
            double seekerPlacementRate,
            List<LabelCountDto> ageDistribution,
            List<LabelCountDto> genderDistribution,
            List<LabelCountDto> provinceDistribution,
            List<IndustryStatDto> industryStats,
            List<LabelCountDto> applicationStatusDistribution,
            List<MonthlyTrendDto> monthlyTrends
    ) {}
}
