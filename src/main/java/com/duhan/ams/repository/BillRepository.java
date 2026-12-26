package com.duhan.ams.repository;

import com.duhan.ams.model.Bill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface BillRepository extends JpaRepository<Bill, Long> {
    List<Bill> findByLease_Tenant_IdOrderByDueDateDesc(Long tenantId);
    List<Bill> findByLease_Tenant_EmailIgnoreCaseOrderByDueDateDesc(String email);
    boolean existsByLease_IdAndDueDate(Long leaseId, LocalDate dueDate);
}
