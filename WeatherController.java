package com.wilderness.weatherstation.controller;

import com.wilderness.weatherstation.service.WeatherService;
import com.wilderness.weatherstation.service.WeatherService.WeatherSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    @Autowired private WeatherService weatherService;

    /**
     * GET /api/weather/zones
     * Returns current weather for all active Shenandoah zones.
     * Public endpoint — no token required (visitors can bookmark this).
     */
    @GetMapping("/zones")
    public ResponseEntity<?> getAllZones() {
        List<WeatherSnapshot> snapshots = weatherService.getAllZoneWeather();
        long activeAlerts = snapshots.stream()
            .filter(s -> s.isHeatAlert() || s.isFreezeAlert())
            .count();

        return ResponseEntity.ok(Map.of(
            "zones",        snapshots,
            "activeAlerts", activeAlerts,
            "generatedAt",  LocalDateTime.now().toString()
        ));
    }

    /**
     * GET /api/weather/zones/{id}
     * Returns detailed weather for one zone.
     * Requires authentication (visitor or ranger).
     */
    @GetMapping("/zones/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getZone(@PathVariable Long id) {
        return weatherService.getZoneWeather(id)
            .map(snap -> ResponseEntity.ok((Object) snap))
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/weather/refresh
     * Triggers an immediate weather refresh for all zones.
     * Ranger only.
     */
    @PostMapping("/refresh")
    @PreAuthorize("hasRole('RANGER')")
    public ResponseEntity<?> forceRefresh() {
        weatherService.refreshAllZones();
        return ResponseEntity.ok(Map.of(
            "message",     "Weather data refreshed for all zones.",
            "refreshedAt", LocalDateTime.now().toString()
        ));
    }
}
