package com.duhan.ams.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BillResponse(
    Long id,
    Long leaseId,
    String unitNumber,
    String tenantEmail,
    BigDecimal amount,
    LocalDate dueDate,
    String status
) {}