package dev.portfolio.cashback.service;

import dev.portfolio.cashback.dto.EntryResponse;
import dev.portfolio.cashback.dto.WalletResponse;
import dev.portfolio.cashback.exception.ResourceNotFoundException;
import dev.portfolio.cashback.repository.CashbackEntryRepository;
import dev.portfolio.cashback.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class WalletService {
    private final WalletRepository walletRepository;
    private final CashbackEntryRepository entryRepository;

    public WalletService(WalletRepository walletRepository, CashbackEntryRepository entryRepository) {
        this.walletRepository = walletRepository;
        this.entryRepository = entryRepository;
    }

    @Transactional(readOnly = true)
    public WalletResponse getBalance(UUID customerId) {
        var wallet = walletRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Carteira não encontrada."));
        return new WalletResponse(customerId, wallet.getAvailableBalance(), wallet.getTotalEarned(),
                "BRL-DEMO", "Saldo demonstrativo; não representa dinheiro ou crédito resgatável.");
    }

    @Transactional(readOnly = true)
    public List<EntryResponse> getEntries(UUID customerId) {
        if (walletRepository.findByCustomerId(customerId).isEmpty()) {
            throw new ResourceNotFoundException("Carteira não encontrada.");
        }
        return entryRepository.findTop100ByWalletCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(entry -> new EntryResponse(entry.getId(), entry.getOrderId(), entry.getEntryType(),
                        entry.getAmount(), entry.getDescription(), entry.getCreatedAt()))
                .toList();
    }
}
