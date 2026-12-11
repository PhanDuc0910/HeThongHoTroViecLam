package vn.ansinh.jobsupport.entity.enums;

public enum EmploymentType {
    FULL_TIME("Toàn thời gian"),
    PART_TIME("Bán thời gian"),
    SEASONAL("Thời vụ"),
    SHIFT("Làm theo ca");

    private final String label;

    EmploymentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
