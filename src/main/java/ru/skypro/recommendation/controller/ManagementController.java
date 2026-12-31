package ru.skypro.recommendation.controller;

import org.springframework.boot.info.BuildProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.skypro.recommendation.dto.ManagementInfoResponse;
import ru.skypro.recommendation.repository.RecommendationRepository;

@RestController
@RequestMapping("/management")
public class ManagementController {

    private final RecommendationRepository recommendationRepository;
    private final BuildProperties buildProperties;

    public ManagementController(
            RecommendationRepository recommendationRepository,
            BuildProperties buildProperties) {
        this.recommendationRepository = recommendationRepository;
        this.buildProperties = buildProperties;
    }

    @PostMapping("/clear-caches")
    public ResponseEntity<Void> clearCaches() {
        recommendationRepository.clearCaches();
        return ResponseEntity.ok().build();
    }

    @GetMapping("/info")
    public ManagementInfoResponse getInfo() {
        String name = buildProperties.getArtifact();
        if (name == null || name.isBlank()) {
            name = buildProperties.getName();
        }
        return new ManagementInfoResponse(name, buildProperties.getVersion());
    }
}
