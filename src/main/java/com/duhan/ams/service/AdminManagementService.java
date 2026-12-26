package com.duhan.ams.service;

import com.duhan.ams.dto.AdminDtos.*;
import com.duhan.ams.dto.BillResponse;
import com.duhan.ams.model.*;
import com.duhan.ams.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminManagementService {
    private final UnitRepository unitRepository;
    private final LeaseRepository leaseRepository;
    private final UserRepository userRepository;
    private final BillRepository billRepository;

    public AdminManagementService(
        UnitRepository unitRepository,
        LeaseRepository leaseRepository,
        UserRepository userRepository,
        BillRepository billRepository
    ) {
        this.unitRepository = unitRepository;
        this.leaseRepository = leaseRepository;
        this.userRepository = userRepository;
        this.billRepository = billRepository;
    }

    public List<UnitResponse> listUnits() {
        return unitRepository.findAll().stream()
            .map(u -> new UnitResponse(u.getId(), u.getUnitNumber(), u.getMonthlyRent(), u.getStatus()))
            .toList();
    }

    @Transactional
    public UnitResponse createUnit(CreateUnitRequest req) {
        if (req.unitNumber() == null || req.unitNumber().isBlank() || req.monthlyRent() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "unitNumber and monthlyRent are required");
        }
        if (unitRepository.findByUnitNumberIgnoreCase(req.unitNumber().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unit number already exists");
        }
        Unit unit = new Unit();
        unit.setUnitNumber(req.unitNumber().trim().toUpperCase());
        unit.setMonthlyRent(req.monthlyRent());
        unit.setStatus("AVAILABLE");
        Unit saved = unitRepository.save(unit);
        return new UnitResponse(saved.getId(), saved.getUnitNumber(), saved.getMonthlyRent(), saved.getStatus());
    }

    @Transactional
    public LeaseResponse createLease(CreateLeaseRequest req) {
        if (req.tenantId() == null || req.unitId() == null || req.startDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tenantId, unitId, and startDate are required");
        }
        User tenant = userRepository.findById(req.tenantId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));
        if (!"TENANT".equalsIgnoreCase(tenant.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not a TENANT");
        }
        Unit unit = unitRepository.findById(req.unitId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit not found"));
        if (leaseRepository.existsByUnit_IdAndActiveTrue(unit.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unit already has an active lease");
        }

        unit.setStatus("OCCUPIED");
        unitRepository.save(unit);

        Lease lease = new Lease();
        lease.setTenant(tenant);
        lease.setUnit(unit);
        lease.setStartDate(req.startDate());
        lease.setActive(true);
        Lease saved = leaseRepository.save(lease);

        return new LeaseResponse(
            saved.getId(),
            tenant.getId(),
            tenant.getEmail(),
            unit.getId(),
            unit.getUnitNumber(),
            saved.getStartDate(),
            saved.isActive()
        );
    }

    @Transactional
    public BillResponse generateBill(CreateBillRequest req) {
        if (req.leaseId() == null || req.dueDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "leaseId and dueDate are required");
        }
        Lease lease = leaseRepository.findById(req.leaseId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lease not found"));
        if (!lease.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot bill an inactive lease");
        }

        Bill bill = new Bill();
        bill.setLease(lease);
        bill.setAmount(req.amount() != null ? req.amount() : lease.getUnit().getMonthlyRent());
        bill.setDueDate(req.dueDate());
        bill.setStatus("UNPAID");
        Bill saved = billRepository.save(bill);

        return new BillResponse(
            saved.getId(),
            lease.getId(),
            lease.getUnit().getUnitNumber(),
            lease.getTenant().getEmail(),
            saved.getAmount(),
            saved.getDueDate(),
            saved.getStatus()
        );
    }
}