package vn.ansinh.jobsupport.entity.enums;

public enum EducationLevel {
    NONE(0, "Không yêu cầu / Chưa qua đào tạo"),
    PRIMARY(1, "Tiểu học"),
    SECONDARY(2, "THCS (Cấp 2)"),
    HIGH_SCHOOL(3, "THPT (Cấp 3)"),
    VOCATIONAL(4, "Trung cấp / Sơ cấp nghề"),
    COLLEGE(5, "Cao đẳng"),
    UNIVERSITY(6, "Đại học trở lên");

    private final int rank;
    private final String label;

    EducationLevel(int rank, String label) {
        this.rank = rank;
        this.label = label;
    }

    public int getRank() {
        return rank;
    }

    public String getLabel() {
        return label;
    }
}
