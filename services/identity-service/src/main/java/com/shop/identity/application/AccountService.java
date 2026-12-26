package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A customer deletes the own account. */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrderClient orderClient;
    private final CustomerEventService customerEventService;

    public AccountService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                          PasswordResetTokenRepository passwordResetTokenRepository, PasswordEncoder passwordEncoder,
                          OrderClient orderClient, CustomerEventService customerEventService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.orderClient = orderClient;
        this.customerEventService = customerEventService;
    }

    /**
     * Deletes everything that we know here. The other services delete their part when they get the event.
     * We ask for the password again, because somebody else could sit at the open page.
     */
    @Transactional
    public void delete(String customerId, String password) {
        User customer = userRepository.findByIdAndRole(customerId, Role.CUSTOMER)
                .orElseThrow(() -> new NotFoundException("This account does not exist any more."));
        if (!passwordEncoder.matches(password, customer.getPasswordHash())) {
            // Not 401. The website would think that the login has expired
            throw new BusinessRuleException("WRONG_PASSWORD", "The password is wrong.");
        }
        // Otherwise a blocked customer could delete the account and register again
        if (customer.isBlocked()) {
            throw new AccountBlockedException();
        }
        if (orderClient.countUnfinished(customerId) > 0) {
            throw new BusinessRuleException("ORDERS_NOT_FINISHED",
                    "You have an order or a return that is not finished. Please wait until it is finished, or cancel the order.");
        }
        refreshTokenRepository.deleteByUser(customer);
        passwordResetTokenRepository.deleteByUser(customer);
        userRepository.delete(customer);
        customerEventService.customerDeleted(customerId);
        log.info("Customer {} deleted the account", customerId);
    }
}
