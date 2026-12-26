package com.duhan.ams.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AdminDtos {
    public record CreateUnitRequest(String unitNumber, BigDecimal monthlyRent) {}
    public record UnitResponse(Long id, String unitNumber, BigDecimal monthlyRent, String status) {}
    public record CreateLeaseRequest(Long tenantId, Long unitId, LocalDate startDate) {}
    public record LeaseResponse(Long id, Long tenantId, String tenantEmail, Long unitId, String unitNumber, LocalDate startDate, boolean active) {}
    public record CreateBillRequest(Long leaseId, BigDecimal amount, LocalDate dueDate) {}
}