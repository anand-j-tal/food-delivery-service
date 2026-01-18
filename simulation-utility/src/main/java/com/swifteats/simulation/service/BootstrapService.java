package com.swifteats.simulation.service;

import com.github.javafaker.Faker;
import com.swifteats.catalog.entity.MenuItem;
import com.swifteats.catalog.entity.Restaurant;
import com.swifteats.order.entity.Customer;
import com.swifteats.order.repository.CustomerRepository;
import com.swifteats.tracking.entity.Driver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service for bootstrapping test data.
 * Creates 50 dummy customers and 50 dummy drivers on startup.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BootstrapService implements CommandLineRunner {
    private final CustomerRepository customerRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final RestTemplate restTemplate;
    private final Faker faker = new Faker();

    @Value("${simulation.enabled:false}")
    private boolean simulationEnabled;

    @Value("${simulation.bootstrap.customers:50}")
    private int customerCount;

    @Value("${simulation.bootstrap.drivers:50}")
    private int driverCount;

    @Value("${simulation.bootstrap.restaurants:50}")
    private int restaurantCount;

    @Value("${services.catalog-service:http://localhost:8082}")
    private String catalogServiceUrl;

    @Override
    public void run(String... args) {
        if (!simulationEnabled) {
            log.info("Simulation is disabled. Set simulation.enabled=true to enable.");
            return;
        }

        log.info("Starting bootstrap data creation...");
        bootstrapCustomers();
        bootstrapDrivers();
        bootstrapRestaurants();
        log.info("Bootstrap data creation completed!");
    }

    /**
     * Creates dummy customer profiles in the Order DB.
     */
    private void bootstrapCustomers() {
        log.info("Creating {} customers...", customerCount);
        List<Customer> customers = new ArrayList<>();

        for (int i = 0; i < customerCount; i++) {
            Customer customer = Customer.builder()
                    .name(faker.name().fullName())
                    .email(faker.internet().emailAddress())
                    .phone(faker.phoneNumber().phoneNumber())
                    .address(faker.address().fullAddress() + ", Maharashtra, India")
                    .build();
            customers.add(customer);
        }

        customerRepository.saveAll(customers);
        log.info("Created {} customers successfully", customerCount);
    }

    /**
     * Creates dummy driver profiles in the Tracking Redis store.
     */
    private void bootstrapDrivers() {
        log.info("Creating {} drivers...", driverCount);
        
        for (int i = 0; i < driverCount; i++) {
            String driverId = UUID.randomUUID().toString();
            Driver driver = Driver.builder()
                    .id(driverId)
                    .name(faker.name().fullName())
                    .phone(faker.phoneNumber().phoneNumber())
                    .vehicleNumber(faker.regexify("[MH][0-9]{2}[A-Z]{2}[0-9]{4}")) // Maharashtra vehicle number format
                    .isAvailable(true)
                    .build();

            // Store driver in Redis
            String driverKey = "driver:profile:" + driverId;
            redisTemplate.opsForValue().set(driverKey, serializeDriver(driver));
            
            // Initialize driver location in Mumbai area (random coordinates)
            double latitude = 19.0760 + (faker.random().nextDouble() - 0.5) * 0.1; // Mumbai area
            double longitude = 72.8777 + (faker.random().nextDouble() - 0.5) * 0.1;
            
            // Store initial location
            redisTemplate.opsForHash().put("driver:locations", driverId, 
                    latitude + "," + longitude);
        }

        log.info("Created {} drivers successfully", driverCount);
    }

    /**
     * Creates dummy restaurant profiles in the Catalog MongoDB.
     */
    private void bootstrapRestaurants() {
        log.info("Creating {} restaurants...", restaurantCount);
        
        String[] cuisineTypes = {
            "Maharashtrian", "North Indian", "South Indian", "Chinese", 
            "Italian", "Mexican", "Thai", "Continental", "Fast Food", 
            "Desserts", "Beverages", "Street Food"
        };
        
        String[] cities = {
            "Mumbai", "Pune", "Nagpur", "Aurangabad", "Nashik", 
            "Solapur", "Thane", "Kalyan", "Vasai", "Kolhapur"
        };
        
        String[] menuCategories = {
            "Main Course", "Appetizer", "Dessert", "Beverage", 
            "Soup", "Salad", "Bread", "Rice", "Snacks"
        };
        
        int successCount = 0;
        int failureCount = 0;
        
        for (int i = 0; i < restaurantCount; i++) {
            try {
                // Create restaurant with menu items
                Restaurant restaurant = Restaurant.builder()
                        .name(faker.company().name() + " Restaurant")
                        .description(faker.lorem().sentence(10))
                        .cuisineType(cuisineTypes[faker.random().nextInt(cuisineTypes.length)])
                        .address(faker.address().streetAddress())
                        .city(cities[faker.random().nextInt(cities.length)])
                        .state("Maharashtra")
                        .pincode(faker.address().zipCode())
                        .phone(faker.phoneNumber().phoneNumber())
                        .email(faker.internet().emailAddress())
                        .rating(faker.random().nextDouble() * 2 + 3.0) // 3.0 to 5.0
                        .totalRatings(faker.random().nextInt(10, 500))
                        .isActive(true)
                        .menuItems(createMenuItems(menuCategories))
                        .build();
                
                // Call catalog-service API to create restaurant
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<Restaurant> request = new HttpEntity<>(restaurant, headers);
                
                ResponseEntity<Restaurant> response = restTemplate.postForEntity(
                    catalogServiceUrl + "/api/restaurants",
                    request,
                    Restaurant.class
                );
                
                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    successCount++;
                    if ((i + 1) % 10 == 0) {
                        log.info("Created {} restaurants so far...", i + 1);
                    }
                } else {
                    failureCount++;
                    log.warn("Failed to create restaurant: {}", restaurant.getName());
                }
                
                // Small delay to avoid overwhelming the service
                Thread.sleep(50);
                
            } catch (Exception e) {
                failureCount++;
                log.error("Error creating restaurant {}: {}", i + 1, e.getMessage());
            }
        }
        
        log.info("Created {} restaurants successfully, {} failed", successCount, failureCount);
    }
    
    /**
     * Creates a list of menu items for a restaurant.
     */
    private List<MenuItem> createMenuItems(String[] categories) {
        List<MenuItem> menuItems = new ArrayList<>();
        int itemCount = faker.random().nextInt(5, 15); // 5 to 15 items per restaurant
        
        for (int i = 0; i < itemCount; i++) {
            String category = categories[faker.random().nextInt(categories.length)];
            MenuItem item = MenuItem.builder()
                    .id(UUID.randomUUID().toString())
                    .name(faker.food().dish())
                    .description(faker.lorem().sentence(5))
                    .category(category)
                    .price(BigDecimal.valueOf(faker.random().nextDouble() * 400 + 50)) // ₹50 to ₹450
                    .isAvailable(true)
                    .imageUrl("https://via.placeholder.com/300x200?text=" + faker.food().dish().replace(" ", "+"))
                    .preparationTimeMinutes(faker.random().nextInt(10, 45))
                    .build();
            menuItems.add(item);
        }
        
        return menuItems;
    }

    private String serializeDriver(Driver driver) {
        return String.format("%s|%s|%s|%s|%s", 
                driver.getId(), driver.getName(), driver.getPhone(), 
                driver.getVehicleNumber(), driver.getIsAvailable());
    }
}
