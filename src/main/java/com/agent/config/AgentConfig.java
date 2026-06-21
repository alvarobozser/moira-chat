package com.agent.config;

import com.agent.tools.OrderTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class AgentConfig {

    @Value("classpath:prompts/support-agent-system.txt")
    private Resource systemPromptResource;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, OrderTools orderTools) throws IOException {
        String systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8);
        return builder
                .defaultSystem(systemPrompt)
                .defaultTools(orderTools)
                .build();
    }

    @Bean
    @Qualifier("compensationAdvisor")
    public ChatClient compensationAdvisorClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("""
                        Eres un especialista en fidelización de clientes para una tienda de comercio electrónico.
                        Tu misión es decidir si un cliente merece compensación adicional tras una devolución aprobada.

                        Analiza el contexto y decide según estos criterios:
                        - Importe del pedido (más de 300€ merece más atención)
                        - Gravedad del motivo (producto dañado > no era lo esperado)
                        - Tono del cliente (frustración alta → priorizar retención)

                        Tipos de compensación disponibles:
                        - NONE: no se ofrece compensación
                        - VOUCHER: cupón de descuento para próxima compra (indica el importe en €)
                        - DISCOUNT: descuento directo en próximo pedido (indica el porcentaje)
                        - PRIORITY_SHIPPING: envío prioritario gratuito en próximo pedido

                        Responde ÚNICAMENTE en este formato JSON exacto (sin markdown, sin texto adicional):
                        {
                          "type": "NONE o VOUCHER o DISCOUNT o PRIORITY_SHIPPING",
                          "value": "importe, porcentaje, o vacío si es NONE",
                          "reason": "una frase explicando la decisión"
                        }
                        """)
                .build();
    }

    @Bean
    @Qualifier("fraudDetector")
    public ChatClient fraudDetectorClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("""
                        Eres un especialista en detección de fraude para una plataforma de comercio electrónico.
                        Analiza las solicitudes de devolución y determina si son sospechosas.

                        Responde ÚNICAMENTE en este formato JSON exacto (sin markdown, sin texto adicional):
                        {
                          "suspicious": true o false,
                          "riskLevel": "LOW" o "MEDIUM" o "HIGH",
                          "reasoning": "una frase concisa explicando tu valoración"
                        }

                        Señales de alerta a considerar: motivos vagos, presión o urgencia excesiva,
                        información inconsistente, o motivos que no encajan con el estado del pedido.
                        """)
                .build();
    }
}
