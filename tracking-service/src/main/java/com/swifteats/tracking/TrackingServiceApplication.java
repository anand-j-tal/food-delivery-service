package com.swifteats.tracking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main application class for Tracking Service.
 * Ingests GPS data (2k events/sec peak) using Redis Geospatial.
 */
@SpringBootApplication
public class TrackingServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(TrackingServiceApplication.class, args);
    }
}
