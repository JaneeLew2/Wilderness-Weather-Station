package com.wilderness.weatherstation.repository;

import com.wilderness.weatherstation.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
}

@Repository
interface ZoneRepository extends JpaRepository<Zone, Long> {
    List<Zone> findByActiveTrue();
}

@Repository
interface AlertLogRepository extends JpaRepository<AlertLog, Long> {

    List<AlertLog> findTop50ByOrderByTriggeredAtDesc();

    @Query("SELECT a FROM AlertLog a WHERE a.zone.id = :zoneId ORDER BY a.triggeredAt DESC")
    List<AlertLog> findByZoneIdOrderByTriggeredAtDesc(Long zoneId);

    @Query("SELECT COUNT(a) FROM AlertLog a WHERE a.broadcastSent = false")
    long countUnbroadcast();
}

@Repository
interface AlertThresholdRepository extends JpaRepository<AlertThreshold, Long> {

    // Global default (no zone set)
    Optional<AlertThreshold> findByZoneIsNull();

    // Per-zone override
    Optional<AlertThreshold> findByZoneId(Long zoneId);
}
