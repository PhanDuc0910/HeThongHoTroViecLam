package vn.ansinh.jobsupport.entity.enums;

public enum VerificationStatus {
    UNSUBMITTED("Chưa nộp minh chứng"),
    PENDING("Chờ xác minh"),
    VERIFIED("Đã xác minh"),
    REJECTED("Bị từ chối");

    private final String label;

    VerificationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
