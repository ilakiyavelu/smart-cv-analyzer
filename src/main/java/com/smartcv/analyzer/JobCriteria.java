package com.smartcv.analyzer;

import java.util.Collections;
import java.util.List;

public class JobCriteria {
    private String roleName = "Software Engineer";
    private double minCgpa = 7.5;
    private int maxAllowedBacklogs = 0;
    private String requiredDegree = "B.E, B.Tech, CSE, IT";
    private String graduationYear = "2027, 2028";
    private String preferredLocation = "Chennai, Bangalore, Remote";
    private int cutoffScore = 65;
    private List<String> mandatorySkills = Collections.emptyList();
    private List<String> preferredSkills = Collections.emptyList();

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }

    public double getMinCgpa() { return minCgpa; }
    public void setMinCgpa(double minCgpa) { this.minCgpa = minCgpa; }

    public int getMaxAllowedBacklogs() { return maxAllowedBacklogs; }
    public void setMaxAllowedBacklogs(int maxAllowedBacklogs) { this.maxAllowedBacklogs = maxAllowedBacklogs; }

    public String getRequiredDegree() { return requiredDegree; }
    public void setRequiredDegree(String requiredDegree) { this.requiredDegree = requiredDegree; }

    public String getGraduationYear() { return graduationYear; }
    public void setGraduationYear(String graduationYear) { this.graduationYear = graduationYear; }

    public String getPreferredLocation() { return preferredLocation; }
    public void setPreferredLocation(String preferredLocation) { this.preferredLocation = preferredLocation; }

    public int getCutoffScore() { return cutoffScore; }
    public void setCutoffScore(int cutoffScore) { this.cutoffScore = cutoffScore; }

    public List<String> getMandatorySkills() { return mandatorySkills; }
    public void setMandatorySkills(List<String> mandatorySkills) { this.mandatorySkills = mandatorySkills; }

    public List<String> getPreferredSkills() { return preferredSkills; }
    public void setPreferredSkills(List<String> preferredSkills) { this.preferredSkills = preferredSkills; }
}