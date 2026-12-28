package dev.portfolio.cashback.controller;

import dev.portfolio.cashback.dto.EntryResponse;
import dev.portfolio.cashback.dto.WalletResponse;
import dev.portfolio.cashback.service.WalletService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers/{customerId}/cashback")
public class WalletController {
    private final WalletService walletService;
    public WalletController(WalletService walletService) { this.walletService = walletService; }

    @GetMapping
    public WalletResponse balance(@PathVariable UUID customerId) {
        return walletService.getBalance(customerId);
    }

    @GetMapping("/transactions")
    public List<EntryResponse> transactions(@PathVariable UUID customerId) {
        return walletService.getEntries(customerId);
    }
}
