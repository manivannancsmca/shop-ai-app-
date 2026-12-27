package com.shop.notification.application;

import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.Email;
import com.shop.notification.domain.Notification;
import com.shop.notification.domain.SupportRequest;
import com.shop.notification.domain.SupportStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Questions from customers to our team, and the answers. */
@Service
public class SupportService {

    private static final Logger log = LoggerFactory.getLogger(SupportService.class);

    /** So one customer cannot fill the list of our team. */
    private static final int MAX_OPEN = 5;

    private final SupportRequestRepository supportRequestRepository;
    private final NotificationRepository notificationRepository;
    private final EmailRepository emailRepository;
    private final ApplicationEventPublisher publisher;
    private final Duration keepAnswered;

    public SupportService(SupportRequestRepository supportRequestRepository,
                          NotificationRepository notificationRepository, EmailRepository emailRepository,
                          ApplicationEventPublisher publisher,
                          @Value("${support.keep-answered}") Duration keepAnswered) {
        this.supportRequestRepository = supportRequestRepository;
        this.notificationRepository = notificationRepository;
        this.emailRepository = emailRepository;
        this.publisher = publisher;
        this.keepAnswered = keepAnswered;
    }

    @Transactional
    public SupportRequest create(String customerId, String text, String kadaiAnswer) {
        checkOpenQuestions(customerId);
        return supportRequestRepository.save(new SupportRequest(customerId, text.strip(), kadaiAnswer));
    }

    /** The customer writes back. It is a new open question, so the lists, the emails and the alerts of the admins know it. */
    @Transactional
    public SupportRequest followUp(String customerId, Long firstId, String text) {
        SupportRequest first = supportRequestRepository.findByIdAndCustomerIdAndFirstIdIsNull(firstId, customerId)
                .orElseThrow(() -> new NotFoundException("Question " + firstId + " was not found."));
        SupportRequest last = supportRequestRepository.findConversation(firstId).getLast();
        if (last.getStatus() == SupportStatus.OPEN) {
            throw new BusinessRuleException("WAIT_FOR_ANSWER", "Please wait for our answer before you write again.");
        }
        checkOpenQuestions(customerId);
        return supportRequestRepository.save(SupportRequest.followUp(first, text.strip()));
    }

    private void checkOpenQuestions(String customerId) {
        if (supportRequestRepository.countByCustomerIdAndStatus(customerId, SupportStatus.OPEN) >= MAX_OPEN) {
            throw new BusinessRuleException("TOO_MANY_OPEN_QUESTIONS",
                    "You already have " + MAX_OPEN + " open questions. Please wait for our answer.");
        }
    }

    /** Only the first question of each conversation. findFollowUps has the others. */
    @Transactional(readOnly = true)
    public Page<SupportRequest> listOwn(String customerId, int page, int size) {
        return supportRequestRepository.findByCustomerIdAndFirstIdIsNull(customerId,
                PageRequest.of(page, size, Sort.by("id").descending()));
    }

    @Transactional(readOnly = true)
    public List<SupportRequest> findFollowUps(List<SupportRequest> firstQuestions) {
        return supportRequestRepository.findByFirstIdInOrderById(
                firstQuestions.stream().map(SupportRequest::getId).toList());
    }

    /** All questions and answers of one conversation, the oldest first. The id can be any question of it. */
    @Transactional(readOnly = true)
    public List<SupportRequest> getConversation(Long id) {
        SupportRequest request = find(id);
        return supportRequestRepository.findConversation(request.getFirstId() == null ? id : request.getFirstId());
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
        List<Long> firstIds = supportRequestRepository.findConversationsAnsweredBefore(Instant.now().minus(keepAnswered));
        if (!firstIds.isEmpty()) {
            log.info("Deleted {} old questions", supportRequestRepository.deleteConversations(firstIds));
        }
    }

    /** Saves the answer, the message for the shop and the email together. EmailJob sends the email later. */
    @Transactional
    public SupportRequest answer(Long id, String answer) {
        SupportRequest request = find(id);
        request.answer(answer.strip());

        String title = "We answered your question " + request.getFirstNumber();
        notificationRepository.save(new Notification(request.getCustomerId(), title, request.getAnswer()));
        emailRepository.save(new Email(request.getCustomerId(), title, request.getAnswer()));
        publisher.publishEvent(new MessageSaved(request.getCustomerId(), null, title, request.getAnswer()));
        return request;
    }

    private SupportRequest find(Long id) {
        return supportRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Question " + id + " was not found."));
    }
}
