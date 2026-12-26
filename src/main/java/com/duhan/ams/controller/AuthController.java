package com.duhan.ams.controller;

import com.duhan.ams.model.Lease;
import com.duhan.ams.model.Unit;
import com.duhan.ams.model.User;
import com.duhan.ams.repository.LeaseRepository;
import com.duhan.ams.repository.UnitRepository;
import com.duhan.ams.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;

@RestController
public class AuthController {
    private static final Set<String> VALID_UNITS = Set.of(
            "101","102","103","104","105","106",
            "201","202","203","204","205","206",
            "301","302","303","304","305","306",
            "401","402","403","404","405","406"
    );

    private final UserRepository users;
    private final UnitRepository units;
    private final LeaseRepository leases;
    private final PasswordEncoder encoder;

    public AuthController(UserRepository users,
                          UnitRepository units,
                          LeaseRepository leases,
                          PasswordEncoder encoder) {
        this.users = users;
        this.units = units;
        this.leases = leases;
        this.encoder = encoder;
    }

    @GetMapping("/api/me")
    public Map<String, Object> me(Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        User u = users.findByEmailIgnoreCase(auth.getName()).orElse(null);
        boolean hasUnit = isAdmin || (u != null && u.getRequestedUnit() != null && !u.getRequestedUnit().isBlank());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("email", auth.getName());
        res.put("fullName", u != null && u.getFullName() != null ? u.getFullName() : auth.getName());
        res.put("isAdmin", isAdmin);
        res.put("hasUnit", hasUnit);
        res.put("unitNumber", u != null ? u.getRequestedUnit() : null);
        res.put("floor", u != null ? u.getRequestedFloor() : null);
        return res;
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@RequestBody Map<String, Object> body) {
        String email = String.valueOf(body.getOrDefault("email", "")).trim().toLowerCase();
        String password = String.valueOf(body.getOrDefault("password", ""));
        String fullName = String.valueOf(body.getOrDefault("fullName", "")).trim();
        String phone = String.valueOf(body.getOrDefault("phone", "")).trim();

        if (fullName.isBlank() || phone.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter your full name and mobile number.");
        }
        if (!email.endsWith("@roomora.ph") || email.indexOf('@') <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must follow <surname>@roomora.ph");
        }
        if (password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters.");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists.");
        }

        User u = new User();
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPhone(phone);
        u.setOccupantsCount(1);
        u.setPasswordHash(encoder.encode(password));
        u.setRole("TENANT");
        u.setAccountStatus("PENDING_APPROVAL");
        users.save(u);

