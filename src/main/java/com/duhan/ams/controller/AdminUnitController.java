package com.duhan.ams.controller;

import com.duhan.ams.model.Lease;
import com.duhan.ams.model.Unit;
import com.duhan.ams.repository.LeaseRepository;
import com.duhan.ams.repository.UnitRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/admin")
public class AdminUnitController {
    private final UnitRepository units;
    private final LeaseRepository leases;

    public record ActiveLeaseItem(Long id, String unitNumber, String floor, String tenantEmail, String tenantPhone, boolean active) {}

    public AdminUnitController(UnitRepository units, LeaseRepository leases) {
        this.units = units;
        this.leases = leases;
    }

    @GetMapping("/units")
    public List<Unit> listUnits() {
        return units.findAll().stream()
                .sorted(Comparator.comparing(Unit::getUnitNumber))
                .toList();
    }

    @PostMapping("/units")
    @ResponseStatus(HttpStatus.CREATED)
    public Unit addUnit(@RequestBody Map<String, Object> body) {
        String unitNumber = AuthController.normalizeUnit(String.valueOf(body.getOrDefault("unitNumber", "")));
        if (unitNumber.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unit number is required.");
        }
        BigDecimal monthlyRent = new BigDecimal(String.valueOf(body.getOrDefault("monthlyRent", "0")));
        Unit u = new Unit();
        u.setUnitNumber(unitNumber);
        u.setMonthlyRent(monthlyRent);
        u.setStatus("AVAILABLE");
        return units.save(u);
    }

    @DeleteMapping("/units/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUnit(@PathVariable Long id) {
        Unit u = units.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit not found"));
        boolean hasActiveLease = leases.findAll().stream()
                .anyMatch(l -> l.isActive() && l.getUnit() != null && Objects.equals(l.getUnit().getId(), u.getId()));
        if (hasActiveLease) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot remove unit with active lease.");
        }
        units.deleteById(id);
    }

    @GetMapping("/leases/active")
    public List<ActiveLeaseItem> listActiveLeases() {
        List<ActiveLeaseItem> result = new ArrayList<>();
        for (Lease l : leases.findAll()) {
            if (l.isActive() && l.getUnit() != null && l.getTenant() != null) {
                String unitNum = l.getUnit().getUnitNumber();
                String digits = unitNum == null ? "" : unitNum.replaceAll("[^0-9]", "");
                String floor = digits.isEmpty() ? "1" : digits.substring(0, 1);
                result.add(new ActiveLeaseItem(
                    l.getId(),
                    unitNum,
                    floor,
                    l.getTenant().getEmail(),
                    l.getTenant().getPhone(),
                    l.isActive()
                ));
            }
        }
        return result;
    }
}
