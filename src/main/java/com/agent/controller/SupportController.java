package com.agent.controller;

import com.agent.service.CustomerSupportAgent;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/support")
public class SupportController {
    private final CustomerSupportAgent customerSupportAgent;

    public SupportController(CustomerSupportAgent customerSupportAgent) {
        this.customerSupportAgent = customerSupportAgent;
    }

    @PostMapping("/chat")
    public String chat(@RequestBody String message) {
        return customerSupportAgent.chat(message);
    }
}
