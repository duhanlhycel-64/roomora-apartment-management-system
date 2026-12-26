package com.duhan.ams.repository;

import com.duhan.ams.model.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findAllByOrderByIdDesc();
    List<LeaveRequest> findByTenantEmailOrderByIdDesc(String tenantEmail);
}
