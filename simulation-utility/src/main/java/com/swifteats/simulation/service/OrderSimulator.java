package com.swifteats.simulation.service;

import com.swifteats.catalog.entity.Restaurant;
import com.swifteats.common.dto.OrderDTO;
import com.swifteats.order.entity.Customer;
import com.swifteats.order.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Service for simulating order creation.
 * Automatically triggers 50 unique orders across customers.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Order(2) // Run after BootstrapService
public class OrderSimulator implements CommandLineRunner {
    private final CustomerRepository customerRepository;
    private final RestTemplate restTemplate;
    private final Random random = new Random();

    @Value("${simulation.enabled:false}")
    private boolean simulationEnabled;

    @Value("${simulation.orders.count:50}")
    private int orderCount;

    @Value("${services.order-service:http://localhost:8081}")
    private String orderServiceUrl;

    @Value("${services.catalog-service:http://localhost:8082}")
    private String catalogServiceUrl;

    // Sample menu items for simulation
    private static final String[][] MENU_ITEMS = {
        {"item-001", "Butter Chicken", "100"},
        {"item-002", "Biryani", "150"},
        {"item-003", "Paneer Tikka", "120"},
        {"item-004", "Dal Makhani", "90"},
        {"item-005", "Naan", "30"},
        {"item-006", "Samosa", "25"},
        {"item-007", "Masala Dosa", "80"},
        {"item-008", "Vada Pav", "20"},
        {"item-009", "Pav Bhaji", "70"},
        {"item-010", "Chole Bhature", "100"}
    };

    // Restaurant IDs will be fetched from catalog-service
    private List<String> restaurantIds = new ArrayList<>();

