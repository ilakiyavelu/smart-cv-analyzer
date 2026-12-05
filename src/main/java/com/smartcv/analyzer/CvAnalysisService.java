package com.smartcv.analyzer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class CvAnalysisService {

    @Autowired
    private CvRepository cvRepository;

    @Autowired
    private PdfTextExtractorService pdfTextExtractorService;

    public CvAnalysisResult evaluateSingleCandidate(MultipartFile file, JobCriteria criteria) throws IOException {
        String fileName = file.getOriginalFilename();
        PdfTextExtractorService.ExtractedResume resume = pdfTextExtractorService.extractResumeData(file);
        String cvText = resume.getText() == null ? "" : resume.getText();
        String lowerText = cvText.toLowerCase();
        int pageCount = resume.getPageCount();

        CvAnalysisResult result = new CvAnalysisResult();
        result.setFileName(fileName);

        // Extract Contact Info (first matching line)
        String email = cvText.lines()
                .map(String::trim)
                .filter(line -> line.matches(".*[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}.*"))
                .findFirst()
                .orElse("Not Found");
        result.setExtractedEmail(email);

        String phone = cvText.lines()
                .map(String::trim)
                .filter(line -> line.matches(".*(\\+?\\d[\\d\\s()-]{8,14}\\d).*"))
                .findFirst()
                .orElse("Not Found");
        result.setExtractedPhone(phone);

        List<String> stageReport = new ArrayList<>();
        int totalScore = 0;

        // =========================================================================
        // STEP 1: HARD ELIGIBILITY & BASIC FILTERS (First Gate)
        // =========================================================================
        double cgpa = pdfTextExtractorService.extractCgpa(cvText);
        int backlogs = pdfTextExtractorService.extractBacklogs(cvText);
        result.setExtractedCgpa(cgpa);
        result.setExtractedBacklogs(backlogs);

        boolean cgpaPass = cgpa >= criteria.getMinCgpa();
        boolean backlogPass = backlogs <= criteria.getMaxAllowedBacklogs();
        boolean degreeMatch = matchesAnyToken(lowerText, criteria.getRequiredDegree());
        boolean yearMatch = matchesAnyToken(lowerText, criteria.getGraduationYear());
        boolean locationMatch = matchesAnyToken(lowerText, criteria.getPreferredLocation())
                || lowerText.contains("relocate") || lowerText.contains("available");

        String step1Status = (cgpaPass && backlogPass) ? "PASSED" : "FAILED";
        stageReport.add(
                "Step 1 [Eligibility Gate - " + step1Status + "] | "
                        + "CGPA: " + cgpa + " (Min: " + criteria.getMinCgpa() + ") | "
                        + "Backlogs: " + backlogs + " (Max: " + criteria.getMaxAllowedBacklogs() + ") | "
                        + "Degree: " + (degreeMatch ? "Matched" : "Unverified") + " | "
                        + "Grad Year: " + (yearMatch ? "Matched" : "Unverified") + " | "
                        + "Location: " + (locationMatch ? "Matched" : "Unverified")
        );

        // =========================================================================
        // STEP 2: ATS & KEYWORD SCAN (Max 15 pts)
        // =========================================================================
        int standardHeadings = 0;
        if (lowerText.contains("education")) standardHeadings++;
        if (lowerText.contains("skill")) standardHeadings++;
        if (lowerText.contains("project")) standardHeadings++;
        if (lowerText.contains("experience") || lowerText.contains("internship")) standardHeadings++;

        int atsPoints = (int) Math.round((standardHeadings / 4.0) * 15);
        totalScore += atsPoints;
        stageReport.add(
                "Step 2 [ATS & Formatting - " + atsPoints + "/15] | "
                        + "Standard Sections: " + standardHeadings + "/4 (Education, Skills, Projects, Experience)"
        );

        // =========================================================================
        // STEP 3: THE 6–10 SECOND SKIM / VISUAL STRUCTURE (Max 10 pts)
        // =========================================================================
        int wordCount = cvText.trim().isEmpty() ? 0 : cvText.trim().split("\\s+").length;
        long bulletCount = cvText.lines()
                .map(String::trim)
                .filter(l -> l.matches("^[•▪◦●–—\\-*]\\s+.*|^\\d+[.)]\\s+.*"))
                .count();

        int skimPoints = 0;
        if (pageCount <= 2) skimPoints += 4;
        if (wordCount >= 120 && wordCount <= 850) skimPoints += 3;
        if (bulletCount >= 3 || cvText.lines().count() >= 10) skimPoints += 3;
        totalScore += skimPoints;

        stageReport.add(
                "Step 3 [6-10 Sec Skim - " + skimPoints + "/10] | "
                        + "Pages: " + pageCount + " (Ideal 1-2) | "
                        + "Words: " + wordCount + " | "
                        + "Bullets: " + bulletCount
        );

        // =========================================================================
        // STEP 4: CORE SKILLS & TECHNICAL STACK ALIGNMENT (Max 25 pts)
        // =========================================================================
        Set<String> matchedSkillsSet = new LinkedHashSet<>();
        List<String> missingMandatory = new ArrayList<>();

        if (criteria.getMandatorySkills() != null) {
            for (String skill : criteria.getMandatorySkills()) {
                String trimmed = skill.trim();
                if (trimmed.isEmpty()) continue;
                if (lowerText.contains(trimmed.toLowerCase())) {
                    matchedSkillsSet.add(trimmed);
                } else {
                    missingMandatory.add(trimmed);
                }
            }
        }

        List<String> matchedPreferred = new ArrayList<>();
        if (criteria.getPreferredSkills() != null) {
            for (String pref : criteria.getPreferredSkills()) {
                String trimmed = pref.trim();
                if (trimmed.isEmpty()) continue;
                if (lowerText.contains(trimmed.toLowerCase())) {
                    matchedPreferred.add(trimmed);
                    matchedSkillsSet.add(trimmed);
                }
            }
        }

        result.setMatchedSkills(matchedSkillsSet.isEmpty() ? "None" : String.join(", ", matchedSkillsSet));
        result.setMissingSkills(missingMandatory.isEmpty() ? "None" : String.join(", ", missingMandatory));

        int skillPoints = 0;
        int totalMandatory = (criteria.getMandatorySkills() != null) ? criteria.getMandatorySkills().size() : 0;
        if (totalMandatory > 0) {
            int matchedMandatoryCount = totalMandatory - missingMandatory.size();
            skillPoints += (int) Math.round(((double) matchedMandatoryCount / totalMandatory) * 18);
        } else {
            skillPoints += 18;
        }

        int totalPreferred = (criteria.getPreferredSkills() != null) ? criteria.getPreferredSkills().size() : 0;
        if (totalPreferred > 0) {
            skillPoints += (int) Math.round(((double) matchedPreferred.size() / totalPreferred) * 7);
        } else {
            skillPoints += 7;
        }
        totalScore += skillPoints;

        stageReport.add(
                "Step 4 [Tech Stack Alignment - " + skillPoints + "/25] | "
                        + "Missing Must-Have: " + (missingMandatory.isEmpty() ? "None" : String.join(", ", missingMandatory)) + " | "
                        + "Nice-to-Have Matched: " + matchedPreferred.size() + "/" + totalPreferred
        );

        // =========================================================================
        // STEP 5: PROJECTS & PRACTICAL PROOF OF WORK (Max 25 pts)
        // =========================================================================
        boolean hasProjects = lowerText.contains("project");
        boolean hasActionVerbs = Pattern.compile("\\b(built|developed|designed|implemented|created|optimized|deployed|automated)\\b").matcher(lowerText).find();
        boolean hasImpactMetrics = Pattern.compile("(\\d+%|\\d+x|latency|accuracy|throughput|users|reduced|improved)").matcher(lowerText).find();
        boolean hasProofLinks = lowerText.contains("github.com") || lowerText.contains("gitlab.com") || lowerText.contains("http") || lowerText.contains("readme");

        int projectPoints = 0;
        if (hasProjects) projectPoints += 7;
        if (hasActionVerbs) projectPoints += 6;
        if (hasImpactMetrics) projectPoints += 6;
        if (hasProofLinks) projectPoints += 6;
        totalScore += projectPoints;

        stageReport.add(
                "Step 5 [Projects & Proof of Work - " + projectPoints + "/25] | "
                        + "Projects: " + yesNo(hasProjects) + " | "
                        + "Action Verbs: " + yesNo(hasActionVerbs) + " | "
                        + "Metrics: " + yesNo(hasImpactMetrics) + " | "
                        + "Links/Docs: " + yesNo(hasProofLinks)
        );

        // =========================================================================
        // STEP 6: INTERNSHIPS, EXPERIENCE & EXTRA-CURRICULARS (Max 15 pts)
        // =========================================================================
        boolean hasInternship = lowerText.contains("internship") || lowerText.contains("intern") || lowerText.contains("experience");
        boolean hasHackathonOrClub = lowerText.contains("hackathon") || lowerText.contains("club") || lowerText.contains("debate") || lowerText.contains("competition") || lowerText.contains("lead");
        boolean hasCerts = lowerText.contains("certification") || lowerText.contains("certified") || lowerText.contains("course");

        int expPoints = 0;
        if (hasInternship) expPoints += 8;
        if (hasHackathonOrClub) expPoints += 4;
        if (hasCerts) expPoints += 3;
        totalScore += expPoints;

        stageReport.add(
                "Step 6 [Experience & Activities - " + expPoints + "/15] | "
                        + "Internship/Work: " + yesNo(hasInternship) + " | "
                        + "Hackathons/Clubs: " + yesNo(hasHackathonOrClub) + " | "
                        + "Certifications: " + yesNo(hasCerts)
        );

        // =========================================================================
        // STEP 7: RED FLAGS & FINAL SHORTLIST DECISION (Max 10 pts)
        // =========================================================================
        List<String> redFlags = new ArrayList<>();
        if ("Not Found".equals(email)) redFlags.add("Missing email address");
        if ("Not Found".equals(phone)) redFlags.add("Missing phone number");
        if (wordCount < 80) redFlags.add("Resume text too thin");
        if (!hasProjects && !hasInternship) redFlags.add("No practical projects or internships");

        int cleanBonus = redFlags.isEmpty() ? 10 : Math.max(0, 10 - (redFlags.size() * 4));
        totalScore += cleanBonus;

        int finalScore = Math.min(totalScore, 100);
        result.setScore(finalScore);

        stageReport.add(
                "Step 7 [Red Flag Check - " + cleanBonus + "/10] | "
                        + (redFlags.isEmpty() ? "No major red flags detected" : String.join("; ", redFlags))
        );

        // Final Recruiter Decision
        if (!cgpaPass) {
            result.setEligibilityStatus("REJECTED");
            result.setStatusMessage("Rejected at Step 1: CGPA (" + cgpa + ") below cutoff (" + criteria.getMinCgpa() + ")");
        } else if (!backlogPass) {
            result.setEligibilityStatus("REJECTED");
            result.setStatusMessage("Rejected at Step 1: Backlogs (" + backlogs + ") exceed limit (" + criteria.getMaxAllowedBacklogs() + ")");
        } else if (!missingMandatory.isEmpty()) {
            result.setEligibilityStatus("REJECTED");
            result.setStatusMessage("Rejected at Step 4: Missing mandatory skills (" + String.join(", ", missingMandatory) + ")");
        } else if (finalScore >= criteria.getCutoffScore()) {
            result.setEligibilityStatus("SHORTLISTED");
            result.setStatusMessage("Shortlisted for " + criteria.getRoleName() + " — Passed all 7 stages (" + finalScore + "/100)");
        } else {
            result.setEligibilityStatus("REJECTED");
            result.setStatusMessage("Rejected: Overall score (" + finalScore + "/100) below cutoff (" + criteria.getCutoffScore() + ")");
        }

        result.setRemarks(String.join("\n", stageReport));
        return cvRepository.save(result);
    }

    private boolean matchesAnyToken(String text, String csvTokens) {
        if (csvTokens == null || csvTokens.isBlank()) return true;
        for (String token : csvTokens.split(",")) {
            String trimmed = token.trim().toLowerCase();
            if (!trimmed.isEmpty() && text.contains(trimmed)) {
                return true;
            }
        }
        return false;
    }

    private String yesNo(boolean flag) {
        return flag ? "Yes" : "No";
    }

    public List<CvAnalysisResult> getAllResults() {
        return cvRepository.findAll();
    }

    public CvAnalysisResult getResultById(Long id) {
        return cvRepository.findById(id).orElse(null);
    }

    public void deleteResult(Long id) {
        cvRepository.deleteById(id);
    }
}