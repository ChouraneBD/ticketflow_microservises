package com.ticketflow.customerservice.service;

import com.ticketflow.customerservice.dto.CustomerRequest;
import com.ticketflow.customerservice.dto.UpdatePreferencesRequest;
import com.ticketflow.customerservice.dto.UpdateProfileRequest;
import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.entities.CustomerStatus;
import com.ticketflow.customerservice.exceptions.AccountClosedException;
import com.ticketflow.customerservice.exceptions.CustomerNotFoundException;
import com.ticketflow.customerservice.exceptions.DuplicateEmailException;
import com.ticketflow.customerservice.repos.CustomerRepo;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional
public class CustomerService {

    private final CustomerRepo repo;

    public CustomerService(CustomerRepo repo) {
        this.repo = repo;
    }

    public Customer create(CustomerRequest request) {
        String email = normalize(request.email());
        if (repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        return repo.save(new Customer(
                request.firstName(), request.lastName(), email, request.phone()));
    }

    @Transactional(readOnly = true)
    public Customer get(Long id) {
        return repo.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {
        return repo.findAll();
    }

    public Customer update(Long id, CustomerRequest request) {
        Customer customer = get(id);
        String email = normalize(request.email());
        if (!customer.getEmail().equals(email) && repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        customer.update(request.firstName(), request.lastName(), email, request.phone());
        return customer;
    }

    public void delete(Long id) {
        repo.delete(get(id));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    public Customer getOrProvisionProfile(String sub, String email, String firstName, String lastName) {
        Customer customer = repo.findByKeycloakSub(sub).orElseGet(() -> {
            String normalizedEmail = normalize(email != null ? email : sub + "@ticketflow.local");
            return repo.findByEmail(normalizedEmail)
                    .map(existing -> {
                        if (existing.getKeycloakSub() != null && !sub.equals(existing.getKeycloakSub())) {
                            throw new DuplicateEmailException(normalizedEmail);
                        }
                        existing.linkKeycloakSub(sub);
                        return existing;
                    })
                    .orElseGet(() -> repo.save(Customer.fromOidc(sub, firstName, lastName, normalizedEmail)));
        });
        ensureActive(customer);
        return customer;
    }

    public Customer updateMyProfile(String sub, UpdateProfileRequest request) {
        Customer customer = getActiveBySub(sub);
        customer.patchProfile(request.firstName(), request.lastName(), request.phone());
        return customer;
    }

    public Customer updateMyPreferences(String sub, UpdatePreferencesRequest request) {
        Customer customer = getActiveBySub(sub);
        customer.updatePreferences(request.emailEnabled(), request.telegramEnabled(), request.marketingOptOut());
        return customer;
    }

    public void closeMyAccount(String sub) {
        Customer customer = getActiveBySub(sub);
        customer.closeAndAnonymize();
    }

    private Customer getActiveBySub(String sub) {
        Customer customer = repo.findByKeycloakSub(sub)
                .orElseThrow(() -> new CustomerNotFoundException(0L));
        ensureActive(customer);
        return customer;
    }

    private void ensureActive(Customer customer) {
        if (customer.getStatus() == CustomerStatus.CLOSED) {
            throw new AccountClosedException();
        }
    }
}
