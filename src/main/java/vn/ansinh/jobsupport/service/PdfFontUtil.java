package vn.ansinh.jobsupport.service;

import com.lowagie.text.Font;
import com.lowagie.text.pdf.BaseFont;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Tiện ích nạp font Unicode TrueType (.ttf) hỗ trợ đầy đủ dấu tiếng Việt cho OpenPDF.
 * Ưu tiên lần lượt:
 *   1. Font nhúng trong classpath src/main/resources/fonts/
 *   2. Font hệ thống Windows (Arial / Tahoma / Segoe UI) hoặc Linux (DejaVu / Liberation)
 *   3. Font Unicode đi kèm openpdf-fonts-extra (LiberationSans)
 */
@Component
public class PdfFontUtil {

    private static final Logger log = LoggerFactory.getLogger(PdfFontUtil.class);

    private static final List<String> REGULAR_CLASSPATH = List.of(
            "fonts/NotoSans-Regular.ttf",
            "fonts/Roboto-Regular.ttf",
            "fonts/DejaVuSans.ttf",
            "org/librepdf/openpdf/fonts/liberation/LiberationSans-Regular.ttf",
            "liberation/LiberationSans-Regular.ttf"
    );

    private static final List<String> BOLD_CLASSPATH = List.of(
            "fonts/NotoSans-Bold.ttf",
            "fonts/Roboto-Bold.ttf",
            "fonts/DejaVuSans-Bold.ttf",
            "org/librepdf/openpdf/fonts/liberation/LiberationSans-Bold.ttf",
            "liberation/LiberationSans-Bold.ttf"
    );

    private static final List<String> REGULAR_SYSTEM = List.of(
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "C:/Windows/Fonts/segoeui.ttf",
            "C:/Windows/Fonts/times.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
    );

    private static final List<String> BOLD_SYSTEM = List.of(
            "C:/Windows/Fonts/arialbd.ttf",
            "C:/Windows/Fonts/tahomabd.ttf",
            "C:/Windows/Fonts/segoeuib.ttf",
            "C:/Windows/Fonts/timesbd.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
    );

    public BaseFont loadRegularBaseFont() {
        return resolveBaseFont(REGULAR_CLASSPATH, REGULAR_SYSTEM, false);
    }

    public BaseFont loadBoldBaseFont() {
        return resolveBaseFont(BOLD_CLASSPATH, BOLD_SYSTEM, true);
    }

    public Font regular(float size, Color color) {
        return new Font(loadRegularBaseFont(), size, Font.NORMAL, color);
    }

    public Font bold(float size, Color color) {
        return new Font(loadBoldBaseFont(), size, Font.NORMAL, color);
    }

    public Font italic(float size, Color color) {
        return new Font(loadRegularBaseFont(), size, Font.ITALIC, color);
    }

    private BaseFont resolveBaseFont(List<String> classpathCandidates, List<String> systemCandidates, boolean bold) {
        // 1. Thử từ resources/fonts hoặc openpdf-fonts-extra (chỉ ưu tiên fonts/ tùy chỉnh trước hệ thống)
        for (String cp : classpathCandidates) {
            if (!cp.startsWith("fonts/")) continue;
            BaseFont bf = tryLoadFromClasspath(cp);
            if (bf != null) return bf;
        }
        // 2. Thử từ font hệ thống (Windows Arial/Tahoma có hỗ trợ tiếng Việt đầy đủ 100%)
        for (String sysPath : systemCandidates) {
            BaseFont bf = tryLoadFromFile(sysPath);
            if (bf != null) return bf;
        }
        // 3. Thử từ openpdf-fonts-extra trong classpath (Liberation Sans)
        for (String cp : classpathCandidates) {
            if (cp.startsWith("fonts/")) continue;
            BaseFont bf = tryLoadFromClasspath(cp);
            if (bf != null) return bf;
        }
        // 4. Fallback cuối cùng (tránh crash)
        try {
            log.warn("Không tìm thấy font TTF Unicode tiếng Việt, dùng fallback Helvetica");
            return BaseFont.createFont(bold ? BaseFont.HELVETICA_BOLD : BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể khởi tạo font PDF", ex);
        }
    }

    private BaseFont tryLoadFromClasspath(String location) {
        try {
            ClassPathResource resource = new ClassPathResource(location);
            if (!resource.exists()) return null;
            try (InputStream is = resource.getInputStream()) {
                byte[] bytes = is.readAllBytes();
                String fontName = location.substring(location.lastIndexOf('/') + 1);
                return BaseFont.createFont(fontName, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
            }
        } catch (Exception ex) {
            log.debug("Không thể nạp font classpath {}: {}", location, ex.getMessage());
            return null;
        }
    }

    private BaseFont tryLoadFromFile(String filePath) {
        try {
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) return null;
            byte[] bytes = Files.readAllBytes(path);
            String fontName = path.getFileName().toString();
            return BaseFont.createFont(fontName, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
        } catch (Exception ex) {
            log.debug("Không thể nạp font hệ thống {}: {}", filePath, ex.getMessage());
            return null;
        }
    }
}
