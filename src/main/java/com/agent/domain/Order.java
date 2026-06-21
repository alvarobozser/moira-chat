package com.agent.domain;

public record Order(
        String id,
        String customerName,
        String customerEmail,
        String product,
        String status,
        double amount,
        String orderDate,
        String deliveryDate
) {
}
