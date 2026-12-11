package vn.ansinh.jobsupport.entity.enums;

public enum CourseFormat {
    OFFLINE("Học trực tiếp"),
    ONLINE("Học trực tuyến"),
    HYBRID("Kết hợp trực tiếp & trực tuyến");

    private final String label;

    CourseFormat(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
