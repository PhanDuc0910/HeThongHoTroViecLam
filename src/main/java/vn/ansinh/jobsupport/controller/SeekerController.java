package vn.ansinh.jobsupport.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.ansinh.jobsupport.common.ApiResponse;
import vn.ansinh.jobsupport.dto.MatchingDtos.CourseRecommendationDto;
import vn.ansinh.jobsupport.dto.MatchingDtos.JobCardDto;
import vn.ansinh.jobsupport.dto.SeekerDtos.*;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.service.FileStorageService;
import vn.ansinh.jobsupport.service.SeekerService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/seeker")
public class SeekerController {

    private final SeekerService seekerService;
    private final FileStorageService fileStorageService;

    public SeekerController(SeekerService seekerService, FileStorageService fileStorageService) {
        this.seekerService = seekerService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<SeekerProfileDto>> getProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(seekerService.getMyProfile(user.getId())));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<SeekerProfileDto>> updateProfile(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestBody SeekerProfileUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật hồ sơ thành công!", seekerService.updateMyProfile(user.getId(), req)));
    }

    @PostMapping(value = "/unemployment-proof", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SeekerProfileDto>> uploadUnemploymentProof(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam("file") MultipartFile file) {
        String url = fileStorageService.store(file, "unemployment_proof");
        return ResponseEntity.ok(ApiResponse.ok(
                "Đã tải lên minh chứng thất nghiệp! Hồ sơ đang chờ Cán bộ xác minh.",
                seekerService.submitUnemploymentProof(user.getId(), url)
        ));
    }

    @GetMapping("/jobs/recommended")
    public ResponseEntity<ApiResponse<List<JobCardDto>>> recommendedJobs(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Double maxDistanceKm,
            @RequestParam(required = false) Boolean noExperienceRequired) {
        return ResponseEntity.ok(ApiResponse.ok(
                seekerService.getRecommendedJobs(user.getId(), maxDistanceKm, noExperienceRequired)
        ));
    }

    @PostMapping("/applications")
    public ResponseEntity<ApiResponse<ApplicationDto>> applyOneClick(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ApplyJobRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Ứng tuyển thành công! Chúc bạn sớm nhận được phản hồi.", seekerService.applyOneClick(user.getId(), req)));
    }

    @GetMapping("/applications")
    public ResponseEntity<ApiResponse<List<ApplicationDto>>> myApplications(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(seekerService.getMyApplications(user.getId())));
    }

    @GetMapping("/cv/pdf")
    public ResponseEntity<byte[]> downloadCvPdf(@AuthenticationPrincipal CustomUserDetails user) {
        byte[] pdfBytes = seekerService.generateMyCvPdf(user.getId());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"CV-ViecLamAnSinh-" + user.getId() + ".pdf\"")
                .body(pdfBytes);
    }

    @GetMapping("/courses/recommended")
    public ResponseEntity<ApiResponse<List<CourseRecommendationDto>>> recommendedCourses(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long jobId) {
        return ResponseEntity.ok(ApiResponse.ok(seekerService.getRecommendedCourses(user.getId(), jobId)));
    }

    @PostMapping("/courses/{courseId}/enroll")
    public ResponseEntity<ApiResponse<Void>> enrollCourse(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long courseId) {
        seekerService.enrollCourse(user.getId(), courseId);
        return ResponseEntity.ok(ApiResponse.ok("Đăng ký tham gia khóa học nghề thành công!", null));
    }
}
