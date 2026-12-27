package com.shop.notification.api;

import com.shop.notification.domain.FailedMessage;
import com.shop.notification.domain.SupportRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Two admins click at the same moment. The second one gets the same answer as an admin who clicks later. */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void theSecondAdminHearsThatTheMessageIsDone() {
        ProblemDetail problem = handler.handleSameTimeChange(
                new ObjectOptimisticLockingFailureException(FailedMessage.class, 4L));

        assertEquals("ALREADY_DONE", problem.getProperties().get("code"));
        assertEquals("Somebody already took care of this message.", problem.getDetail());
        assertEquals(409, problem.getStatus());
    }

    @Test
    void theSecondAdminHearsThatTheQuestionHasAnAnswer() {
        ProblemDetail problem = handler.handleSameTimeChange(
                new ObjectOptimisticLockingFailureException(SupportRequest.class, 7L));

        assertEquals("ALREADY_ANSWERED", problem.getProperties().get("code"));
        assertEquals("This question already has an answer.", problem.getDetail());
    }
}
