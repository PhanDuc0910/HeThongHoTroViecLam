package vn.ansinh.jobsupport.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.ansinh.jobsupport.common.ApiResponse;
import vn.ansinh.jobsupport.dto.EmployerDtos.*;
import vn.ansinh.jobsupport.dto.MatchingDtos.JobCardDto;
import vn.ansinh.jobsupport.dto.SeekerDtos.ApplicationDto;
import vn.ansinh.jobsupport.dto.SeekerDtos.InterviewDto;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.service.EmployerService;
import vn.ansinh.jobsupport.service.FileStorageService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/employer")
public class EmployerController {

    private final EmployerService employerService;
    private final FileStorageService fileStorageService;

    public EmployerController(EmployerService employerService, FileStorageService fileStorageService) {
        this.employerService = employerService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<EmployerProfileDto>> getProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(employerService.getMyProfile(user.getId())));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<EmployerProfileDto>> updateProfile(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestBody EmployerProfileUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật thông tin doanh nghiệp thành công!", employerService.updateMyProfile(user.getId(), req)));
    }

    @PostMapping(value = "/business-license", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<EmployerProfileDto>> uploadBusinessLicense(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam("file") MultipartFile file) {
        String url = fileStorageService.store(file, "business_license");
        return ResponseEntity.ok(ApiResponse.ok(
                "Đã tải lên Giấy phép kinh doanh! Hồ sơ đang chờ Cán bộ xác thực.",
                employerService.submitBusinessLicense(user.getId(), url)
        ));
    }

    @GetMapping("/jobs")
    public ResponseEntity<ApiResponse<List<JobCardDto>>> myJobs(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(employerService.getMyJobs(user.getId())));
    }

    @PostMapping("/jobs")
    public ResponseEntity<ApiResponse<JobCardDto>> createJob(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody JobPostingUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Đã gửi tin tuyển dụng chờ Cán bộ kiểm duyệt!", employerService.createJob(user.getId(), req)));
    }

    @PutMapping("/jobs/{id}")
    public ResponseEntity<ApiResponse<JobCardDto>> updateJob(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @Valid @RequestBody JobPostingUpsertRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật tin tuyển dụng thành công!", employerService.updateJob(user.getId(), id, req)));
    }

    @PatchMapping("/jobs/{id}/close")
    public ResponseEntity<ApiResponse<JobCardDto>> closeJob(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean close) {
        return ResponseEntity.ok(ApiResponse.ok(
                close ? "Đã đóng tin tuyển dụng." : "Đã mở lại tin tuyển dụng.",
                employerService.closeOrReopenJob(user.getId(), id, close)
        ));
    }

    @GetMapping("/jobs/{jobId}/applications")
    public ResponseEntity<ApiResponse<List<ApplicationDto>>> jobApplicants(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long jobId,
            @RequestParam(required = false) Boolean onlyAutoFilterPassed) {
        return ResponseEntity.ok(ApiResponse.ok(
                employerService.getApplicantsForJob(user.getId(), jobId, onlyAutoFilterPassed)
        ));
    }

    @GetMapping("/applications")
    public ResponseEntity<ApiResponse<List<ApplicationDto>>> allApplicants(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Boolean onlyAutoFilterPassed) {
        return ResponseEntity.ok(ApiResponse.ok(
                employerService.getAllMyApplicants(user.getId(), onlyAutoFilterPassed)
        ));
    }

    @PatchMapping("/applications/{applicationId}/status")
    public ResponseEntity<ApiResponse<ApplicationDto>> updateAppStatus(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long applicationId,
            @Valid @RequestBody ApplicationStatusUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Cập nhật trạng thái hồ sơ ứng viên thành công!",
                employerService.updateApplicationStatus(user.getId(), applicationId, req)
        ));
    }

    @PostMapping("/applications/{applicationId}/interview")
    public ResponseEntity<ApiResponse<InterviewDto>> scheduleInterview(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long applicationId,
            @Valid @RequestBody InterviewCreateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Đã đặt lịch phỏng vấn và gửi thông báo tới ứng viên!",
                employerService.scheduleInterview(user.getId(), applicationId, req)
        ));
    }

    @GetMapping("/candidates/search")
    public ResponseEntity<ApiResponse<List<CandidateCardDto>>> searchCandidates(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String province,
            @RequestParam(required = false) Long skillId,
            @RequestParam(required = false) Boolean verifiedOnly) {
        return ResponseEntity.ok(ApiResponse.ok(
                employerService.searchCandidates(user.getId(), keyword, province, skillId, verifiedOnly)
        ));
    }

    @GetMapping("/candidates/{seekerId}/cv/pdf")
    public ResponseEntity<byte[]> downloadCandidateCv(@PathVariable Long seekerId) {
        byte[] pdfBytes = employerService.getCandidateCvPdf(seekerId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"CV-UngVien-" + seekerId + ".pdf\"")
                .body(pdfBytes);
    }
}
