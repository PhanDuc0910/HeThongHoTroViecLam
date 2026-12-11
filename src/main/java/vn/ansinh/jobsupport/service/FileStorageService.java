package vn.ansinh.jobsupport.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "pdf", "webp", "svg");
    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể tạo thư mục lưu tệp: " + this.uploadRoot, ex);
        }
    }

    public String store(MultipartFile file, String prefix) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn tệp để tải lên.");
        }
        String original = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "file");
        String ext = extractExtension(original);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("Chỉ hỗ trợ định dạng ảnh (PNG, JPG, WEBP) hoặc PDF.");
        }
        String safePrefix = (prefix != null ? prefix.replaceAll("[^a-zA-Z0-9_-]", "") : "doc");
        String fileName = safePrefix + "_" + UUID.randomUUID().toString().substring(0, 12) + "." + ext;
        Path target = uploadRoot.resolve(fileName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BusinessException("Đường dẫn tệp không hợp lệ.", HttpStatus.BAD_REQUEST);
        }
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException("Lỗi khi lưu tệp tải lên: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return "/api/v1/files/" + fileName;
    }

    public Resource loadAsResource(String filename) {
        if (!StringUtils.hasText(filename) || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new BusinessException("Tên tệp không hợp lệ.");
        }
        Path filePath = uploadRoot.resolve(filename).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
            throw new ResourceNotFoundException("Không tìm thấy tệp: " + filename);
        }
        try {
            return new UrlResource(filePath.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Không thể đọc tệp: " + filename);
        }
    }

    public String detectContentType(String filename) {
        String ext = extractExtension(filename);
        return switch (ext) {
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "webp" -> "image/webp";
            case "svg" -> "image/svg+xml";
            case "pdf" -> "application/pdf";
            default -> "application/octet-stream";
        };
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase();
    }
}
