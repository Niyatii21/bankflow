package com.bankflow.bankflow.service;

import com.bankflow.bankflow.entity.Customer;
import com.bankflow.bankflow.repository.CustomerRepository;
import com.bankflow.bankflow.security.CurrentCustomer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final CurrentCustomer currentCustomer;

    public CustomerService(CustomerRepository customerRepository, CurrentCustomer currentCustomer) {
        this.customerRepository = customerRepository;
        this.currentCustomer = currentCustomer;
    }

    @Transactional
    public Customer createCustomer(Customer customer) {
        normalize(customer);
        if (customerRepository.existsByEmail(customer.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this email already exists");
        }
        return customerRepository.save(customer);
    }

    public List<Customer> getAllCustomers() {
        if (currentCustomer.isSecurityEnabled()) {
            return List.of(currentCustomer.requireAuthenticatedCustomer());
        }
        return customerRepository.findAll();
    }

    public Customer getCustomerById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        currentCustomer.requireOwner(customer);
        return customer;
    }

    @Transactional
    public Customer updateCustomer(Long id, Customer updatedCustomer) {
        normalize(updatedCustomer);
        Customer existingCustomer = getCustomerById(id);
        customerRepository.findByEmail(updatedCustomer.getEmail()).ifPresent(customer -> {
            if (!customer.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer with this email already exists");
            }
        });
        existingCustomer.setFullName(updatedCustomer.getFullName());
        existingCustomer.setEmail(updatedCustomer.getEmail());
        existingCustomer.setPhone(updatedCustomer.getPhone());
        return customerRepository.save(existingCustomer);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = getCustomerById(id);
        customerRepository.delete(customer);
    }

    private void normalize(Customer customer) {
        customer.setFullName(customer.getFullName().strip());
        customer.setEmail(customer.getEmail().strip().toLowerCase(Locale.ROOT));
    }
}
