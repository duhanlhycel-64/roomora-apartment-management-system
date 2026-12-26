package com.duhan.ams.service;

import com.duhan.ams.dto.BillResponse;
import com.duhan.ams.model.Bill;
import com.duhan.ams.repository.BillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BillingService {
    private final BillRepository billRepository;

    public BillingService(BillRepository billRepository) {
        this.billRepository = billRepository;
    }

    public List<BillResponse> getAllBillsForAdmin(Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        return billRepository.findAll().stream()
                .sorted(Comparator.comparing(Bill::getDueDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Bill::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toResponse)
                .toList();
    }

    public List<BillResponse> getMyBills(Authentication auth) {
        return billRepository.findByLease_Tenant_EmailIgnoreCaseOrderByDueDateDesc(auth.getName())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BillResponse payBill(Long billId, Authentication auth) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bill not found"));

        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        String ownerEmail = bill.getLease().getTenant().getEmail();

        if (!isAdmin && !ownerEmail.equalsIgnoreCase(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot pay another tenant's bill");
        }
        if ("PAID".equalsIgnoreCase(bill.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bill is already paid");
        }

        bill.setStatus("PAID");
        return toResponse(billRepository.save(bill));
    }

    private BillResponse toResponse(Bill b) {
        var lease = b.getLease();
        return new BillResponse(
                b.getId(),
                lease.getId(),
                lease.getUnit().getUnitNumber(),
                lease.getTenant().getEmail(),
                b.getAmount(),
                b.getDueDate(),
                b.getStatus()
        );
    }
}
