package com.duhan.ams.service;

import com.duhan.ams.model.Bill;
import com.duhan.ams.model.Lease;
import com.duhan.ams.repository.BillRepository;
import com.duhan.ams.repository.LeaseRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class BillingFlagScheduler {
    private final BillRepository billRepository;
    private final LeaseRepository leaseRepository;

    public BillingFlagScheduler(BillRepository billRepository, LeaseRepository leaseRepository) {
        this.billRepository = billRepository;
        this.leaseRepository = leaseRepository;
    }

    // Runs at 00:05 every 15th day of the month (Asia/Manila)
    @Scheduled(cron = "0 5 0 15 * *", zone = "Asia/Manila")
    public void flagMonthlyBillsOn15th() {
        runFlagNow();
    }

    public int runFlagNow() {
        LocalDate targetDue = LocalDate.now().withDayOfMonth(15);

        // I-group ang active leases ayon sa unit id para makuha ang eksaktong pax per unit
        List<Lease> activeLeases = leaseRepository.findAll().stream()
                .filter(Lease::isActive)
                .toList();

        Map<Long, List<Lease>> activeByUnitId = activeLeases.stream()
                .filter(l -> l.getUnit() != null && l.getUnit().getId() != null)
                .collect(Collectors.groupingBy(l -> l.getUnit().getId()));

        List<Bill> existingBills = billRepository.findAll();
        int count = 0;

        // 1. I-update ang existing UNPAID bills (amount + dueDate)
        for (Bill b : existingBills) {
            if ("UNPAID".equalsIgnoreCase(b.getStatus())) {
                Lease lease = b.getLease();
                if (lease != null && lease.getUnit() != null) {
                    Long unitId = lease.getUnit().getId();
                    String unitNumber = lease.getUnit().getUnitNumber();
                    List<Lease> unitLeases = activeByUnitId.getOrDefault(unitId, List.of(lease));
                    b.setAmount(computeBillAmount(unitNumber, unitLeases));
                }
                b.setDueDate(targetDue);
                billRepository.save(b);
                count++;
            }
        }

        // 2. Gumawa ng bagong UNPAID bill para sa active leases na wala pang bill sa targetDue
        for (Lease lease : activeLeases) {
            if (lease.getId() == null || lease.getUnit() == null) continue;
            boolean alreadyExists = existingBills.stream().anyMatch(b ->
                    b.getLease() != null
                            && Objects.equals(b.getLease().getId(), lease.getId())
                            && Objects.equals(b.getDueDate(), targetDue)
            );
            if (!alreadyExists) {
                Long unitId = lease.getUnit().getId();
                String unitNumber = lease.getUnit().getUnitNumber();
                List<Lease> unitLeases = activeByUnitId.getOrDefault(unitId, List.of(lease));

                Bill newBill = new Bill();
                newBill.setLease(lease);
                newBill.setAmount(computeBillAmount(unitNumber, unitLeases));
                newBill.setDueDate(targetDue);
                newBill.setStatus("UNPAID");
                billRepository.save(newBill);
                count++;
            }
        }

        return count;
    }

    public BigDecimal computeBillAmount(String unitNumber, List<Lease> activeUnitLeases) {
        int pax = Math.max(1, activeUnitLeases == null ? 1 : activeUnitLeases.size());
        String room = unitNumber == null ? "" : unitNumber.trim();

        // Studio units: 104–106, 204–206 (fixed ₱10,000)
        if (List.of("104", "105", "106", "204", "205", "206").contains(room)) {
            return BigDecimal.valueOf(10000).setScale(2, RoundingMode.HALF_UP);
        }

        // 2-Pax units: 304–306, 404–406 (1 tenant = full ₱15,000; 2 tenants = ₱7,500 each)
        if (List.of("304", "305", "306", "404", "405", "406").contains(room)) {
            BigDecimal total = BigDecimal.valueOf(15000);
            return pax == 1
                    ? total.setScale(2, RoundingMode.HALF_UP)
                    : total.divide(BigDecimal.valueOf(pax), 2, RoundingMode.HALF_UP);
        }

        // 4-Pax units: 101–103, 201–203, 301–303, 401–403 (₱12,000 ÷ active pax)
        BigDecimal total = BigDecimal.valueOf(12000);
        return total.divide(BigDecimal.valueOf(pax), 2, RoundingMode.HALF_UP);
    }
}
