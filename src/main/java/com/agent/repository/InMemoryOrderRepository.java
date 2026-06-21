package com.agent.repository;

import com.agent.domain.Order;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Repository;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryOrderRepository {
    private final ConcurrentHashMap<String, Order> orders = new ConcurrentHashMap<>();
    private final Set<String> refundedOrders = ConcurrentHashMap.newKeySet();

    @PostConstruct
    public void init() {
        // DELIVERED — elegibles para devolución
        orders.put("1001", new Order("1001", "Carlos García",    "carlos@email.com",  "Auriculares Sony WH-1000XM5",    "DELIVERED", 349.99, "2026-05-10", "2026-05-14"));
        orders.put("1002", new Order("1002", "Laura Martínez",   "laura@email.com",   "iPhone 15 Pro 256GB",             "DELIVERED", 1199.00,"2026-05-18", "2026-05-22"));
        orders.put("1003", new Order("1003", "Miguel Torres",    "miguel@email.com",  "Teclado mecánico Keychron K2",   "DELIVERED",  89.99, "2026-06-01", "2026-06-05"));
        orders.put("1004", new Order("1004", "Ana López",        "ana@email.com",     "Monitor LG 27\" 4K",             "DELIVERED", 499.00, "2026-06-08", "2026-06-12"));

        // SHIPPED — en camino, no elegibles aún
        orders.put("2001", new Order("2001", "Pedro Sánchez",    "pedro@email.com",   "Nintendo Switch OLED",           "SHIPPED",   349.00, "2026-06-15", null));
        orders.put("2002", new Order("2002", "Sofía Ruiz",       "sofia@email.com",   "Cafetera Nespresso Vertuo",      "SHIPPED",   129.99, "2026-06-17", null));
        orders.put("2003", new Order("2003", "Javier Moreno",    "javier@email.com",  "Zapatillas Nike Air Max 90",     "SHIPPED",    95.00, "2026-06-19", null));

        // PENDING — pendientes de envío
        orders.put("3001", new Order("3001", "Elena Fernández",  "elena@email.com",   "Libro 'Clean Code'",             "PENDING",    35.99, "2026-06-20", null));
        orders.put("3002", new Order("3002", "Roberto Díaz",     "roberto@email.com", "Silla ergonómica Secretlab",     "PENDING",   499.99, "2026-06-20", null));

        // CANCELLED — cancelados
        orders.put("4001", new Order("4001", "Marta Jiménez",    "marta@email.com",   "Tablet Samsung Galaxy Tab S9",   "CANCELLED", 649.00, "2026-06-10", null));

        // RETURNED — ya devueltos previamente
        orders.put("5001", new Order("5001", "David Álvarez",    "david@email.com",   "Robot aspirador Roomba j7+",     "RETURNED",  599.00, "2026-05-01", "2026-05-06"));
        refundedOrders.add("5001");
    }

    public Order findById(String orderId) {
        return orders.get(orderId);
    }

    public boolean processRefund(String orderId) {
        Order order = orders.get(orderId);
        if (order == null) return false;
        if (!"DELIVERED".equals(order.status())) return false;
        if (refundedOrders.contains(orderId)) return false;
        return refundedOrders.add(orderId);
    }
}
