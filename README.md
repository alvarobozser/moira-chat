# TechStore Support Agent

Agente de atención al cliente construido con Spring AI 2.0 y Claude (Anthropic).
Gestiona consultas de pedidos y tramita devoluciones de forma autónoma.

---

## Lo que hace este sistema que un backend tradicional no puede

Un backend clásico ejecuta lógica determinista: `if status == DELIVERED → allow refund`.
Este sistema añade una segunda capa de inteligencia **no determinista** encima de esa lógica.

### Capa 1 — Orquestación autónoma (no determinista)

**Moira** (agente principal) decide por sí sola qué pasos ejecutar y en qué orden,
sin ningún `if/else` que lo controle. Ante la frase:

> *"el producto llegó roto, quiero que me devuelvan el dinero"*

Moira infiere que debe:
1. Pedir el ID del pedido si no lo tiene
2. Consultar el estado antes de prometer nada
3. Evaluar el fraude con el motivo dado
4. Actuar según el resultado — todo sin lógica de flujo explícita en el código

El mismo mensaje con distinto contexto puede producir flujos distintos.
Eso es imposible de modelar con código procedural.

### Capa 2 — Detección de fraude (no determinista)

Antes de aprobar cualquier devolución, Moira invoca internamente un **subagente especializado**
que nunca ve el cliente. Este subagente evalúa el motivo de la devolución y devuelve:

```json
{ "suspicious": true, "riskLevel": "HIGH", "reasoning": "El cliente afirma no haber recibido el pedido pero el estado es DELIVERED con fecha de entrega registrada." }
```

Dos clientes con motivos similares pueden obtener `riskLevel` diferente según el contexto.
No hay reglas hardcodeadas — el modelo razona sobre el lenguaje natural.

### Capa 3 — Recomendador de compensación (no determinista)

Tras aprobar una devolución, un tercer subagente decide autónomamente si el cliente merece
compensación adicional — cupón, descuento o envío prioritario — basándose en el importe
del pedido, la gravedad del motivo y el tono detectado en la conversación.

```json
{ "type": "VOUCHER", "value": "15€", "reason": "Pedido de alto valor con producto dañado y cliente muy frustrado." }
```

El mismo caso con tono calmado puede no generar compensación. Con tono muy frustrado y
pedido de alto valor, el agente decide escalar la retención. Sin una sola regla escrita.


---

## Arquitectura

```
Cliente → POST /api/support/chat
              │
          MOIRA (agente público — Claude)
          ├── getOrderDetails       → Java / repositorio
          ├── processRefund         → Java / repositorio
          ├── analyzeFraudRisk      → Subagente fraude (Claude interno)
          └── recommendCompensation → Subagente compensación (Claude interno)
```

Cada subagente interno tiene un system prompt especializado y no tiene tools.
Solo razonan sobre texto y devuelven JSON estructurado que Spring AI deserializa
directamente a su record Java vía `.entity()`.

---

## Pedidos de prueba

| ID   | Cliente         | Producto                     | Estado    | Importe   |
|------|-----------------|------------------------------|-----------|-----------|
| 1001 | Carlos García   | Auriculares Sony WH-1000XM5  | DELIVERED | 349,99 €  |
| 1002 | Laura Martínez  | iPhone 15 Pro 256GB          | DELIVERED | 1.199,00 €|
| 2001 | Pedro Sánchez   | Nintendo Switch OLED         | SHIPPED   | 349,00 €  |
| 3001 | Elena Fernández | Libro 'Clean Code'           | PENDING   | 35,99 €   |
| 4001 | Marta Jiménez   | Tablet Samsung Galaxy Tab S9 | CANCELLED | 649,00 €  |
| 5001 | David Álvarez   | Robot aspirador Roomba j7+   | RETURNED  | 599,00 €  |

---

## Configuración

```properties
# src/main/resources/application.properties
spring.ai.anthropic.api-key=YOUR_API_KEY
```

## Ejecutar

```bash
./mvnw spring-boot:run
```

## Uso

```bash
curl -X POST http://localhost:8080/api/support/chat \
  -H "Content-Type: text/plain" \
  -d "Quiero devolver el pedido 1001, llegó dañado"
```

---

## Estructura

```
src/main/
├── java/com/agent/
│   ├── config/     AgentConfig.java         — dos ChatClient (Moira + subagente fraude)
│   ├── domain/     Order, RefundResult, FraudAnalysis
│   ├── repository/ InMemoryOrderRepository  — datos en memoria
│   ├── service/    OrderService             — reglas de negocio deterministas
│   ├── tools/      OrderTools               — tools expuestas a Moira
│   └── controller/ SupportController        — endpoint REST
└── resources/
    └── prompts/    support-agent-system.txt — system prompt de Moira (editable sin recompilar)
```
