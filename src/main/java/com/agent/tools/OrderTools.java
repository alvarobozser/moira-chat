package com.agent.tools;

import com.agent.domain.CompensationRecommendation;
import com.agent.domain.FraudAnalysis;
import com.agent.domain.Order;
import com.agent.domain.RefundResult;
import com.agent.service.OrderService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class OrderTools {
    private final OrderService orderService;
    private final ChatClient fraudDetectorClient;
    private final ChatClient compensationAdvisorClient;

    public OrderTools(OrderService orderService,
                      @Qualifier("fraudDetector") ChatClient fraudDetectorClient,
                      @Qualifier("compensationAdvisor") ChatClient compensationAdvisorClient) {
        this.orderService = orderService;
        this.fraudDetectorClient = fraudDetectorClient;
        this.compensationAdvisorClient = compensationAdvisorClient;
    }

    @Tool(description = "Obtiene los detalles de un pedido a partir de su identificador. Úsalo para consultar información sobre un pedido concreto: estado, importe, producto, cliente y fechas.")
    public Order getOrderDetails(
            @ToolParam(description = "El identificador del pedido a consultar") String orderId) {
        return orderService.findById(orderId);
    }

    @Tool(description = "Tramita la devolución de un pedido. Solo puede devolver pedidos con estado DELIVERED. Ejecuta siempre el análisis de fraude antes de llamar a esta herramienta.")
    public RefundResult processRefund(
            @ToolParam(description = "El identificador del pedido a devolver") String orderId) {
        return orderService.processRefund(orderId);
    }

    @Tool(description = "Analiza si una solicitud de devolución puede ser fraudulenta. Llama a esta herramienta antes de tramitar cualquier devolución para evaluar el riesgo.")
    public FraudAnalysis analyzeFraudRisk(
            @ToolParam(description = "El identificador del pedido sobre el que se solicita la devolución") String orderId,
            @ToolParam(description = "El motivo que ha indicado el cliente para solicitar la devolución") String customerReason) {

        if (orderService.findById(orderId) == null) {
            return new FraudAnalysis(true, "HIGH", "El pedido " + orderId + " no existe en el sistema.");
        }

        String prompt = "ID de pedido: " + orderId + "\nMotivo del cliente: " + customerReason;

        return fraudDetectorClient.prompt()
                .user(prompt)
                .call()
                .entity(FraudAnalysis.class);
    }

    @Tool(description = "Recomienda una compensación adicional para el cliente tras aprobar una devolución. Llama a esta herramienta siempre después de procesar una devolución exitosa.")
    public CompensationRecommendation recommendCompensation(
            @ToolParam(description = "El identificador del pedido devuelto") String orderId,
            @ToolParam(description = "El motivo de devolución indicado por el cliente") String customerReason,
            @ToolParam(description = "El tono general del cliente durante la conversación: CALMADO, FRUSTRADO o MUY_FRUSTRADO") String customerTone) {

        Order order = orderService.findById(orderId);
        String prompt = String.format(
                "Pedido: %s | Producto: %s | Importe: %.2f€ | Motivo: %s | Tono del cliente: %s",
                orderId, order.product(), order.amount(), customerReason, customerTone
        );

        return compensationAdvisorClient.prompt()
                .user(prompt)
                .call()
                .entity(CompensationRecommendation.class);
    }
}
