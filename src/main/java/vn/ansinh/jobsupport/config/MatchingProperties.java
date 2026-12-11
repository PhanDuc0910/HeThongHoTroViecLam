package vn.ansinh.jobsupport.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.matching")
public class MatchingProperties {
    private double skillWeight = 0.45;
    private double distanceWeight = 0.30;
    private double salaryWeight = 0.25;
    private double defaultRadiusKm = 15.0;

    public double getSkillWeight() { return skillWeight; }
    public void setSkillWeight(double skillWeight) { this.skillWeight = skillWeight; }
    public double getDistanceWeight() { return distanceWeight; }
    public void setDistanceWeight(double distanceWeight) { this.distanceWeight = distanceWeight; }
    public double getSalaryWeight() { return salaryWeight; }
    public void setSalaryWeight(double salaryWeight) { this.salaryWeight = salaryWeight; }
    public double getDefaultRadiusKm() { return defaultRadiusKm; }
    public void setDefaultRadiusKm(double defaultRadiusKm) { this.defaultRadiusKm = defaultRadiusKm; }
}
