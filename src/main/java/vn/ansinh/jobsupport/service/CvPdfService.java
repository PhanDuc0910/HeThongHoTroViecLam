package vn.ansinh.jobsupport.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.dto.SeekerDtos.WorkHistoryItem;
import vn.ansinh.jobsupport.entity.JobSeekerProfile;
import vn.ansinh.jobsupport.entity.SeekerSkill;
import vn.ansinh.jobsupport.entity.enums.VerificationStatus;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class CvPdfService {

    private static final Color PRIMARY = new Color(15, 82, 186);
    private static final Color DARK_TEXT = new Color(30, 41, 59);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color LIGHT_BG = new Color(241, 245, 249);
    private static final Color BORDER = new Color(203, 213, 225);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PdfFontUtil fontUtil;
    private final ObjectMapper objectMapper;

    public CvPdfService(PdfFontUtil fontUtil, ObjectMapper objectMapper) {
        this.fontUtil = fontUtil;
        this.objectMapper = objectMapper;
    }

    public byte[] generateCvPdf(JobSeekerProfile profile) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 34, 34);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = fontUtil.bold(20, Color.WHITE);
            Font subtitleFont = fontUtil.regular(11, new Color(226, 232, 240));
            Font sectionFont = fontUtil.bold(12, PRIMARY);
            Font labelFont = fontUtil.bold(10, DARK_TEXT);
            Font bodyFont = fontUtil.regular(10, DARK_TEXT);
            Font mutedFont = fontUtil.italic(9, MUTED);

            // Header Banner
            PdfPTable header = new PdfPTable(1);
            header.setWidthPercentage(100);
            PdfPCell banner = new PdfPCell();
            banner.setBackgroundColor(PRIMARY);
            banner.setPadding(18);
            banner.setBorder(Rectangle.NO_BORDER);

            String fullName = profile.getUser() != null ? profile.getUser().getFullName() : "Ứng viên";
            Paragraph namePara = new Paragraph(fullName.toUpperCase(Locale.ROOT), titleFont);
            banner.addElement(namePara);

            String desiredTitle = profile.getDesiredJobTitle() != null && !profile.getDesiredJobTitle().isBlank()
                    ? profile.getDesiredJobTitle()
                    : "Người lao động tìm kiếm việc làm";
            Paragraph rolePara = new Paragraph(desiredTitle, subtitleFont);
            rolePara.setSpacingBefore(4);
            banner.addElement(rolePara);

            StringBuilder badges = new StringBuilder();
            if (profile.isVneidVerified()) badges.append("[✓ Đã định danh CCCD/VNeID]  ");
            if (profile.getVerificationStatus() == VerificationStatus.VERIFIED) badges.append("[✓ Đã xác minh hồ sơ thất nghiệp]  ");
            if (profile.isReceivingBhtn()) badges.append("[Diện hỗ trợ BHTN]");
            if (!badges.isEmpty()) {
                Paragraph badgePara = new Paragraph(badges.toString().trim(), fontUtil.bold(9, new Color(187, 247, 208)));
                badgePara.setSpacingBefore(6);
                banner.addElement(badgePara);
            }
            header.addCell(banner);
            doc.add(header);

            // Contact & Personal Info Grid
            PdfPTable infoTable = new PdfPTable(new float[]{1f, 1f});
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingBefore(12);

            String phone = profile.getUser() != null ? safe(profile.getUser().getPhone()) : "";
            String email = profile.getUser() != null ? safe(profile.getUser().getEmail()) : "";
            String dob = profile.getDateOfBirth() != null ? profile.getDateOfBirth().format(DATE_FMT) : "Chưa cập nhật";
            String gender = profile.getGender() != null ? profile.getGender().getLabel() : "Chưa cập nhật";
            String address = buildAddress(profile);
            String salary = profile.getExpectedSalaryMin() != null
                    ? formatVnd(profile.getExpectedSalaryMin()) + " / tháng"
                    : "Thỏa thuận";

            addInfoCell(infoTable, "Số điện thoại: ", phone, labelFont, bodyFont);
            addInfoCell(infoTable, "Email: ", email, labelFont, bodyFont);
            addInfoCell(infoTable, "Ngày sinh / Giới tính: ", dob + " (" + gender + ")", labelFont, bodyFont);
            addInfoCell(infoTable, "Trình độ học vấn: ", profile.getEducationLevel().getLabel(), labelFont, bodyFont);
            addInfoCell(infoTable, "Kinh nghiệm làm việc: ", formatExp(profile.getExperienceMonths()), labelFont, bodyFont);
            addInfoCell(infoTable, "Mức lương kỳ vọng: ", salary, labelFont, bodyFont);

            PdfPCell addrCell = new PdfPCell();
            addrCell.setColspan(2);
            addrCell.setBackgroundColor(LIGHT_BG);
            addrCell.setBorderColor(BORDER);
            addrCell.setPadding(7);
            Phrase addrPhrase = new Phrase();
            addrPhrase.add(new Chunk("Địa chỉ hiện tại: ", labelFont));
            addrPhrase.add(new Chunk(address, bodyFont));
            addrCell.addElement(addrPhrase);
            infoTable.addCell(addrCell);
            doc.add(infoTable);

            // Bio / Career Objective
            addSectionHeading(doc, "MỤC TIÊU & GIỚI THIỆU BẢN THÂN", sectionFont);
            Paragraph bioPara = new Paragraph(
                    profile.getBio() != null && !profile.getBio().isBlank()
                            ? profile.getBio()
                            : "Mong muốn tìm được công việc ổn định, phù hợp năng lực và gần nơi cư trú.",
                    bodyFont
            );
            bioPara.setLeading(15);
            doc.add(bioPara);

            // Skills
            addSectionHeading(doc, "KỸ NĂNG NGHỀ NGHIỆP", sectionFont);
            if (profile.getSkills() == null || profile.getSkills().isEmpty()) {
                doc.add(new Paragraph("Sẵn sàng học việc và được đào tạo trực tiếp tại doanh nghiệp.", bodyFont));
            } else {
                PdfPTable skillTable = new PdfPTable(new float[]{2.5f, 1.5f, 1.2f});
                skillTable.setWidthPercentage(100);
                addTableHeader(skillTable, "Kỹ năng", labelFont);
                addTableHeader(skillTable, "Nhóm nghề", labelFont);
                addTableHeader(skillTable, "Mức độ", labelFont);
                for (SeekerSkill ss : profile.getSkills()) {
                    if (ss.getSkill() == null) continue;
                    addTableCell(skillTable, ss.getSkill().getName(), bodyFont);
                    addTableCell(skillTable, safe(ss.getSkill().getCategory()), bodyFont);
                    addTableCell(skillTable, ss.getProficiencyLevel().getLabel(), bodyFont);
                }
                doc.add(skillTable);
            }

            // Work Experience
            addSectionHeading(doc, "KINH NGHIỆM LÀM VIỆC", sectionFont);
            List<WorkHistoryItem> history = parseWorkHistory(profile.getWorkHistoryJson());
            if (history.isEmpty()) {
                doc.add(new Paragraph("Chưa có lịch sử làm việc chi tiết hoặc ứng tuyển vị trí không yêu cầu kinh nghiệm.", bodyFont));
            } else {
                for (WorkHistoryItem item : history) {
                    Paragraph jobLine = new Paragraph();
                    jobLine.setSpacingBefore(4);
                    jobLine.add(new Chunk(safe(item.role()) + " — " + safe(item.company()), labelFont));
                    if (item.period() != null && !item.period().isBlank()) {
                        jobLine.add(new Chunk("  (" + item.period() + ")", mutedFont));
                    }
                    doc.add(jobLine);
                    if (item.description() != null && !item.description().isBlank()) {
                        Paragraph desc = new Paragraph("• " + item.description(), bodyFont);
                        desc.setIndentationLeft(10);
                        desc.setLeading(14);
                        doc.add(desc);
                    }
                }
            }

            // Unemployment & Support info
            addSectionHeading(doc, "THÔNG TIN HỖ TRỢ VIỆC LÀM", sectionFont);
            Paragraph sup = new Paragraph();
            sup.setLeading(15);
            sup.add(new Chunk("Ngành nghề mong muốn: ", labelFont));
            sup.add(new Chunk(profile.getDesiredIndustry() != null ? profile.getDesiredIndustry().getName() : "Đa ngành lao động phổ thông", bodyFont));
            sup.add(Chunk.NEWLINE);
            sup.add(new Chunk("Bán kính tìm việc ưu tiên: ", labelFont));
            sup.add(new Chunk((profile.getDesiredRadiusKm() != null ? profile.getDesiredRadiusKm() : 15.0) + " km tính từ nơi cư trú", bodyFont));
            if (profile.getUnemploymentStartDate() != null) {
                sup.add(Chunk.NEWLINE);
                sup.add(new Chunk("Thời điểm nghỉ việc gần nhất: ", labelFont));
                sup.add(new Chunk(profile.getUnemploymentStartDate().format(DATE_FMT), bodyFont));
            }
            doc.add(sup);

            Paragraph footer = new Paragraph(
                    "CV được tạo tự động từ Cổng Hỗ trợ Việc làm cho Người thất nghiệp — ViệcLàmAnSinh",
                    mutedFont
            );
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(22);
            doc.add(footer);

            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể tạo file CV PDF: " + ex.getMessage());
        }
    }

    public List<WorkHistoryItem> parseWorkHistory(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private void addSectionHeading(Document doc, String text, Font font) throws DocumentException {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(14);
        p.setSpacingAfter(6);
        doc.add(p);
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(LIGHT_BG);
        cell.setBorderColor(BORDER);
        cell.setPadding(7);
        Phrase p = new Phrase();
        p.add(new Chunk(label, labelFont));
        p.add(new Chunk(value, valueFont));
        cell.addElement(p);
        table.addCell(cell);
    }

    private void addTableHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new Color(219, 234, 254));
        cell.setBorderColor(BORDER);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorderColor(BORDER);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private String buildAddress(JobSeekerProfile p) {
        StringBuilder sb = new StringBuilder();
        appendPart(sb, p.getAddressDetail());
        appendPart(sb, p.getWard());
        appendPart(sb, p.getDistrict());
        appendPart(sb, p.getProvince());
        return sb.isEmpty() ? "Chưa cập nhật" : sb.toString();
    }

    private void appendPart(StringBuilder sb, String part) {
        if (part != null && !part.isBlank()) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(part.trim());
        }
    }

    private String formatExp(Integer months) {
        if (months == null || months <= 0) return "Chưa có kinh nghiệm";
        if (months < 12) return months + " tháng";
        int years = months / 12;
        int rem = months % 12;
        return rem == 0 ? years + " năm" : years + " năm " + rem + " tháng";
    }

    private String formatVnd(Long amount) {
        NumberFormat nf = NumberFormat.getInstance(Locale.of("vi", "VN"));
        return nf.format(amount) + " đ";
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
