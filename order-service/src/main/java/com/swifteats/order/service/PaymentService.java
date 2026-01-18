package com.swifteats.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for processing payments.
 * Implements non-blocking payment processing with RabbitMQ fallback
 * if payment gateway is unavailable.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {
    private final RabbitTemplate rabbitTemplate;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${payment.gateway.url}")
    private String paymentGatewayUrl;

    @Value("${payment.gateway.timeout-ms}")
    private int timeoutMs;

    /**
     * Processes payment for an order.
     * If payment gateway is down, buffers the request in RabbitMQ.
     * 
     * @param orderId Order ID
     * @param amount Payment amount
     */
    @Async
    public void processPayment(String orderId, BigDecimal amount) {
        log.info("Processing payment for order: {}, amount: {}", orderId, amount);

        try {
            // Attempt to call payment gateway
            Map<String, Object> paymentRequest = new HashMap<>();
            paymentRequest.put("orderId", orderId);
            paymentRequest.put("amount", amount);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    paymentGatewayUrl, paymentRequest, Map.class);

            if (response.getStatusCode() == HttpStatus.OK) {
                log.info("Payment processed successfully for order: {}", orderId);
                return;
            }

            throw new RuntimeException("Payment gateway returned: " + response.getStatusCode());

        } catch (ResourceAccessException e) {
            // Payment gateway is down - buffer in RabbitMQ
            log.warn("Payment gateway unavailable, buffering payment request in RabbitMQ: {}", e.getMessage());
            bufferPaymentRequest(orderId, amount);
        } catch (Exception e) {
            log.error("Payment processing failed for order: {}", orderId, e);
            bufferPaymentRequest(orderId, amount);
        }
    }

    /**
     * Buffers payment request in RabbitMQ for later processing.
     */
    private void bufferPaymentRequest(String orderId, BigDecimal amount) {
        Map<String, Object> paymentRequest = new HashMap<>();
        paymentRequest.put("orderId", orderId);
        paymentRequest.put("amount", amount);
        paymentRequest.put("timestamp", System.currentTimeMillis());

        rabbitTemplate.convertAndSend("payment.exchange", "payment.pending", paymentRequest);
        log.info("Payment request buffered in RabbitMQ for order: {}", orderId);
    }
}
