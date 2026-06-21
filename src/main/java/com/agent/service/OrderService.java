package com.agent.service;

import com.agent.domain.Order;
import com.agent.domain.RefundResult;
import com.agent.repository.InMemoryOrderRepository;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final InMemoryOrderRepository repository;

    public OrderService(InMemoryOrderRepository repository) {
        this.repository = repository;
    }

    public Order findById(String orderId) {
        return repository.findById(orderId);
    }

    public RefundResult processRefund(String orderId) {
        Order order = repository.findById(orderId);

        if (order == null) {
            return new RefundResult(false, "No se encontró ningún pedido con el identificador " + orderId + ".");
        }
        if ("RETURNED".equals(order.status()) || !repository.processRefund(orderId)) {
            if ("CANCELLED".equals(order.status())) {
                return new RefundResult(false, "El pedido " + orderId + " fue cancelado y no puede tramitarse una devolución.");
            }
            if (!"DELIVERED".equals(order.status())) {
                return new RefundResult(false,
                        "Solo se pueden tramitar devoluciones de pedidos entregados. El pedido " + orderId + " tiene estado: " + translateStatus(order.status()) + ".");
            }
            return new RefundResult(false, "El pedido " + orderId + " ya ha sido devuelto anteriormente.");
        }

        return new RefundResult(true,
                String.format("La devolución de %.2f € del pedido %s ha sido tramitada correctamente.", order.amount(), orderId));
    }

    private String translateStatus(String status) {
        return switch (status) {
            case "PENDING"   -> "PENDIENTE";
            case "SHIPPED"   -> "EN TRÁNSITO";
            case "DELIVERED" -> "ENTREGADO";
            case "CANCELLED" -> "CANCELADO";
            case "RETURNED"  -> "DEVUELTO";
            default          -> status;
        };
    }
}
