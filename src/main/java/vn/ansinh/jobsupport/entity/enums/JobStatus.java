package vn.ansinh.jobsupport.entity.enums;

public enum JobStatus {
    PENDING_APPROVAL("Chờ kiểm duyệt"),
    APPROVED("Đang tuyển"),
    REJECTED("Bị từ chối"),
    CLOSED("Đã đóng");

    private final String label;

    JobStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
