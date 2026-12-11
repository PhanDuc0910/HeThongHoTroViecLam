package vn.ansinh.jobsupport.dto;

import jakarta.validation.constraints.NotBlank;
import vn.ansinh.jobsupport.entity.enums.CourseFormat;

import java.util.List;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record IndustryDto(Long id, String code, String name, String description) {}

    public record SkillDto(Long id, String name, String category, String description) {}

    public record CourseDto(
            Long id,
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
            boolean active,
            List<SkillDto> skills
    ) {}

    public record CourseUpsertRequest(
            @NotBlank(message = "Tên khóa học không được để trống")
            String title,
            @NotBlank(message = "Đơn vị đào tạo không được để trống")
            String providerName,
            String description,
            CourseFormat format,
            String province,
            String address,
            Integer durationWeeks,
            Long tuitionFee,
            Boolean bhtnSupported,
            String registrationUrl,
            Boolean active,
            List<Long> skillIds
    ) {}
}
