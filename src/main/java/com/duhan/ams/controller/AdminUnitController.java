package com.duhan.ams.controller;

import com.duhan.ams.model.Unit;
import com.duhan.ams.repository.LeaseRepository;
import com.duhan.ams.repository.UnitRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/admin/units")
public class AdminUnitController {
    private final UnitRepository units;
    private final LeaseRepository leases;

    public AdminUnitController(UnitRepository units, LeaseRepository leases) {
        this.units = units;
        this.leases = leases;
    }

    @GetMapping
    public List<Unit> listUnits() {
        return units.findAll().stream()
                .sorted(Comparator.comparing(Unit::getUnitNumber))
                .toList();
    }

    @PostMapping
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

    @DeleteMapping("/{id}")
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
}
