package com.duhan.ams.controller;

import com.duhan.ams.model.Announcement;
import com.duhan.ams.model.Bill;
import com.duhan.ams.model.Complaint;
import com.duhan.ams.model.Lease;
import com.duhan.ams.model.LeaveRequest;
import com.duhan.ams.model.Unit;
import com.duhan.ams.repository.AnnouncementRepository;
import com.duhan.ams.repository.BillRepository;
import com.duhan.ams.repository.ComplaintRepository;
import com.duhan.ams.repository.LeaseRepository;
import com.duhan.ams.repository.LeaveRequestRepository;
import com.duhan.ams.repository.UnitRepository;
import com.duhan.ams.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api")
public class EngagementController {
    private final AnnouncementRepository announcements;
    private final ComplaintRepository complaints;
    private final LeaveRequestRepository leaveRequests;
    private final UserRepository users;
    private final LeaseRepository leases;
    private final UnitRepository units;
    private final BillRepository bills;

    public EngagementController(AnnouncementRepository announcements,
                                ComplaintRepository complaints,
                                LeaveRequestRepository leaveRequests,
                                UserRepository users,
                                LeaseRepository leases,
                                UnitRepository units,
                                BillRepository bills) {
        this.announcements = announcements;
        this.complaints = complaints;
        this.leaveRequests = leaveRequests;
        this.users = users;
        this.leases = leases;
        this.units = units;
        this.bills = bills;
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @GetMapping("/announcements")
    public List<Announcement> listAnnouncements(@RequestParam(required = false) String category, Authentication auth) {
        List<Announcement> all = announcements.findAllByOrderByCreatedAtDesc();

        if (!isAdmin(auth)) {
            String myUnitNumber = leases.findAll().stream()
                    .filter(l -> l.isActive()
                            && l.getTenant() != null
                            && auth.getName().equalsIgnoreCase(l.getTenant().getEmail())
                            && l.getUnit() != null)
                    .map(l -> l.getUnit().getUnitNumber())
                    .findFirst()
                    .orElse(null);

            all = all.stream()
                    .filter(a -> {
                        if ("GENERAL".equalsIgnoreCase(a.getCategory())) return true;
                        if ("ROOM_NOTICE".equalsIgnoreCase(a.getCategory())) {
                            return myUnitNumber != null
                                    && a.getTargetUnit() != null
                                    && myUnitNumber.equalsIgnoreCase(a.getTargetUnit().trim());
                        }
                        return false;
                    })
                    .toList();
        }

        if (category == null || category.isBlank() || category.equalsIgnoreCase("ALL")) return all;
        return all.stream().filter(a -> a.getCategory().equalsIgnoreCase(category)).toList();
    }

    @PostMapping("/admin/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    public Announcement createAnnouncement(@RequestBody Map<String, String> body, Authentication auth) {
        String desc = body.getOrDefault("description", "").trim();
        if (desc.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description required");

        String category = body.getOrDefault("category", "GENERAL").trim().toUpperCase();
        if (!category.equals("GENERAL") && !category.equals("ROOM_NOTICE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category must be GENERAL or ROOM_NOTICE");
        }

        Announcement a = new Announcement();
        a.setDescription(desc);
        a.setCategory(category);
        a.setPostedBy(auth.getName());

        if ("ROOM_NOTICE".equals(category)) {
            String targetUnit = body.getOrDefault("targetUnit", "").trim();
            if (targetUnit.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select an occupied unit for Room Notice");
            }
            boolean hasActiveTenant = leases.findAll().stream()
                    .anyMatch(l -> l.isActive()
                            && l.getUnit() != null
                            && targetUnit.equalsIgnoreCase(l.getUnit().getUnitNumber()));
            if (!hasActiveTenant) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unit " + targetUnit + " has no active tenants");
            }
            a.setTargetUnit(targetUnit);
        } else {
            a.setTargetUnit(null);
        }

        return announcements.save(a);
    }

    @DeleteMapping("/admin/announcements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnnouncement(@PathVariable Long id) {
        if (!announcements.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found");
        announcements.deleteById(id);
    }

    @GetMapping("/complaints")
    public List<Complaint> listComplaints(Authentication auth) {
        return isAdmin(auth)
                ? complaints.findAllByOrderByCreatedAtDesc()
                : complaints.findByTenantEmailOrderByCreatedAtDesc(auth.getName());
    }

    @PostMapping("/complaints")
    @ResponseStatus(HttpStatus.CREATED)
    public Complaint createComplaint(@RequestBody Map<String, String> body, Authentication auth) {
        String subject = body.getOrDefault("subject", "").trim();
        String title = body.getOrDefault("title", subject).trim();
        String desc = body.getOrDefault("description", "").trim();
        if (title.isEmpty() || desc.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject and description required");
        }
        Complaint c = new Complaint();
        c.setTenantEmail(auth.getName());
        c.setTitle(title);
        c.setDescription(desc);
        c.setStatus("OPEN");
        return complaints.save(c);
    }

    @PatchMapping("/admin/complaints/{id}/resolve")
    public Complaint resolveComplaint(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Complaint c = complaints.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        c.setStatus("RESOLVED");
        String note = body.getOrDefault("adminNote", "Resolved by admin").trim();
        c.setAdminNote(note.isEmpty() ? "Resolved by admin" : note);
        return complaints.save(c);
    }

    @GetMapping("/leave-requests")
    public List<LeaveRequest> listLeaveRequests(Authentication auth) {
        return isAdmin(auth)
                ? leaveRequests.findAllByOrderByIdDesc()
                : leaveRequests.findByTenantEmailOrderByIdDesc(auth.getName());
    }

    @PostMapping("/leave-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveRequest createLeaveRequest(@RequestBody Map<String, String> body, Authentication auth) {
        String subject = body.getOrDefault("subject", "").trim();
        String dateStr = body.getOrDefault("targetLeaveDate", "").trim();
        String reason = body.getOrDefault("reason", "").trim();
        if (dateStr.isEmpty() || reason.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date and message required");
        }
        LeaveRequest lr = new LeaveRequest();
        lr.setTenantEmail(auth.getName());
        lr.setTargetLeaveDate(LocalDate.parse(dateStr));
        lr.setReason(subject.isEmpty() ? reason : "[" + subject + "] " + reason);
        return leaveRequests.save(lr);
    }

    @PatchMapping("/admin/leave-requests/{id}")
    @Transactional
    public LeaveRequest reviewLeaveRequest(@PathVariable Long id, @RequestBody Map<String, String> body) {
        LeaveRequest lr = leaveRequests.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        String decision = body.getOrDefault("status", "").trim().toUpperCase();
        if (!decision.equals("APPROVED") && !decision.equals("DISAPPROVED")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status");
        }
        lr.setStatus(decision);
        LeaveRequest saved = leaveRequests.save(lr);

        if ("APPROVED".equals(decision)) {
            users.findByEmailIgnoreCase(lr.getTenantEmail()).ifPresent(tenant -> {
                List<Lease> tenantLeases = leases.findAll().stream()
                        .filter(l -> l.getTenant() != null && Objects.equals(l.getTenant().getId(), tenant.getId()))
                        .toList();

                for (Lease lease : tenantLeases) {
                    List<Bill> leaseBills = bills.findAll().stream()
                            .filter(b -> b.getLease() != null && Objects.equals(b.getLease().getId(), lease.getId()))
                            .toList();
                    bills.deleteAll(leaseBills);

                    lease.setActive(false);
                    Unit unit = lease.getUnit();
                    if (unit != null) {
                        unit.setStatus("AVAILABLE");
                        units.save(unit);
                    }
                    leases.delete(lease);
                }

                List<Complaint> tenantComplaints = complaints.findByTenantEmailOrderByCreatedAtDesc(tenant.getEmail());
                complaints.deleteAll(tenantComplaints);

                users.delete(tenant);
            });
        }
        return saved;
    }
}
