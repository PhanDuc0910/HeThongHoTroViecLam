package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import vn.ansinh.jobsupport.entity.JobPosting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AntiScamService {

    private static final List<String> SCAM_KEYWORDS = List.of(
            "việc nhẹ lương cao",
            "đặt cọc",
            "chuyển khoản trước",
            "phí giữ chỗ",
            "đóng phí hồ sơ",
            "nạp tiền",
            "hoa hồng chốt đơn",
            "không cần đến công ty",
            "chốt đơn tại nhà",
            "tiền cọc đồng phục"
    );

    public String scanJobPosting(JobPosting job) {
        String combined = String.join(" ",
                safe(job.getTitle()),
                safe(job.getDescription()),
                safe(job.getRequirements()),
                safe(job.getBenefits())
        ).toLowerCase(Locale.ROOT);

        List<String> matchedKeywords = new ArrayList<>();
        for (String kw : SCAM_KEYWORDS) {
            if (combined.contains(kw)) {
                matchedKeywords.add(kw);
            }
        }

        List<String> warnings = new ArrayList<>();
        if (!matchedKeywords.isEmpty()) {
            warnings.add("Cảnh báo từ khóa rủi ro: [" + String.join(", ", matchedKeywords) + "]");
        }
        long maxSalary = job.getSalaryMax() != null ? job.getSalaryMax() : (job.getSalaryMin() != null ? job.getSalaryMin() : 0L);
        if (job.isNoExperienceRequired() && maxSalary > 30_000_000L) {
            warnings.add("Mức lương bất thường (>30 triệu/tháng) cho vị trí không yêu cầu kinh nghiệm");
        }
        if (job.getDescription() != null && job.getDescription().trim().length() < 30) {
            warnings.add("Mô tả công việc quá ngắn, thiếu thông tin chi tiết");
        }
        return warnings.isEmpty() ? null : String.join("; ", warnings);
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
