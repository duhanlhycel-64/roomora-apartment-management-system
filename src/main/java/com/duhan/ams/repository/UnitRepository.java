package com.duhan.ams.repository;

import com.duhan.ams.model.Unit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UnitRepository extends JpaRepository<Unit, Long> {
    Optional<Unit> findByUnitNumberIgnoreCase(String unitNumber);
}