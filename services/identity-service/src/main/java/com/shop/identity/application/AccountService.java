package com.shop.identity.application;

import com.shop.identity.domain.BusinessRuleException;
import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What customers can do with their own account: see it, change the name or the password, and delete it. */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailChangeTokenRepository emailChangeTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrderClient orderClient;
    private final CustomerEventService customerEventService;
    private final AuthService authService;

    public AccountService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                          PasswordResetTokenRepository passwordResetTokenRepository,
                          EmailChangeTokenRepository emailChangeTokenRepository, PasswordEncoder passwordEncoder,
                          OrderClient orderClient, CustomerEventService customerEventService,
                          AuthService authService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailChangeTokenRepository = emailChangeTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.orderClient = orderClient;
        this.customerEventService = customerEventService;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public User get(String customerId) {
        return findCustomer(customerId);
    }

    /** Old orders keep the old name, because it was on the parcel. */
    @Transactional
    public User changeName(String customerId, String fullName) {
        User customer = findCustomer(customerId);
        customer.changeName(fullName.trim());
        customerEventService.customerChanged(customerId);
        return customer;
    }

    /** Ends all logins, and gives this browser a new one. So the customer stays signed in here, but not a thief. */
    @Transactional
    public LoginResult changePassword(String customerId, String currentPassword, String newPassword) {
        User customer = findCustomer(customerId);
        checkPassword(customer, currentPassword);
        if (currentPassword.equals(newPassword)) {
            throw new BusinessRuleException("SAME_PASSWORD", "Please choose a password that is not the old one.");
        }
        authService.changePassword(customer, newPassword);
        passwordResetTokenRepository.deleteByUser(customer); // an old link in an email must not work any more
        return authService.startSession(customer);
    }

    /**
     * Deletes everything that we know here. The other services delete their part when they get the event.
     * We ask for the password again, because somebody else could sit at the open page.
     * @return the deleted customer, for the last email
     */
    @Transactional
    public User delete(String customerId, String password) {
        User customer = findCustomer(customerId);
        checkPassword(customer, password);
        if (orderClient.countUnfinished(customerId) > 0) {
            throw new BusinessRuleException("ORDERS_NOT_FINISHED",
                    "You have an order or a return that is not finished. Please wait until it is finished, or cancel the order.");
        }
        refreshTokenRepository.deleteByUser(customer);
        passwordResetTokenRepository.deleteByUser(customer);
        emailChangeTokenRepository.deleteByUser(customer);
        userRepository.delete(customer);
        customerEventService.customerDeleted(customerId);
        log.info("Customer {} deleted the account", customerId);
        return customer;
    }

    /** The access token of a blocked customer still works for some minutes. It must not change anything here. */
    User findCustomer(String customerId) {
        User customer = userRepository.findByIdAndRole(customerId, Role.CUSTOMER)
                .orElseThrow(() -> new NotFoundException("This account does not exist any more."));
        if (customer.isBlocked()) {
            throw new AccountBlockedException();
        }
        return customer;
    }

    void checkPassword(User customer, String password) {
        if (!passwordEncoder.matches(password, customer.getPasswordHash())) {
            // Not 401. The website would think that the login has expired
            throw new BusinessRuleException("WRONG_PASSWORD", "The password is wrong.");
        }
    }
}
