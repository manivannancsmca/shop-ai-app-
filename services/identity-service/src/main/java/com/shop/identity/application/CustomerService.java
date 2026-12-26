package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What an admin can do with customers: find, block and unblock them. Admins are not in this list. */
@Service
public class CustomerService {

    private static final Logger log = LoggerFactory.getLogger(CustomerService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public CustomerService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    /** Usually the newest account comes first. For the text, see CustomerFilter. */
    public Page<User> search(String text, boolean onlyBlocked, ListOptions options, int page, int size) {
        Sort newestFirst = Sort.by("createdAt").descending().and(Sort.by("id"));
        Sort sort = options.toSort(newestFirst, "id", "fullName", "email", "createdAt");
        return userRepository.findAll(CustomerFilter.of(text, onlyBlocked).and(options.onTheseDays("createdAt")),
                PageRequest.of(page, size, sort));
    }

    public User getCustomer(String id) {
        return userRepository.findByIdAndRole(id, Role.CUSTOMER)
                .orElseThrow(() -> new NotFoundException("There is no customer with this number."));
    }

    /**
     * Also ends every login of the customer. The access token of an open page still works until it
     * expires, at most 15 minutes, because the other services do not ask us about each call.
     */
    @Transactional
    public User block(String id, long version, String reason, String adminId) {
        User customer = getCustomer(id, version);
        customer.block(reason);
        userRepository.flush(); // save now, because the delete below does not wait for other changes
        refreshTokenRepository.deleteByUser(customer);
        log.info("Admin {} blocked customer {}", adminId, id);
        return customer;
    }

    @Transactional
    public User unblock(String id, long version, String adminId) {
        User customer = getCustomer(id, version);
        customer.unblock();
        userRepository.flush(); // so the answer has the new version
        log.info("Admin {} unblocked customer {}", adminId, id);
        return customer;
    }

    /** The version must be the one that the admin has seen. Otherwise somebody else was faster. */
    private User getCustomer(String id, long version) {
        User customer = getCustomer(id);
        if (customer.getVersion() != version) {
            throw new BusinessRuleException("STALE_VERSION", "This customer was just changed. Please read it again.");
        }
        return customer;
    }
}
