package vn.ansinh.jobsupport.entity.enums;

public enum Role {
    JOB_SEEKER("Người tìm việc"),
    EMPLOYER("Doanh nghiệp"),
    ADMIN("Cán bộ quản lý");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
