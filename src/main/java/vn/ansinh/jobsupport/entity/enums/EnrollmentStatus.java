package vn.ansinh.jobsupport.entity.enums;

public enum EnrollmentStatus {
    REGISTERED("Đã đăng ký"),
    IN_PROGRESS("Đang học"),
    COMPLETED("Đã hoàn thành");

    private final String label;

    EnrollmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
