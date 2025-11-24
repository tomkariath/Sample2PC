package org.example.coordinator;

import org.example.dto.TccRequest;
import org.springframework.stereotype.Service;
import lombok.AllArgsConstructor;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.UUID;

//The Transaction Manager
@Service
@AllArgsConstructor
class TransferCoordinator {

    private final RestTemplate restTemplate;

    // Endpoints for the Wallet Microservice
    private static final String WALLET_URL = "http://wallet-service/api/wallets";

    public void executeTransfer(String fromUser, String toUser, BigDecimal amount) {
        String txId = UUID.randomUUID().toString();

        // --- PHASE 1: TRY (The "Prepare" Vote) ---
        // "Can you reserve this money?"
        boolean sourceReserved = false;
        boolean targetReserved = false;

        try {
            // 1. Try Debit (Reserve funds from Source)
            restTemplate.postForEntity(WALLET_URL + "/prepare-debit",
                    new TccRequest(txId, fromUser, amount), Void.class);
            sourceReserved = true;

            // 2. Try Credit (Validate Target account exists & is active)
            restTemplate.postForEntity(WALLET_URL + "/prepare-credit",
                    new TccRequest(txId, toUser, amount), Void.class);
            targetReserved = true;

        } catch (Exception e) {
            // If ANY call fails (Vote = NO), we must Rollback
            System.out.println("Phase 1 Failed. Initiating Rollback...");
            rollback(txId, fromUser, toUser, sourceReserved, targetReserved);
            throw new RuntimeException("Transfer Failed during Prepare Phase");
        }

        // --- PHASE 2: CONFIRM (The "Commit" Action) ---
        // "Everyone voted Yes. Make it permanent."
        try {
            restTemplate.postForEntity(WALLET_URL + "/confirm", new TccRequest(txId, fromUser, amount), Void.class);
            restTemplate.postForEntity(WALLET_URL + "/confirm", new TccRequest(txId, toUser, amount), Void.class);
            System.out.println("Transaction Committed Successfully!");

        } catch (Exception e) {
            // We need a background retry mechanism to keep retrying 'confirm' until it succeeds.
            System.err.println("CRITICAL: Coordinator crashed during Commit! Manual reconciliation required.");
        }
    }

    private void rollback(String txId, String fromUser, String toUser, boolean sourceReserved, boolean targetReserved) {
        // --- PHASE 2 (Rollback): CANCEL ---
        if (sourceReserved) {
            restTemplate.postForEntity(WALLET_URL + "/cancel", new TccRequest(txId, fromUser, null), Void.class);
        }
        if (targetReserved) {
            restTemplate.postForEntity(WALLET_URL + "/cancel", new TccRequest(txId, toUser, null), Void.class);
        }
        System.out.println("Transaction Rolled Back.");
    }
}