package vn.ansinh.jobsupport.entity.enums;

public enum InterviewType {
    IN_PERSON("Phỏng vấn trực tiếp"),
    ONLINE("Phỏng vấn trực tuyến"),
    PHONE("Phỏng vấn qua điện thoại");

    private final String label;

    InterviewType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
