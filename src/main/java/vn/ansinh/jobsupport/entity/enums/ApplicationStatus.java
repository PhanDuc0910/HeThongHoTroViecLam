package vn.ansinh.jobsupport.entity.enums;

public enum ApplicationStatus {
    SUBMITTED("Đã gửi"),
    VIEWED("Đã xem"),
    INTERVIEW("Mời phỏng vấn"),
    ACCEPTED("Được nhận"),
    REJECTED("Từ chối");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
