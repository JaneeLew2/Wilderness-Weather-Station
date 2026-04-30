package com.wilderness.weatherstation.controller;

import com.wilderness.weatherstation.model.*;
import com.wilderness.weatherstation.repository.*;
import com.wilderness.weatherstation.service.WeatherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    @Autowired private AlertLogRepository alertLogRepository;
    @Autowired private AlertThresholdRepository thresholdRepository;
    @Autowired private ZoneRepository zoneRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private WeatherService weatherService;

    /**
     * GET /api/alerts/logs
     * Returns the 50 most recent alert events.
     * Accessible by both rangers and visitors.
     */
    @GetMapping("/logs")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getAlertLogs() {
        List<Map<String, Object>> logs = alertLogRepository
            .findTop50ByOrderByTriggeredAtDesc()
            .stream()
            .map(a -> Map.<String, Object>of(
                "id",           a.getId(),
                "zoneName",     a.getZone().getName(),
                "alertType",    a.getAlertType().name(),
                "temperatureF", Math.round(a.getTemperatureF() * 10.0) / 10.0,
                "thresholdF",   a.getThresholdF(),
                "triggeredAt",  a.getTriggeredAt().toString(),
                "broadcastSent",a.isBroadcastSent(),
                "broadcastBy",  a.getBroadcastBy() != null ? a.getBroadcastBy().getFullName() : "System"
            ))
            .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of("logs", logs, "total", logs.size()));
    }

    /**
     * GET /api/alerts/thresholds
     * Returns current alert thresholds (global + per-zone overrides).
     */
    @GetMapping("/thresholds")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getThresholds() {
        List<AlertThreshold> thresholds = thresholdRepository.findAll();
        return ResponseEntity.ok(Map.of("thresholds", thresholds));
    }

    /**
     * POST /api/alerts/thresholds
     * Rangers update global or per-zone alert thresholds.
     * Body: { "zoneId": null, "heatThresholdF": 95, "coldThresholdF": 32 }
     */
    @PostMapping("/thresholds")
    @PreAuthorize("hasRole('RANGER')")
    public ResponseEntity<?> updateThreshold(
            @RequestBody ThresholdRequest request,
            Authentication auth) {

        // Validate range
        if (request.heatThresholdF() < 60 || request.heatThresholdF() > 130) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Heat threshold must be between 60°F and 130°F."));
        }
        if (request.coldThresholdF() < 0 || request.coldThresholdF() > 60) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Cold threshold must be between 0°F and 60°F."));
        }

        User ranger = userRepository.findByUsername(auth.getName()).orElseThrow();

        AlertThreshold threshold;
        if (request.zoneId() == null) {
            threshold = thresholdRepository.findByZoneIsNull()
                .orElse(new AlertThreshold());
            threshold.setZone(null);
        } else {
            Zone zone = zoneRepository.findById(request.zoneId())
                .orElseThrow(() -> new RuntimeException("Zone not found"));
            threshold = thresholdRepository.findByZoneId(request.zoneId())
                .orElse(new AlertThreshold());
            threshold.setZone(zone);
        }

        threshold.setHeatThresholdF(request.heatThresholdF());
        threshold.setColdThresholdF(request.coldThresholdF());
        threshold.setSetBy(ranger);
        threshold.setUpdatedAt(LocalDateTime.now());
        thresholdRepository.save(threshold);

        return ResponseEntity.ok(Map.of(
            "message",        "Thresholds updated successfully.",
            "heatThresholdF", request.heatThresholdF(),
            "coldThresholdF", request.coldThresholdF(),
            "scope",          request.zoneId() == null ? "global" : "zone-" + request.zoneId()
        ));
    }

    /**
     * POST /api/alerts/broadcast
     * Ranger manually broadcasts an alert to all visitors.
     * Body: { "zoneId": 1, "message": "Extreme heat at Hawksbill Peak" }
     */
    @PostMapping("/broadcast")
    @PreAuthorize("hasRole('RANGER')")
    public ResponseEntity<?> broadcastAlert(
            @RequestBody BroadcastRequest request,
            Authentication auth) {

        User ranger = userRepository.findByUsername(auth.getName()).orElseThrow();

        // Find zones currently in alert
        List<WeatherService.WeatherSnapshot> alertZones = weatherService.getAllZoneWeather()
            .stream()
            .filter(s -> s.isHeatAlert() || s.isFreezeAlert())
            .collect(Collectors.toList());

        if (alertZones.isEmpty() && request.zoneId() == null) {
            return ResponseEntity.ok(Map.of(
                "message", "No active alerts to broadcast. All zones are within safe thresholds."
            ));
        }

        // Mark relevant alert logs as broadcast
        List<AlertLog> recentAlerts = alertLogRepository.findTop50ByOrderByTriggeredAtDesc()
            .stream()
            .filter(a -> !a.isBroadcastSent())
            .filter(a -> request.zoneId() == null || a.getZone().getId().equals(request.zoneId()))
            .collect(Collectors.toList());

        recentAlerts.forEach(a -> {
            a.setBroadcastSent(true);
            a.setBroadcastBy(ranger);
        });
        alertLogRepository.saveAll(recentAlerts);

        // In a real system, you'd send push notifications, emails, or SMS here.
        // e.g.: notificationService.sendToAllVisitors(message, alertZones);

        return ResponseEntity.ok(Map.of(
            "message",       "Alert broadcast sent successfully.",
            "broadcastBy",   ranger.getFullName(),
            "alertCount",    recentAlerts.size(),
            "zonesAlerted",  alertZones.stream().map(WeatherService.WeatherSnapshot::getZoneName).collect(Collectors.toList()),
            "broadcastAt",   LocalDateTime.now().toString()
        ));
    }

    record ThresholdRequest(Long zoneId, double heatThresholdF, double coldThresholdF) {}
    record BroadcastRequest(Long zoneId, String message) {}
}
