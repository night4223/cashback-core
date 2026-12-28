package dev.portfolio.cashback.service;

import dev.portfolio.cashback.domain.CashbackWallet;
import dev.portfolio.cashback.domain.Customer;
import dev.portfolio.cashback.dto.CreateCustomerRequest;
import dev.portfolio.cashback.dto.CustomerResponse;
import dev.portfolio.cashback.exception.BusinessRuleException;
import dev.portfolio.cashback.exception.ResourceNotFoundException;
import dev.portfolio.cashback.repository.CustomerRepository;
import dev.portfolio.cashback.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final WalletRepository walletRepository;

    public CustomerService(CustomerRepository customerRepository, WalletRepository walletRepository) {
        this.customerRepository = customerRepository;
        this.walletRepository = walletRepository;
    }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (customerRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("Já existe um cliente com este e-mail.");
        }
        Customer customer = customerRepository.save(new Customer(request.fullName().trim(), normalizedEmail));
        walletRepository.save(new CashbackWallet(customer));
        return toResponse(customer);
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(UUID customerId) {
        return customerRepository.findById(customerId).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getFullName(), customer.getEmail(), customer.getCreatedAt());
    }
}
