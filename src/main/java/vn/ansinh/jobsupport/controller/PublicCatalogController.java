package vn.ansinh.jobsupport.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.ansinh.jobsupport.common.ApiResponse;
import vn.ansinh.jobsupport.dto.CatalogDtos.CourseDto;
import vn.ansinh.jobsupport.dto.CatalogDtos.IndustryDto;
import vn.ansinh.jobsupport.dto.CatalogDtos.SkillDto;
import vn.ansinh.jobsupport.dto.MatchingDtos.JobCardDto;
import vn.ansinh.jobsupport.dto.MatchingDtos.JobDetailDto;
import vn.ansinh.jobsupport.entity.enums.EmploymentType;
import vn.ansinh.jobsupport.entity.enums.Role;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.service.JobService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public")
public class PublicCatalogController {

    private final JobService jobService;

    public PublicCatalogController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping("/industries")
    public ResponseEntity<ApiResponse<List<IndustryDto>>> industries() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getAllIndustries()));
    }

    @GetMapping("/skills")
    public ResponseEntity<ApiResponse<List<SkillDto>>> skills() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getAllSkills()));
    }

    @GetMapping("/courses")
    public ResponseEntity<ApiResponse<List<CourseDto>>> courses() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getAllPublicCourses()));
    }

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<List<JobCardDto>>> searchJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long industryId,
            @RequestParam(required = false) String province,
            @RequestParam(required = false) Boolean noExperienceRequired,
            @RequestParam(required = false) Long minSalary,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) Double radiusKm,
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        Long seekerUserId = (currentUser != null && currentUser.getRole() == Role.JOB_SEEKER)
                ? currentUser.getId() : null;

        List<JobCardDto> result = jobService.searchApprovedJobs(
                keyword, industryId, province, noExperienceRequired, minSalary,
                employmentType, lat, lng, radiusKm, seekerUserId);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<ApiResponse<JobDetailDto>> jobDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        Long seekerUserId = (currentUser != null && currentUser.getRole() == Role.JOB_SEEKER)
                ? currentUser.getId() : null;
        return ResponseEntity.ok(ApiResponse.ok(jobService.getJobDetail(id, seekerUserId)));
    }
}
