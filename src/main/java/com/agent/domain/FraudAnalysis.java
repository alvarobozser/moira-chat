package com.agent.domain;

public record FraudAnalysis(boolean suspicious, String riskLevel, String reasoning) {
}
