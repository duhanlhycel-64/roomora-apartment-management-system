package com.duhan.ams.repository;

import com.duhan.ams.model.Lease;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaseRepository extends JpaRepository<Lease, Long> {
    boolean existsByUnit_IdAndActiveTrue(Long unitId);
}