        return Map.of("status", "PENDING_APPROVAL", "email", email);
    }

    @GetMapping("/api/admin/users/pending")
    public List<Map<String, Object>> listPendingUsers() {
        return users.findAll().stream()
                .filter(u -> "TENANT".equalsIgnoreCase(u.getRole()))
                .filter(u -> "PENDING_APPROVAL".equalsIgnoreCase(u.getAccountStatus()))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("phone", u.getPhone());
                    return m;
                })
                .toList();
    }

    @PatchMapping("/api/admin/users/{id}/decide")
    public Map<String, Object> decideUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        User tenant = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String decision = String.valueOf(body.getOrDefault("decision", "")).trim().toUpperCase();
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use APPROVED or REJECTED.");
        }

        tenant.setAccountStatus(decision);
        users.save(tenant);
        return Map.of("status", decision, "email", tenant.getEmail());
    }

    @GetMapping("/api/units/catalog")
    public List<Map<String,Object>> unitCatalog() {
        List<Lease> activeLeases = leases.findAll().stream().filter(Lease::isActive).toList();
        return units.findAll().stream()
                .sorted(Comparator.comparing(Unit::getUnitNumber))
                .map(u -> {
                    String num = normalizeUnit(u.getUnitNumber());
                    int maxSlots = capacityFor(num);
                    long activeCount = activeLeases.stream()
                            .filter(l -> l.getUnit() != null && Objects.equals(l.getUnit().getId(), u.getId()))
                            .count();
                    int remaining = Math.max(0, maxSlots - (int) activeCount);
                    String roomType = roomTypeFor(num);

                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("unitNumber", num);
                    m.put("floor", extractFloor(num));
                    m.put("roomType", roomType);
                    m.put("maxSlots", maxSlots);
                    m.put("occupiedSlots", (int) activeCount);
                    m.put("remainingSlots", remaining);
                    m.put("monthlyRent", u.getMonthlyRent());
                    m.put("status", remaining > 0 ? "AVAILABLE" : "OCCUPIED");
                    return m;
                })
                .toList();
    }

    @PostMapping("/api/tenant/select-unit")
    @Transactional
    public Map<String, Object> selectUnit(Authentication auth, @RequestBody Map<String, Object> body) {
        User tenant = users.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tenant not found"));

        if (!"APPROVED".equalsIgnoreCase(tenant.getAccountStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account not yet approved.");
        }
        if (tenant.getRequestedUnit() != null && !tenant.getRequestedUnit().isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have Unit " + tenant.getRequestedUnit());
        }
        if (body.get("unitId") == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a unit first.");
        }

        Long unitId = Long.valueOf(String.valueOf(body.get("unitId")));
        String startStr = String.valueOf(body.getOrDefault("startDate", LocalDate.now().toString())).trim();
        LocalDate startDate = startStr.isBlank() ? LocalDate.now() : LocalDate.parse(startStr);

        Unit unit = units.findById(unitId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit not found"));
        String num = normalizeUnit(unit.getUnitNumber());
        if (!VALID_UNITS.contains(num)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid unit floor/number.");
        }

        int maxSlots = capacityFor(num);
        long activeCount = leases.findAll().stream()
                .filter(l -> l.isActive() && l.getUnit() != null && Objects.equals(l.getUnit().getId(), unit.getId()))
                .count();
        if (activeCount >= maxSlots) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unit " + num + " has no remaining slots.");
        }

        String floor = extractFloor(num);
        String baseUser = tenant.getEmail().contains("@")
                ? tenant.getEmail().substring(0, tenant.getEmail().indexOf('@')).toLowerCase()
                : "tenant";
        String newEmail = "f" + floor + "-u" + num + "." + baseUser + "@roomora.ph";
        if (!newEmail.equalsIgnoreCase(tenant.getEmail()) && users.existsByEmailIgnoreCase(newEmail)) {
            newEmail = "f" + floor + "-u" + num + "." + baseUser + tenant.getId() + "@roomora.ph";
        }

        tenant.setEmail(newEmail);
        tenant.setRequestedFloor(floor);
        tenant.setRequestedUnit(num);
        tenant.setOccupantsCount(1);
        users.save(tenant);

        Lease lease = new Lease();
        lease.setTenant(tenant);
        lease.setUnit(unit);
        lease.setStartDate(startDate);
        lease.setActive(true);
        lease.setOccupantsCount(1);
        leases.save(lease);

        long newActive = activeCount + 1;
        unit.setStatus(newActive >= maxSlots ? "OCCUPIED" : "AVAILABLE");
        units.save(unit);

        // Walang auto-initial bill dito: Admin ang magfa-flag ng monthly bills.
        return Map.of(
                "newEmail", newEmail,
                "floor", floor,
                "unitNumber", num,
                "remainingSlots", Math.max(0, maxSlots - (int) newActive),
                "monthlyRent", unit.getMonthlyRent()
        );
    }

    public static String normalizeUnit(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("[^0-9]", "");
    }

    public static String extractFloor(String num) {
        return (num != null && !num.isEmpty()) ? String.valueOf(num.charAt(0)) : "1";
    }

    public static int capacityFor(String num) {
        if (num == null || num.length() < 3) return 1;
        int room = Integer.parseInt(num.substring(1));
        int floor = num.charAt(0) - '0';
        if (room >= 1 && room <= 3) return 4;
        if (room >= 4 && room <= 6 && (floor == 3 || floor == 4)) return 2;
        return 1;
    }

    public static String roomTypeFor(String num) {
        int cap = capacityFor(num);
        if (cap == 4) return "4-Pax Sharing";
        if (cap == 2) return "2-Bedroom";
        return "Studio Type";
    }
}
