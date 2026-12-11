package vn.ansinh.jobsupport;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import vn.ansinh.jobsupport.dto.AdminDtos.*;
import vn.ansinh.jobsupport.entity.JobSeekerProfile;
import vn.ansinh.jobsupport.entity.SeekerSkill;
import vn.ansinh.jobsupport.entity.Skill;
import vn.ansinh.jobsupport.entity.User;
import vn.ansinh.jobsupport.entity.enums.EducationLevel;
import vn.ansinh.jobsupport.entity.enums.Gender;
import vn.ansinh.jobsupport.entity.enums.ProficiencyLevel;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;
import vn.ansinh.jobsupport.service.CvPdfService;
import vn.ansinh.jobsupport.service.PdfFontUtil;
import vn.ansinh.jobsupport.service.ReportExportService;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ReportAndCvExportTest {

    @Test
    void generateVietnameseCvPdfAndStatisticalExports() throws Exception {
        PdfFontUtil fontUtil = new PdfFontUtil();
        CvPdfService cvPdfService = new CvPdfService(fontUtil, new ObjectMapper());
        ReportExportService reportExportService = new ReportExportService(fontUtil);

        // Verify Unicode font is resolved (embedded TTF)
        assertThat(fontUtil.loadRegularBaseFont().isEmbedded()).isTrue();

        User user = new User();
        user.setFullName("Đỗ Thị Hồng Nhung — Đắk Lắk");
        user.setEmail("nhung@example.vn");
        user.setPhone("0988123456");

        Skill sk = new Skill();
        sk.setId(1L);
        sk.setName("Đóng gói & Kiểm kê kho hàng");
        sk.setCategory("Kho vận");

        JobSeekerProfile profile = new JobSeekerProfile();
        profile.setId(1L);
        profile.setUser(user);
        profile.setVneidVerified(true);
        profile.setVerificationStatus(VerificationStatus.VERIFIED);
        profile.setReceivingBhtn(true);
        profile.setDateOfBirth(LocalDate.of(1995, 5, 20));
        profile.setGender(Gender.FEMALE);
        profile.setProvince("Hà Nội");
        profile.setDistrict("Cầu Giấy");
        profile.setEducationLevel(EducationLevel.HIGH_SCHOOL);
        profile.setExperienceMonths(24);
        profile.setExpectedSalaryMin(8_500_000L);
        profile.setDesiredJobTitle("Nhân viên Kho vận & Đóng gói");
        profile.setBio("Chăm chỉ, cẩn thận, sẵn sàng làm việc theo ca.");
        profile.setWorkHistoryJson("[{\"company\":\"Kho Việt\",\"role\":\"Nhân viên kho\",\"period\":\"2024-2026\",\"description\":\"Kiểm đếm hàng hóa\"}]");
        profile.setSkills(Set.of(new SeekerSkill(profile, sk, ProficiencyLevel.INTERMEDIATE)));

        byte[] cvPdf = cvPdfService.generateCvPdf(profile);
        assertThat(cvPdf).isNotEmpty();
        assertThat(new String(cvPdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        DashboardStatsDto stats = new DashboardStatsDto(
                12, 8, 2, 6, 4, 1, 14, 10, 3, 15, 5, 5, 33.3, 41.7,
                List.of(new LabelCountDto("18 - 25 tuổi", 3), new LabelCountDto("26 - 35 tuổi", 5)),
                List.of(new LabelCountDto("Nam", 6), new LabelCountDto("Nữ", 6)),
                List.of(new LabelCountDto("Hà Nội", 5), new LabelCountDto("TP. Hồ Chí Minh", 3)),
                List.of(new IndustryStatDto("Kho vận & Logistics", 3, 5, 2)),
                List.of(new LabelCountDto("Được nhận", 5)),
                List.of(new MonthlyTrendDto("11/2026", 8, 3))
        );

        byte[] reportPdf = reportExportService.exportPdfReport(stats);
        assertThat(reportPdf).isNotEmpty();
        assertThat(new String(reportPdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");

        byte[] reportExcel = reportExportService.exportExcelReport(stats, List.of());
        assertThat(reportExcel).isNotEmpty();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(reportExcel))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(4);
            assertThat(wb.getSheetName(0)).contains("Tong quan");
        }
    }
}
