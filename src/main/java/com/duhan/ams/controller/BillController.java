package com.duhan.ams.controller;

import com.duhan.ams.dto.BillResponse;
import com.duhan.ams.service.BillingFlagScheduler;
import com.duhan.ams.service.BillingService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bills")
public class BillController {
    private final BillingService billingService;
    private final BillingFlagScheduler billingFlagScheduler;

    public BillController(BillingService billingService, BillingFlagScheduler billingFlagScheduler) {
        this.billingService = billingService;
        this.billingFlagScheduler = billingFlagScheduler;
    }

    @GetMapping
    public List<BillResponse> getAllBills(Authentication auth) {
        return billingService.getAllBillsForAdmin(auth);
    }

    @GetMapping("/my")
    public List<BillResponse> getMyBills(Authentication auth) {
        return billingService.getMyBills(auth);
    }

    @PostMapping("/{id}/pay")
    public BillResponse payBill(@PathVariable Long id, Authentication auth) {
        return billingService.payBill(id, auth);
    }

    @PostMapping("/admin/flag-15th")
    public Map<String, Object> flag15thNow() {
        int updated = billingFlagScheduler.runFlagNow();
        return Map.of(
            "flaggedBills", updated,
            "cycleDate", LocalDate.now().withDayOfMonth(15).toString()
        );
    }
}
