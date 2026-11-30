package com.healthcare.controller;

import com.healthcare.dto.HealthTimelineDTO;
import com.healthcare.service.HealthTimelineService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class HealthTimelineController {

    private final HealthTimelineService healthTimelineService;

    public HealthTimelineController(HealthTimelineService healthTimelineService) {
        this.healthTimelineService = healthTimelineService;
    }

    @GetMapping({
            "/api/timeline/patient/{patientId}",
            "/api/timeline/{patientId}",
            "/api/patients/{patientId}/timeline"
    })
    @PreAuthorize("hasRole('ADMIN') or @securityService.isPatientOwner(#patientId, authentication)")
    public ResponseEntity<List<HealthTimelineDTO.EventResponse>> getPatientTimeline(@PathVariable Long patientId) {
        List<HealthTimelineDTO.EventResponse> timeline = healthTimelineService.getPatientTimeline(patientId);
        return ResponseEntity.ok(timeline);
    }
}
