package com.shop.identity.application;

import com.shop.identity.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final CustomerService service = new CustomerService(users, mock(RefreshTokenRepository.class));

    private final Page<User> nobody = Page.empty();
    private final Page<User> priya = new PageImpl<>(List.of(mock(User.class)));

    @Test
    void aNameWithATypingMistakeIsSearchedAgain() {
        theSearchFinds(nobody, priya);
        when(users.findNamesWith(any(), eq("p"), any())).thenReturn(List.of("Peter Miller", "Priya Sharma"));

        assertEquals(new CorrectedPage<>(priya, "priya"), search("pirya"));
    }

    @Test
    void aNameThatWeKnowIsNotCorrected() {
        theSearchFinds(priya, nobody);

        assertNull(search("priya").correctedText());
        verify(users, never()).findNamesWith(any(), any(), any());
    }

    @Test
    void ifNobodyIsCloseTheAnswerIsEmpty() {
        theSearchFinds(nobody, nobody);

        assertEquals(new CorrectedPage<>(nobody, null), search("xyzzy"));
    }

    private CorrectedPage<User> search(String text) {
        return service.search(text, false, ListOptions.NONE, 0, 20);
    }

    private void theSearchFinds(Page<User> first, Page<User> second) {
        when(users.findAll(any(Specification.class), any(Pageable.class))).thenReturn(first, second);
    }
}
