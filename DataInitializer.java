package com.wilderness.weatherstation.config;

import com.wilderness.weatherstation.model.*;
import com.wilderness.weatherstation.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired private UserRepository userRepository;
    @Autowired private ZoneRepository zoneRepository;
    @Autowired private AlertThresholdRepository thresholdRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Value("${app.alert.default-heat-threshold-f}") private double defaultHeat;
    @Value("${app.alert.default-cold-threshold-f}") private double defaultCold;

    @Override
    public void run(String... args) {
        seedUsers();
        seedZones();
        seedDefaultThreshold();
        log.info("Database seeded. App ready at http://localhost:8080");
    }

    private void seedUsers() {
        if (userRepository.count() > 0) return;

        User ranger = new User();
        ranger.setUsername("ranger01");
        ranger.setPassword(passwordEncoder.encode("forest2025")); // BCrypt hashed
        ranger.setFullName("Ranger Kim");
        ranger.setRole(User.Role.RANGER);
        userRepository.save(ranger);

        User visitor = new User();
        visitor.setUsername("visitor");
        visitor.setPassword(passwordEncoder.encode("explore"));
        visitor.setFullName("Guest Visitor");
        visitor.setRole(User.Role.VISITOR);
        userRepository.save(visitor);

        log.info("Seeded 2 default users (ranger01, visitor)");
    }

    private void seedZones() {
        if (zoneRepository.count() > 0) return;

        Object[][] zones = {
            {"Skyline Drive Summit", 38.5316, -78.4524, "3,680 ft", "Luray,VA,US"},
            {"Big Meadows",          38.5235, -78.4384, "3,510 ft", "Elkton,VA,US"},
            {"Hawksbill Peak",       38.5574, -78.4069, "4,051 ft", "Shenandoah,VA,US"},
            {"Stony Man Trail",      38.5874, -78.4079, "4,011 ft", "Stanley,VA,US"},
            {"Thornton Gap",         38.6610, -78.3232, "2,307 ft", "Sperryville,VA,US"},
            {"Swift Run Gap",        38.3827, -78.5250, "2,365 ft", "Elkton,VA,US"},
        };

        for (Object[] z : zones) {
            Zone zone = new Zone();
            zone.setName((String) z[0]);
            zone.setLatitude((double) z[1]);
            zone.setLongitude((double) z[2]);
            zone.setElevation((String) z[3]);
            zone.setOwmCityQuery((String) z[4]);
            zoneRepository.save(zone);
        }

        log.info("Seeded 6 Shenandoah monitoring zones");
    }

    private void seedDefaultThreshold() {
        if (thresholdRepository.count() > 0) return;

        AlertThreshold global = new AlertThreshold();
        global.setZone(null); // null = global default
        global.setHeatThresholdF(defaultHeat);
        global.setColdThresholdF(defaultCold);
        thresholdRepository.save(global);

        log.info("Seeded default alert thresholds: heat={}°F, cold={}°F", defaultHeat, defaultCold);
    }
}