    @Override
    public void run(String... args) {
        if (!simulationEnabled) {
            log.info("Order simulation is disabled. Set simulation.enabled=true to enable.");
            return;
        }

        log.info("Starting order simulation...");
        log.info("Order service URL: {}", orderServiceUrl);
        log.info("Catalog service URL: {}", catalogServiceUrl);
        
        // Check if order-service is available
        if (!isOrderServiceAvailable()) {
            log.error("Order service is not available at {}. Please start order-service first.", orderServiceUrl);
            return;
        }
        
        // Fetch restaurants from catalog-service
        if (!fetchRestaurants()) {
            log.warn("Could not fetch restaurants from catalog-service. Using fallback restaurant IDs.");
            // Fallback to sample IDs if catalog-service is not available
            restaurantIds = List.of("rest-001", "rest-002", "rest-003", "rest-004", "rest-005");
        }
        
        if (restaurantIds.isEmpty()) {
            log.error("No restaurants available. Cannot create orders.");
            return;
        }
        
        log.info("Using {} restaurants for order simulation", restaurantIds.size());
        
        // Wait a bit for order-service to be fully ready
        try {
            log.info("Waiting 3 seconds for order-service to be ready...");
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        List<Customer> customers = customerRepository.findAll();
        log.info("Found {} customers in database", customers.size());
        
        if (customers.isEmpty()) {
            log.warn("No customers found. Please run bootstrap first.");
            return;
        }

        int created = 0;
        int failed = 0;
        int maxOrders = Math.min(orderCount, customers.size() * 2); // Allow multiple orders per customer
        
        for (int i = 0; i < maxOrders; i++) {
            try {
                Customer customer = customers.get(i % customers.size());
                boolean success = createOrder(customer);
                if (success) {
                    created++;
                } else {
                    failed++;
                }
                
                // Small delay to avoid overwhelming the service
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Order simulation interrupted");
                break;
            } catch (Exception e) {
                failed++;
                log.error("Failed to create order {}: {}", i + 1, e.getMessage(), e);
            }
        }

        log.info("Order simulation completed! Created: {}, Failed: {}, Total attempted: {}", 
                created, failed, created + failed);
    }

    private boolean createOrder(Customer customer) {
        try {
            OrderDTO.OrderItemDTO item1 = createOrderItem(0);
            OrderDTO.OrderItemDTO item2 = createOrderItem(random.nextInt(MENU_ITEMS.length));
            
            BigDecimal totalAmount = item1.getPrice()
                    .multiply(BigDecimal.valueOf(item1.getQuantity()))
                    .add(item2.getPrice().multiply(BigDecimal.valueOf(item2.getQuantity())));

            // Select a random restaurant from the fetched list
            String restaurantId = restaurantIds.get(random.nextInt(restaurantIds.size()));
            
            OrderDTO orderDTO = OrderDTO.builder()
                    .customerId(customer.getId())
                    .restaurantId(restaurantId)
                    .items(List.of(item1, item2))
                    .totalAmount(totalAmount)
                    .deliveryAddress(customer.getAddress())
                    .build();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<OrderDTO> request = new HttpEntity<>(orderDTO, headers);

            log.debug("Creating order for customer: {} at restaurant: {}", 
                    customer.getId(), orderDTO.getRestaurantId());
            
            // Use Map to handle JSON response without deserialization issues
            ResponseEntity<java.util.Map> response = restTemplate.postForEntity(
                    orderServiceUrl + "/api/orders", request, java.util.Map.class);
            
            if (response.getStatusCode().is2xxSuccessful()) {
                log.debug("Successfully created order for customer: {} - Order ID: {}", 
                        customer.getId(), response.getBody() != null ? response.getBody().get("id") : "unknown");
                return true;
            } else {
                log.warn("Order creation returned status: {} for customer: {}", 
                        response.getStatusCode(), customer.getId());
                return false;
            }
        } catch (org.springframework.web.client.ResourceAccessException e) {
            log.error("Cannot connect to order-service at {}. Is it running? Error: {}", 
                    orderServiceUrl, e.getMessage());
            return false;
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            log.error("HTTP error creating order for customer {}: Status={}, Body={}", 
                    customer.getId(), e.getStatusCode(), e.getResponseBodyAsString());
            return false;
        } catch (org.springframework.web.client.HttpServerErrorException e) {
            log.error("Server error creating order for customer {}: Status={}, Body={}", 
                    customer.getId(), e.getStatusCode(), e.getResponseBodyAsString());
            return false;
        } catch (Exception e) {
            log.error("Unexpected error creating order for customer {}: {}", 
                    customer.getId(), e.getMessage(), e);
            return false;
        }
    }

    private OrderDTO.OrderItemDTO createOrderItem(int index) {
        String[] item = MENU_ITEMS[index % MENU_ITEMS.length];
        return OrderDTO.OrderItemDTO.builder()
                .menuItemId(item[0])
                .name(item[1])
                .quantity(1 + random.nextInt(3)) // 1-3 items
                .price(new BigDecimal(item[2]))
                .build();
    }
    
    /**
     * Fetches restaurants from catalog-service.
     * Tries multiple cities to collect restaurant IDs.
     * Returns true if successful, false otherwise.
     */
    private boolean fetchRestaurants() {
        String[] cities = {"Mumbai", "Pune", "Nagpur", "Aurangabad", "Nashik", 
                           "Solapur", "Thane", "Kalyan", "Vasai", "Kolhapur"};
        
        List<String> allRestaurantIds = new ArrayList<>();
        
        for (String city : cities) {
            try {
                ResponseEntity<List<Restaurant>> response = restTemplate.exchange(
                        catalogServiceUrl + "/api/restaurants/city/" + city,
                        HttpMethod.GET,
                        null,
                        new ParameterizedTypeReference<List<Restaurant>>() {}
                );
                
                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    List<String> cityRestaurantIds = response.getBody().stream()
                            .map(Restaurant::getId)
                            .filter(id -> id != null && !id.isEmpty())
                            .collect(Collectors.toList());
                    
                    allRestaurantIds.addAll(cityRestaurantIds);
                    
                    if (!cityRestaurantIds.isEmpty()) {
                        log.debug("Found {} restaurants in {}", cityRestaurantIds.size(), city);
                    }
                }
            } catch (Exception e) {
                log.debug("Could not fetch restaurants from city {}: {}", city, e.getMessage());
                // Continue to next city
            }
        }
        
        if (!allRestaurantIds.isEmpty()) {
            restaurantIds = allRestaurantIds;
            log.info("Fetched {} restaurants from catalog-service across {} cities", 
                    restaurantIds.size(), cities.length);
            return true;
        }
        
        log.warn("No restaurants found in any city. Will use fallback restaurant IDs.");
        return false;
    }
    
    /**
     * Checks if order-service is available and responding.
     */
    private boolean isOrderServiceAvailable() {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(
                    orderServiceUrl + "/actuator/health", String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.warn("Order service health check failed: {}", e.getMessage());
            return false;
        }
    }
}
