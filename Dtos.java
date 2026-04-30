package com.wilderness.weatherstation.dto;

import com.wilderness.weatherstation.model.User;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

// ─── AUTH DTOs ────────────────────────────────────────────────────────────────

/** Sent by the client on POST /api/auth/login */
@Data
class LoginRequest {
    @NotBlank private String username;
    @NotBlank private String password;
    @NotBlank private String role; // "RANGER" or "VISITOR"
}

/** Returned after successful login */
@Data
class LoginResponse {
    private String token;
    private String username;
    private String fullName;
    private String role;
    private long expiresInMs;
}

/** Sent by the client on POST /api/auth/register */
@Data
class RegisterRequest {
    @NotBlank private String username;
    @NotBlank private String password;
    @NotBlank private String fullName;
    private User.Role role = User.Role.VISITOR; // default to visitor
}

// ─── WEATHER DTOs ─────────────────────────────────────────────────────────────

/** Current weather for a single zone — returned by GET /api/weather/zones/{id} */
@Data
class ZoneWeatherResponse {
    private Long zoneId;
    private String zoneName;
    private double latitude;
    private double longitude;
    private String elevation;
    private double temperatureF;
    private int humidity;
    private double windSpeedMph;
    private int uvIndex;
    private String condition;
    private boolean heatAlert;
    private boolean freezeAlert;
    private double heatThresholdF;
    private double coldThresholdF;
    private LocalDateTime fetchedAt;
}

/** Snapshot of all zones — returned by GET /api/weather/zones */
@Data
class AllZonesResponse {
    private List<ZoneWeatherResponse> zones;
    private int activeAlerts;
    private LocalDateTime generatedAt;
}

// ─── ALERT DTOs ───────────────────────────────────────────────────────────────

/** Sent by ranger on POST /api/alerts/thresholds */
@Data
class ThresholdUpdateRequest {
    private Long zoneId;       // null = update global default
    private double heatThresholdF;
    private double coldThresholdF;
}

/** Sent by ranger on POST /api/alerts/broadcast */
@Data
class BroadcastRequest {
    private Long zoneId;       // null = broadcast for all alert zones
    private String message;    // optional custom message
}

/** Returned by GET /api/alerts/logs */
@Data
class AlertLogResponse {
    private Long id;
    private String zoneName;
    private String alertType;
    private double temperatureF;
    private double thresholdF;
    private LocalDateTime triggeredAt;
    private String broadcastBy;
    private boolean broadcastSent;
}

// ─── GENERIC RESPONSE ─────────────────────────────────────────────────────────

/** Standard API response wrapper */
@Data
class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;

    public static <T> ApiResponse<T> ok(T data) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = true; r.data = data; return r;
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = true; r.message = message; r.data = data; return r;
    }

    public static <T> ApiResponse<T> error(String message) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = false; r.message = message; return r;
    }
}
