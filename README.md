# Smart CV Analyzer – Project Report

## 1. Introduction
Manual resume screening across large applicant pools is time-consuming and often misses structured hiring policies. To address this, the **Smart CV Analyzer** was upgraded from a basic skill matcher into a multi-stage resume screening web application using Java and Spring Boot. With a single CV upload, the system extracts resume content, evaluates the candidate across **7 company screening stages**, persists results in an H2 database (`cvdb`), and presents a stage-by-stage evaluation report on a Bootstrap 5 dashboard.

## 2. Project Objective
- Automate single-upload resume evaluation across a structured 7-stage hiring pipeline.
- Extract text and page metadata from uploaded PDF resumes using Apache PDFBox alongside text resumes.
- Enforce configurable recruiter thresholds (`JobCriteria`) such as minimum CGPA, maximum backlogs, mandatory/preferred skills, graduation year, location, and cutoff score.
- Evaluate formatting/ATS readability, visual structure, skill alignment, project proof of work, internships/activities, and red flags.
- Produce a clear final recruiter decision (`SHORTLISTED` or `REJECTED`) with stage-wise details persisted in H2 (`cvdb`).

## 3. Tech Stack Used
- **Frontend:** HTML5, CSS3, Bootstrap 5, JavaScript (`src/main/resources/static/index.html`)
- **Backend:** Java, Spring Boot (3.2.5), Spring Data JPA, REST APIs
- **PDF & Document Processing:** Apache PDFBox (3.0.1)
- **Database:** H2 Database (`cvdb`)
- **Build Tool:** Apache Maven (`mvnw`)

## 4. How the System Works (7-Stage Workflow)
1. **Single Upload & Criteria Input:** The user opens `http://localhost:8080`, uploads a single CV file, and configures screening criteria (`JobCriteria`).
2. **REST Ingestion & PDF Extraction:** `CvAnalysisController` receives the request at `POST /api/cv/screen`, and `PdfTextExtractorService` extracts text and page count via Apache PDFBox.
3. **Sequential 7-Stage Evaluation (`CvAnalysisService`):**
   - **Stage 1 – Hard Eligibility & Basic Filters:** Checks CGPA, active backlogs, degree, graduation year, and location/availability against `JobCriteria`.
   - **Stage 2 – ATS & Formatting Scan:** Checks parsable text and standard resume sections.
   - **Stage 3 – Visual Structure & 6–10 Second Skim:** Evaluates page count, word count, and bullet structure.
   - **Stage 4 – Core Skills & Tech Stack Alignment:** Matches extracted skills against mandatory and preferred skills.
   - **Stage 5 – Projects & Proof of Work:** Looks for action verbs, quantified metrics/impact, and GitHub links.
   - **Stage 6 – Internships, Experience & Extra-Curriculars:** Checks internships, hackathons, and certifications.
   - **Stage 7 – Red Flags & Final Recruiter Decision:** Verifies contact info, consistency across sections, and score cutoff to output `SHORTLISTED` or `REJECTED`.
4. **Database Persistence:** Evaluation outcomes and records are saved via Spring Data JPA into H2 (`cvdb`).
5. **Dashboard Report:** The frontend displays stage-by-stage results, eligibility/skill checks, and the final shortlist or rejection status.

## 5. REST API Endpoints
- `POST /api/cv/screen` – Uploads a single CV file with screening criteria (`JobCriteria`) and runs the 7-stage evaluation pipeline.
- Existing CRUD/retrieval endpoints (where enabled) – Manage and inspect stored evaluation records in `cvdb`.

## 6. Conclusion
The upgraded Smart CV Analyzer models a realistic, end-to-end hiring screening workflow in a single upload pass. By combining Spring Boot, Apache PDFBox, Spring Data JPA with H2 (`cvdb`), and a Bootstrap 5 dashboard, the application delivers transparent stage-wise feedback and repeatable shortlisting decisions.