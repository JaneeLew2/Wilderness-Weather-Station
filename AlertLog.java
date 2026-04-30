package com.wilderness.weatherstation.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "alert_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private Zone zone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertType alertType;

    @Column(nullable = false)
    private double temperatureF;

    @Column(nullable = false)
    private double thresholdF;

    @Column(nullable = false)
    private LocalDateTime triggeredAt = LocalDateTime.now();

    // null if system-generated, set if a ranger manually broadcast
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "broadcast_by_user_id")
    private User broadcastBy;

    private boolean broadcastSent = false;

    public enum AlertType {
        HEAT,   // temperature exceeded the high threshold
        FREEZE  // temperature dropped below the low threshold
    }
}
