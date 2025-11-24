package org.example.service;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WalletService {

    // Simulating DB
    private final Map<String, BigDecimal> balances = new ConcurrentHashMap<>();
    // Simulating "Pending/Reserved" Transactions table
    private final Map<String, Reservation> reservations = new ConcurrentHashMap<>();

    public WalletService() {
        balances.put("Alice", new BigDecimal("1000"));
        balances.put("Bob", new BigDecimal("500"));
    }

    @Transactional
    public void reserveFunds(String userId, BigDecimal amount, String txId) {
        BigDecimal currentBalance = balances.get(userId);

        // CHECK: Do they have enough money?
        if (currentBalance.compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient Funds - Vote NO");
        }

        // LOCK: Move funds to "Reserved" state (Soft Lock)
        balances.put(userId, currentBalance.subtract(amount));
        reservations.put(txId, new Reservation(userId, amount, "DEBIT"));

        System.out.println("Reserved " + amount + " for " + userId);
    }

    @Transactional
    public void validateAccount(String userId, String txId) {
        if (!balances.containsKey(userId)) throw new RuntimeException("User not found");
        // Create a placeholder reservation for the credit side
        reservations.put(txId, new Reservation(userId, BigDecimal.ZERO, "CREDIT"));
    }

    @Transactional
    public void finalizeTransaction(String txId) {
        Reservation res = reservations.get(txId);
        if (res == null) return; // Already processed (Idempotency)

        if ("CREDIT".equals(res.getType())) {
            // Apply the credit now
        }

        // Remove the reservation (Commit complete)
        reservations.remove(txId);
        System.out.println("Committed transaction " + txId);
    }

    @Transactional
    public void cancelReservation(String txId) {
        Reservation res = reservations.get(txId);
        if (res == null) return;

        if ("DEBIT".equals(res.getType())) {
            // REFUND: Move money back from Reserved to Main Balance
            balances.computeIfPresent(res.getUserId(), (k, current) -> current.add(res.getAmount()));
        }

        reservations.remove(txId);
        System.out.println("Rolled back transaction " + txId);
    }
}


@Data
@AllArgsConstructor
class Reservation {
    private String userId;
    private BigDecimal amount;
    private String type; // DEBIT or CREDIT
}
