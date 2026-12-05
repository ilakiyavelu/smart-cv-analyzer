package com.smartcv.analyzer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/cv")
@CrossOrigin(origins = "*")
public class CvAnalysisController {

    @Autowired
    private CvAnalysisService cvAnalysisService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // POST: Single file upload -> CGPA check first, then full company screening
    @PostMapping("/screen")
    public ResponseEntity<CvAnalysisResult> screenSingleCandidate(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "criteria", required = false) String criteriaJson) {
        try {
            JobCriteria criteria = (criteriaJson != null && !criteriaJson.isBlank())
                    ? objectMapper.readValue(criteriaJson, JobCriteria.class)
                    : new JobCriteria();

            CvAnalysisResult result = cvAnalysisService.evaluateSingleCandidate(file, criteria);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping
    public ResponseEntity<List<CvAnalysisResult>> getAllCvs() {
        return ResponseEntity.ok(cvAnalysisService.getAllResults());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CvAnalysisResult> getCvById(@PathVariable Long id) {
        return ResponseEntity.ok(cvAnalysisService.getResultById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<HttpStatus> deleteCv(@PathVariable Long id) {
        cvAnalysisService.deleteResult(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}