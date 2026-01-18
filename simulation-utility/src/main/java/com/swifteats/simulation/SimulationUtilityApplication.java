package com.swifteats.simulation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Main application class for Simulation Utility.
 * Performs bootstrap data creation, order simulation, and GPS simulation.
 */
@SpringBootApplication
@EntityScan(basePackages = {"com.swifteats.order.entity"})
@EnableJpaRepositories(basePackages = {"com.swifteats.order.repository"})
public class SimulationUtilityApplication {
    public static void main(String[] args) {
        SpringApplication.run(SimulationUtilityApplication.class, args);
    }
}
