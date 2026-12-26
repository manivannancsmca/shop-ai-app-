package com.shop.notification.application;

import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.Email;
import com.shop.notification.domain.Notification;
import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Questions from customers to our team, and the answers. */
@Service
public class SupportService {

    private static final Logger log = LoggerFactory.getLogger(SupportService.class);

    /** So one customer cannot fill the list of our team. */
    private static final int MAX_OPEN = 5;

    private final SupportRequestRepository supportRequestRepository;
    private final NotificationRepository notificationRepository;
    private final EmailRepository emailRepository;
    private final Duration keepAnswered;

    public SupportService(SupportRequestRepository supportRequestRepository,
                          NotificationRepository notificationRepository, EmailRepository emailRepository,
                          @Value("${support.keep-answered}") Duration keepAnswered) {
        this.supportRequestRepository = supportRequestRepository;
        this.notificationRepository = notificationRepository;
        this.emailRepository = emailRepository;
        this.keepAnswered = keepAnswered;
    }

    @Transactional
    public SupportRequest create(String customerId, String text, String kadaiAnswer) {
        if (supportRequestRepository.countByCustomerIdAndStatus(customerId, SupportStatus.OPEN) >= MAX_OPEN) {
            throw new BusinessRuleException("TOO_MANY_OPEN_QUESTIONS",
                    "You already have " + MAX_OPEN + " open questions. Please wait for our answer.");
        }
        return supportRequestRepository.save(new SupportRequest(customerId, text.strip(), kadaiAnswer));
    }

    @Transactional(readOnly = true)
    public Page<SupportRequest> listOwn(String customerId, int page, int size) {
        return supportRequestRepository.findByCustomerId(customerId,
                PageRequest.of(page, size, Sort.by("id").descending()));
    }

    /** status is null for all. Open questions start with the oldest, because this customer waits the longest. */
    @Transactional(readOnly = true)
    public Page<SupportRequest> listAll(String text, SupportStatus status, ListOptions options, int page, int size) {
        Sort usual = switch (status) {
            case null -> Sort.by("id").descending();
            case OPEN -> Sort.by("id");
            case ANSWERED -> Sort.by("answeredAt").descending();
        };
        Sort sort = options.toSort(usual, "id", "id", "createdAt", "status");
        return supportRequestRepository.findAll(
                AdminFilter.questions(text, status).and(options.onTheseDays("createdAt")), PageRequest.of(page, size, sort));
    }

    /** A question can have personal data, so we do not keep it longer than we need it. */
    @Transactional
    public void deleteOld() {
        int questions = supportRequestRepository.deleteAnsweredBefore(Instant.now().minus(keepAnswered));
        if (questions > 0) {
            log.info("Deleted {} old questions", questions);
        }
    }

    /** Saves the answer, the message for the shop and the email together. EmailJob sends the email later. */
    @Transactional
    public SupportRequest answer(Long id, String answer) {
        SupportRequest request = supportRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Question " + id + " was not found."));
        request.answer(answer.strip());

        String title = "We answered your question " + request.getNumber();
        notificationRepository.save(new Notification(request.getCustomerId(), title, request.getAnswer()));
        emailRepository.save(new Email(request.getCustomerId(), title, request.getAnswer()));
        return request;
    }
}
