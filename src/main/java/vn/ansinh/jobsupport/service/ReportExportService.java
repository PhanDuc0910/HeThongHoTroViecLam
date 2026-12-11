package vn.ansinh.jobsupport.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.dto.AdminDtos.*;
import vn.ansinh.jobsupport.entity.Application;
import vn.ansinh.jobsupport.entity.enums.ApplicationStatus;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReportExportService {

    private static final Color PRIMARY = new Color(15, 82, 186);
    private static final Color DARK_TEXT = new Color(30, 41, 59);
    private static final Color BORDER_COLOR = new Color(203, 213, 225);
    private static final Color HEADER_BG = new Color(219, 234, 254);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PdfFontUtil fontUtil;

    public ReportExportService(PdfFontUtil fontUtil) {
        this.fontUtil = fontUtil;
    }

    public byte[] exportExcelReport(DashboardStatsDto stats, List<Application> allApplications) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            CellStyle titleStyle = createTitleStyle(wb);
            CellStyle headerStyle = createHeaderStyle(wb);
            CellStyle dataStyle = createDataStyle(wb);

            // Sheet 1: Tổng quan & Tỷ lệ kết nối
            Sheet s1 = wb.createSheet("1. Tong quan");
            writeTitleRow(s1, 0, "BÁO CÁO THỐNG KÊ HỖ TRỢ VIỆC LÀM NGƯỜI THẤT NGHIỆP — VIỆC LÀM AN SINH", titleStyle);
            Row metaRow = s1.createRow(1);
            metaRow.createCell(0).setCellValue("Thời điểm xuất báo cáo: " + LocalDateTime.now().format(DT_FMT));

            writeHeaders(s1, 3, headerStyle, "Chỉ tiêu thống kê", "Giá trị");
            Object[][] kpis = {
                    {"Tổng số hồ sơ người thất nghiệp", stats.totalSeekers()},
                    {"Hồ sơ người thất nghiệp đã xác minh", stats.verifiedSeekers()},
                    {"Hồ sơ người thất nghiệp chờ xác minh", stats.pendingSeekers()},
                    {"Tổng số doanh nghiệp đăng ký", stats.totalEmployers()},
                    {"Doanh nghiệp đã xác thực GPKD/MST", stats.verifiedEmployers()},
                    {"Tổng số tin tuyển dụng", stats.totalJobs()},
                    {"Tin tuyển dụng đang mở (đã duyệt)", stats.approvedJobs()},
                    {"Tin tuyển dụng chờ kiểm duyệt", stats.pendingJobs()},
                    {"Tổng lượt ứng tuyển", stats.totalApplications()},
                    {"Số đơn được nhận việc (ACCEPTED)", stats.acceptedApplications()},
                    {"Số người thất nghiệp đã kết nối việc làm thành công", stats.employedSeekersCount()},
                    {"Tỷ lệ trúng tuyển trên tổng lượt ứng tuyển (%)", stats.applicationSuccessRate() + "%"},
                    {"Tỷ lệ người thất nghiệp tìm được việc làm (%)", stats.seekerPlacementRate() + "%"}
            };
            for (int i = 0; i < kpis.length; i++) {
                Row r = s1.createRow(4 + i);
                createStyledCell(r, 0, String.valueOf(kpis[i][0]), dataStyle);
                createStyledCell(r, 1, String.valueOf(kpis[i][1]), dataStyle);
            }
            autoSizeColumns(s1, 2);

            // Sheet 2: Độ tuổi & Giới tính
            Sheet s2 = wb.createSheet("2. Do tuoi & Gioi tinh");
            writeTitleRow(s2, 0, "PHÂN BỐ NGƯỜI THẤT NGHIỆP THEO ĐỘ TUỔI & GIỚI TÍNH", titleStyle);
            writeHeaders(s2, 2, headerStyle, "Nhóm độ tuổi", "Số lượng");
            int rowIdx = 3;
            for (LabelCountDto item : stats.ageDistribution()) {
                Row r = s2.createRow(rowIdx++);
                createStyledCell(r, 0, item.label(), dataStyle);
                createStyledCell(r, 1, String.valueOf(item.count()), dataStyle);
            }
            rowIdx += 2;
            writeHeaders(s2, rowIdx++, headerStyle, "Giới tính", "Số lượng");
            for (LabelCountDto item : stats.genderDistribution()) {
                Row r = s2.createRow(rowIdx++);
                createStyledCell(r, 0, item.label(), dataStyle);
                createStyledCell(r, 1, String.valueOf(item.count()), dataStyle);
            }
            autoSizeColumns(s2, 2);

            // Sheet 3: Khu vực (Tỉnh/Thành phố)
            Sheet s3 = wb.createSheet("3. Theo Khu vuc");
            writeTitleRow(s3, 0, "PHÂN BỐ NGƯỜI THẤT NGHIỆP THEO KHU VỰC (TỈNH/THÀNH PHỐ)", titleStyle);
            writeHeaders(s3, 2, headerStyle, "Tỉnh / Thành phố", "Số người thất nghiệp");
            rowIdx = 3;
            for (LabelCountDto item : stats.provinceDistribution()) {
                Row r = s3.createRow(rowIdx++);
                createStyledCell(r, 0, item.label(), dataStyle);
                createStyledCell(r, 1, String.valueOf(item.count()), dataStyle);
            }
            autoSizeColumns(s3, 2);

            // Sheet 4: Ngành nghề & Danh sách kết nối thành công
            Sheet s4 = wb.createSheet("4. Nganh nghe & Ket noi");
            writeTitleRow(s4, 0, "THỐNG KÊ THEO NGÀNH NGHỀ & DANH SÁCH KẾT NỐI THÀNH CÔNG", titleStyle);
            writeHeaders(s4, 2, headerStyle, "Ngành nghề", "Tin đang tuyển", "Tổng lượt ứng tuyển", "Được nhận việc");
            rowIdx = 3;
            for (IndustryStatDto item : stats.industryStats()) {
                Row r = s4.createRow(rowIdx++);
                createStyledCell(r, 0, item.industryName(), dataStyle);
                createStyledCell(r, 1, String.valueOf(item.openJobs()), dataStyle);
                createStyledCell(r, 2, String.valueOf(item.totalApplications()), dataStyle);
                createStyledCell(r, 3, String.valueOf(item.acceptedApplications()), dataStyle);
            }

            rowIdx += 2;
            writeHeaders(s4, rowIdx++, headerStyle, "Họ tên người lao động", "Vị trí tuyển dụng", "Doanh nghiệp", "Khu vực", "Điểm phù hợp (%)", "Ngày cập nhật");
            for (Application app : allApplications) {
                if (app.getStatus() != ApplicationStatus.ACCEPTED) continue;
                Row r = s4.createRow(rowIdx++);
                createStyledCell(r, 0, app.getSeeker().getUser().getFullName(), dataStyle);
                createStyledCell(r, 1, app.getJob().getTitle(), dataStyle);
                createStyledCell(r, 2, app.getJob().getEmployer().getCompanyName(), dataStyle);
                createStyledCell(r, 3, app.getJob().getProvince(), dataStyle);
                createStyledCell(r, 4, String.valueOf(app.getMatchScore()), dataStyle);
                createStyledCell(r, 5, app.getUpdatedAt() != null ? app.getUpdatedAt().format(DT_FMT) : "", dataStyle);
            }
            autoSizeColumns(s4, 6);

            wb.write(baos);
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể xuất báo cáo Excel: " + ex.getMessage());
        }
    }

    public byte[] exportPdfReport(DashboardStatsDto stats) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 34, 34, 32, 32);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            com.lowagie.text.Font titleFont = fontUtil.bold(16, Color.WHITE);
            com.lowagie.text.Font subFont = fontUtil.regular(10, new Color(226, 232, 240));
            com.lowagie.text.Font sectionFont = fontUtil.bold(12, PRIMARY);
            com.lowagie.text.Font thFont = fontUtil.bold(10, DARK_TEXT);
            com.lowagie.text.Font tdFont = fontUtil.regular(10, DARK_TEXT);
            com.lowagie.text.Font mutedFont = fontUtil.italic(9, new Color(100, 116, 139));

            // Banner
            PdfPTable banner = new PdfPTable(1);
            banner.setWidthPercentage(100);
            PdfPCell cell = new PdfPCell();
            cell.setBackgroundColor(PRIMARY);
            cell.setBorder(Rectangle.NO_BORDER);
            cell.setPadding(16);
            cell.addElement(new Paragraph("BÁO CÁO THỐNG KÊ HỖ TRỢ VIỆC LÀM NGƯỜI THẤT NGHIỆP", titleFont));
            Paragraph sub = new Paragraph("Hệ thống ViệcLàmAnSinh • Ngày xuất: " + LocalDateTime.now().format(DT_FMT), subFont);
            sub.setSpacingBefore(4);
            cell.addElement(sub);
            banner.addCell(cell);
            doc.add(banner);

            // 1. KPI Summary
            addSection(doc, "1. CHỈ SỐ TỔNG QUAN & TỶ LỆ KẾT NỐI THÀNH CÔNG", sectionFont);
            PdfPTable kpiTable = new PdfPTable(new float[]{3f, 1.2f});
            kpiTable.setWidthPercentage(100);
            addPdfHeader(kpiTable, "Chỉ tiêu", thFont);
            addPdfHeader(kpiTable, "Số liệu", thFont);
            addPdfRow(kpiTable, tdFont, "Tổng hồ sơ người thất nghiệp (Đã xác minh / Chờ duyệt)",
                    stats.totalSeekers() + " (" + stats.verifiedSeekers() + " / " + stats.pendingSeekers() + ")");
            addPdfRow(kpiTable, tdFont, "Tổng doanh nghiệp tham gia (Đã xác thực / Chờ duyệt)",
                    stats.totalEmployers() + " (" + stats.verifiedEmployers() + " / " + stats.pendingEmployers() + ")");
            addPdfRow(kpiTable, tdFont, "Tin tuyển dụng (Đang tuyển / Chờ kiểm duyệt)",
                    stats.totalJobs() + " (" + stats.approvedJobs() + " / " + stats.pendingJobs() + ")");
            addPdfRow(kpiTable, tdFont, "Tổng lượt ứng tuyển / Được nhận việc",
                    stats.totalApplications() + " / " + stats.acceptedApplications());
            addPdfRow(kpiTable, tdFont, "Tỷ lệ kết nối thành công theo đơn ứng tuyển",
                    stats.applicationSuccessRate() + "%");
            addPdfRow(kpiTable, tdFont, "Tỷ lệ người thất nghiệp tìm được việc làm",
                    stats.seekerPlacementRate() + "% (" + stats.employedSeekersCount() + " lao động)");
            doc.add(kpiTable);

            // 2. Age & Gender
            addSection(doc, "2. PHÂN BỐ THEO ĐỘ TUỔI & GIỚI TÍNH", sectionFont);
            PdfPTable ageTable = new PdfPTable(new float[]{2.5f, 1f});
            ageTable.setWidthPercentage(100);
            addPdfHeader(ageTable, "Nhóm độ tuổi", thFont);
            addPdfHeader(ageTable, "Số người", thFont);
            for (LabelCountDto dto : stats.ageDistribution()) {
                addPdfRow(ageTable, tdFont, dto.label(), String.valueOf(dto.count()));
            }
            doc.add(ageTable);

            PdfPTable genderTable = new PdfPTable(new float[]{2.5f, 1f});
            genderTable.setWidthPercentage(100);
            genderTable.setSpacingBefore(8);
            addPdfHeader(genderTable, "Giới tính", thFont);
            addPdfHeader(genderTable, "Số người", thFont);
            for (LabelCountDto dto : stats.genderDistribution()) {
                addPdfRow(genderTable, tdFont, dto.label(), String.valueOf(dto.count()));
            }
            doc.add(genderTable);

            // 3. Province
            addSection(doc, "3. PHÂN BỐ THEO KHU VỰC (TỈNH / THÀNH PHỐ)", sectionFont);
            PdfPTable provTable = new PdfPTable(new float[]{2.5f, 1f});
            provTable.setWidthPercentage(100);
            addPdfHeader(provTable, "Tỉnh / Thành phố", thFont);
            addPdfHeader(provTable, "Số người thất nghiệp", thFont);
            for (LabelCountDto dto : stats.provinceDistribution()) {
                addPdfRow(provTable, tdFont, dto.label(), String.valueOf(dto.count()));
            }
            doc.add(provTable);

            // 4. Industry
            addSection(doc, "4. THỐNG KÊ THEO NGÀNH NGHỀ", sectionFont);
            PdfPTable indTable = new PdfPTable(new float[]{2.6f, 0.9f, 1f, 1f});
            indTable.setWidthPercentage(100);
            addPdfHeader(indTable, "Ngành nghề", thFont);
            addPdfHeader(indTable, "Tin mở", thFont);
            addPdfHeader(indTable, "Ứng tuyển", thFont);
            addPdfHeader(indTable, "Được nhận", thFont);
            for (IndustryStatDto dto : stats.industryStats()) {
                addPdfRow(indTable, tdFont,
                        dto.industryName(),
                        String.valueOf(dto.openJobs()),
                        String.valueOf(dto.totalApplications()),
                        String.valueOf(dto.acceptedApplications()));
            }
            doc.add(indTable);

            Paragraph footer = new Paragraph("Báo cáo tổng hợp tự động bởi Hệ thống ViệcLàmAnSinh.", mutedFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(18);
            doc.add(footer);

            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Không thể xuất báo cáo PDF: " + ex.getMessage());
        }
    }

    private void addSection(Document doc, String text, com.lowagie.text.Font font) throws DocumentException {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(14);
        p.setSpacingAfter(6);
        doc.add(p);
    }

    private void addPdfHeader(PdfPTable table, String text, com.lowagie.text.Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(HEADER_BG);
        cell.setBorderColor(BORDER_COLOR);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addPdfRow(PdfPTable table, com.lowagie.text.Font font, String... values) {
        for (String v : values) {
            PdfPCell cell = new PdfPCell(new Phrase(v != null ? v : "", font));
            cell.setBorderColor(BORDER_COLOR);
            cell.setPadding(6);
            table.addCell(cell);
        }
    }

    private CellStyle createTitleStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 13);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        return style;
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.LEFT);
        setThinBorders(style);
        return style;
    }

    private CellStyle createDataStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        setThinBorders(style);
        return style;
    }

    private void setThinBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private void writeTitleRow(Sheet sheet, int rowIdx, String title, CellStyle style) {
        Row r = sheet.createRow(rowIdx);
        Cell c = r.createCell(0);
        c.setCellValue(title);
        c.setCellStyle(style);
    }

    private void writeHeaders(Sheet sheet, int rowIdx, CellStyle style, String... headers) {
        Row r = sheet.createRow(rowIdx);
        for (int i = 0; i < headers.length; i++) {
            createStyledCell(r, i, headers[i], style);
        }
    }

    private void createStyledCell(Row row, int col, String value, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(value != null ? value : "");
        c.setCellStyle(style);
    }

    private void autoSizeColumns(Sheet sheet, int count) {
        for (int i = 0; i < count; i++) {
            try {
                sheet.autoSizeColumn(i);
                int width = sheet.getColumnWidth(i);
                sheet.setColumnWidth(i, Math.min(width + 800, 15000));
            } catch (Throwable ignored) {
                sheet.setColumnWidth(i, 6500);
            }
        }
    }
}
