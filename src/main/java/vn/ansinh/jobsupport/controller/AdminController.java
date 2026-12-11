package vn.ansinh.jobsupport.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.ansinh.jobsupport.common.ApiResponse;
import vn.ansinh.jobsupport.dto.AdminDtos.*;
import vn.ansinh.jobsupport.dto.CatalogDtos.CourseDto;
import vn.ansinh.jobsupport.dto.CatalogDtos.CourseUpsertRequest;
import vn.ansinh.jobsupport.dto.EmployerDtos.EmployerProfileDto;
import vn.ansinh.jobsupport.dto.MatchingDtos.JobCardDto;
import vn.ansinh.jobsupport.dto.SeekerDtos.SeekerProfileDto;
import vn.ansinh.jobsupport.entity.enums.AccountStatus;
import vn.ansinh.jobsupport.entity.enums.JobStatus;
import vn.ansinh.jobsupport.entity.enums.Role;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.service.AdminService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<ApiResponse<DashboardStatsDto>> dashboardStats() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboardStats()));
    }

    @GetMapping("/reports/export/excel")
    public ResponseEntity<byte[]> exportExcel() {
        byte[] bytes = adminService.exportExcelReport();
        String filename = "BaoCao-ViecLamAnSinh-" + LocalDate.now() + ".xlsx";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(bytes);
    }

    @GetMapping("/reports/export/pdf")
    public ResponseEntity<byte[]> exportPdf() {
        byte[] bytes = adminService.exportPdfReport();
        String filename = "BaoCao-ViecLamAnSinh-" + LocalDate.now() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(bytes);
    }

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<List<JobCardDto>>> listJobs(@RequestParam(required = false) JobStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listJobsForModeration(status)));
    }

    @PatchMapping("/jobs/{id}/moderate")
    public ResponseEntity<ApiResponse<JobCardDto>> moderateJob(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long id,
            @Valid @RequestBody ModerationDecisionRequest req) {
        String msg = Boolean.TRUE.equals(req.approved()) ? "Đã duyệt tin tuyển dụng." : "Đã từ chối tin tuyển dụng.";
        return ResponseEntity.ok(ApiResponse.ok(msg, adminService.moderateJob(admin.getId(), id, req)));
    }

    @GetMapping("/employers")
    public ResponseEntity<ApiResponse<List<EmployerProfileDto>>> listEmployers(
            @RequestParam(required = false) VerificationStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listEmployers(status)));
    }

    @PatchMapping("/employers/{id}/verify")
    public ResponseEntity<ApiResponse<EmployerProfileDto>> verifyEmployer(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long id,
            @Valid @RequestBody VerificationDecisionRequest req) {
        String msg = Boolean.TRUE.equals(req.approved()) ? "Đã xác thực doanh nghiệp." : "Đã từ chối hồ sơ doanh nghiệp.";
        return ResponseEntity.ok(ApiResponse.ok(msg, adminService.verifyEmployer(admin.getId(), id, req)));
    }

    @GetMapping("/seekers")
    public ResponseEntity<ApiResponse<List<SeekerProfileDto>>> listSeekers(
            @RequestParam(required = false) VerificationStatus status) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listSeekers(status)));
    }

    @PatchMapping("/seekers/{id}/verify")
    public ResponseEntity<ApiResponse<SeekerProfileDto>> verifySeeker(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long id,
            @Valid @RequestBody VerificationDecisionRequest req) {
        String msg = Boolean.TRUE.equals(req.approved()) ? "Đã xác minh trạng thái thất nghiệp." : "Đã từ chối minh chứng thất nghiệp.";
        return ResponseEntity.ok(ApiResponse.ok(msg, adminService.verifySeeker(admin.getId(), id, req)));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<AdminUserDto>>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listUsers(role, status, keyword)));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<AdminUserDto>> updateUserStatus(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long id,
            @Valid @RequestBody AccountStatusRequest req) {
        String msg = req.status() == AccountStatus.LOCKED ? "Đã khóa tài khoản." : "Đã mở khóa tài khoản.";
        return ResponseEntity.ok(ApiResponse.ok(msg, adminService.updateAccountStatus(admin.getId(), id, req)));
    }

    @GetMapping("/courses")
    public ResponseEntity<ApiResponse<List<CourseDto>>> listCourses() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listAllCourses()));
    }

    @PostMapping("/courses")
    public ResponseEntity<ApiResponse<CourseDto>> createCourse(@Valid @RequestBody CourseUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Thêm khóa học nghề thành công!", adminService.createCourse(req)));
    }

    @PutMapping("/courses/{id}")
    public ResponseEntity<ApiResponse<CourseDto>> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật khóa học nghề thành công!", adminService.updateCourse(id, req)));
    }

    @DeleteMapping("/courses/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(@PathVariable Long id) {
        adminService.deleteCourse(id);
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa khóa học nghề.", null));
    }
}
