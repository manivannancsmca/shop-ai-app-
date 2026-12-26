package com.shop.notification.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What happens when a customer deletes the account. */
@Service
public class CustomerDataService {

    private final EmailRepository emailRepository;
    private final NotificationRepository notificationRepository;
    private final SupportRequestRepository supportRequestRepository;

    public CustomerDataService(EmailRepository emailRepository, NotificationRepository notificationRepository,
                               SupportRequestRepository supportRequestRepository) {
        this.emailRepository = emailRepository;
        this.notificationRepository = notificationRepository;
        this.supportRequestRepository = supportRequestRepository;
    }

    /** Also deletes emails that wait. We do not know the email address any more, so we could not send them. */
    @Transactional
    public void deletePersonalData(String customerId) {
        emailRepository.deleteByCustomer(customerId);
        notificationRepository.deleteByCustomer(customerId);
        supportRequestRepository.deleteByCustomer(customerId);
    }
}
