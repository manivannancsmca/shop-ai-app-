package com.shop.assistant.api;

import com.shop.assistant.domain.AdminTopic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The two topics can be null. See AdminQuestionService. */
public record AdminQuestionRequest(@NotBlank @Size(max = 500) String text, AdminTopic chosenTopic,
                                   AdminTopic earlierTopic) {
}
