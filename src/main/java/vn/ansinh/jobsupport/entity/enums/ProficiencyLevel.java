package vn.ansinh.jobsupport.entity.enums;

public enum ProficiencyLevel {
    BASIC("Cơ bản"),
    INTERMEDIATE("Thành thạo"),
    ADVANCED("Chuyên sâu");

    private final String label;

    ProficiencyLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
