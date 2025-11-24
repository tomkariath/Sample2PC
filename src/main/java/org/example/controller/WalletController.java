package org.example.controller;

import lombok.AllArgsConstructor;
import org.example.dto.TccRequest;
import org.example.service.WalletService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallets")
@AllArgsConstructor
class WalletController {

    private final WalletService walletService;

    // 1. PREPARE (TRY)
    @PostMapping("/prepare-debit")
    public void prepareDebit(@RequestBody TccRequest request) {
        walletService.reserveFunds(request.getUserId(), request.getAmount(), request.getTxId());
    }

    @PostMapping("/prepare-credit")
    public void prepareCredit(@RequestBody TccRequest request) {
        // Just checking if account exists and is valid
        walletService.validateAccount(request.getUserId(), request.getTxId());
    }

    // 2. COMMIT (CONFIRM)
    @PostMapping("/confirm")
    public void confirm(@RequestBody TccRequest request) {
        walletService.finalizeTransaction(request.getTxId());
    }

    // 3. ROLLBACK (CANCEL)
    @PostMapping("/cancel")
    public void cancel(@RequestBody TccRequest request) {
        walletService.cancelReservation(request.getTxId());
    }
}