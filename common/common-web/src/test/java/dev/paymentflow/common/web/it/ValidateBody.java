package dev.paymentflow.common.web.it;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ValidateBody(@NotNull BigDecimal amount) {}
