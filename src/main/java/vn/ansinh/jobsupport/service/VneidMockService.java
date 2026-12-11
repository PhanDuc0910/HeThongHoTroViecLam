package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.dto.AuthDtos.VneidOtpResponse;
import vn.ansinh.jobsupport.entity.enums.Gender;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class VneidMockService {

    private record OtpEntry(String cccdNumber, String otp, LocalDateTime expiresAt) {}

    private final Map<Long, OtpEntry> otpStore = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public record ParsedCccd(Gender gender, int birthYear, LocalDate suggestedBirthDate) {}

    public ParsedCccd parseAndValidateCccd(String cccd) {
        if (cccd == null || !cccd.matches("^[0-9]{12}$")) {
            throw new BusinessException("Số CCCD không hợp lệ. Vui lòng nhập đúng 12 chữ số.");
        }
        int provinceCode = Integer.parseInt(cccd.substring(0, 3));
        if (provinceCode < 1 || provinceCode > 96) {
            throw new BusinessException("Mã tỉnh/thành phố trên CCCD (3 số đầu: " + cccd.substring(0, 3) + ") không nằm trong danh mục 001–096.");
        }
        int genderCentury = Character.getNumericValue(cccd.charAt(3));
        int yy = Integer.parseInt(cccd.substring(4, 6));
        int centuryBase;
        Gender gender;
        switch (genderCentury) {
            case 0 -> { centuryBase = 1900; gender = Gender.MALE; }
            case 1 -> { centuryBase = 1900; gender = Gender.FEMALE; }
            case 2 -> { centuryBase = 2000; gender = Gender.MALE; }
            case 3 -> { centuryBase = 2000; gender = Gender.FEMALE; }
            default -> throw new BusinessException("Mã thế kỷ/giới tính (chữ số thứ 4) trên CCCD không hợp lệ.");
        }
        int birthYear = centuryBase + yy;
        int currentYear = LocalDate.now().getYear();
        if (birthYear < 1940 || birthYear > currentYear - 15) {
            throw new BusinessException("Năm sinh trích xuất từ CCCD (" + birthYear + ") không phù hợp độ tuổi lao động.");
        }
        return new ParsedCccd(gender, birthYear, LocalDate.of(birthYear, 1, 1));
    }

    public VneidOtpResponse requestOtp(Long userId, String cccdNumber) {
        ParsedCccd parsed = parseAndValidateCccd(cccdNumber);
        String otp = String.format("%06d", random.nextInt(1_000_000));
        otpStore.put(userId, new OtpEntry(cccdNumber, otp, LocalDateTime.now().plusMinutes(5)));
        return new VneidOtpResponse(
                cccdNumber,
                otp,
                parsed.gender().name(),
                parsed.birthYear(),
                parsed.suggestedBirthDate(),
                "Đã gửi mã xác thực VNeID (mô phỏng). Vui lòng nhập mã OTP " + otp + " trong vòng 5 phút."
        );
    }

    public ParsedCccd verifyOtp(Long userId, String cccdNumber, String otpCode) {
        ParsedCccd parsed = parseAndValidateCccd(cccdNumber);
        OtpEntry entry = otpStore.get(userId);
        if (entry == null) {
            throw new BusinessException("Chưa có yêu cầu mã OTP VNeID. Vui lòng bấm 'Lấy mã OTP VNeID' trước.");
        }
        if (LocalDateTime.now().isAfter(entry.expiresAt())) {
            otpStore.remove(userId);
            throw new BusinessException("Mã OTP VNeID đã hết hạn. Vui lòng lấy mã mới.");
        }
        if (!entry.cccdNumber().equals(cccdNumber) || !entry.otp().equals(otpCode.trim())) {
            throw new BusinessException("Mã OTP VNeID hoặc số CCCD không chính xác.");
        }
        otpStore.remove(userId);
        return parsed;
    }
}
