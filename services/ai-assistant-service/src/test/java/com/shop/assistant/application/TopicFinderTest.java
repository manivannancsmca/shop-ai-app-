package com.shop.assistant.application;

import com.shop.assistant.application.TopicFinder.FoundTopic;
import com.shop.assistant.domain.AdminTopic;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicFinderTest {

    private static final List<String> SALES = List.of("revenue", "turnover");
    private static final List<String> STOCK = List.of("What is sold out?");

    private final EmbeddingModel model = mock(EmbeddingModel.class);
    private final TopicFinder finder = new TopicFinder(model, new ByteArrayResource(
            "# a comment\nSALES: revenue | turnover\nSTOCK [warehouse]: What is sold out?\n".getBytes()));

    TopicFinderTest() throws IOException {
    }

    @Test
    void theMostSimilarExampleWins() {
        when(model.embed(SALES)).thenReturn(List.of(new float[]{1, 0}, new float[]{0.6f, 0.8f}));
        when(model.embed(STOCK)).thenReturn(List.of(new float[]{0, 1}));
        when(model.embed("our turnover")).thenReturn(new float[]{0.6f, 0.8f});
        finder.prepare();

        List<FoundTopic> found = finder.find("our turnover");

        assertEquals(List.of(AdminTopic.SALES, AdminTopic.STOCK), found.stream().map(FoundTopic::topic).toList());
        assertEquals(1, found.getFirst().similarity(), 0.001);
    }

    @Test
    void aClearWordGetsExtraPoints() {
        when(model.embed(SALES)).thenReturn(List.of(new float[]{0.75f, 0.66f}));
        when(model.embed(STOCK)).thenReturn(List.of(new float[]{0.7f, 0.71f}));
        when(model.embed(anyString())).thenReturn(new float[]{1, 0});
        finder.prepare();

        assertEquals(AdminTopic.SALES, finder.find("What do we have?").getFirst().topic());
        assertEquals(AdminTopic.STOCK, finder.find("What is in the Warehouse?").getFirst().topic());
    }

    @Test
    void ifTheModelStopsInTheMiddleItContinuesThere() {
        when(model.embed(SALES)).thenReturn(List.of(new float[]{1, 0}));
        when(model.embed(STOCK)).thenThrow(new IllegalStateException("too slow"))
                .thenReturn(List.of(new float[]{0, 1}));
        when(model.embed(anyString())).thenReturn(new float[]{1, 0});

        finder.prepare(); // only a warning in the log
        assertThrows(ServiceUnavailableException.class, () -> finder.find("sales"));
        finder.prepare();
        finder.prepare();

        assertEquals(AdminTopic.SALES, finder.find("sales").getFirst().topic());
        verify(model, times(1)).embed(SALES);
        verify(model, times(2)).embed(STOCK);
    }

    @Test
    void ourFileHasExamplesForEveryTopic() throws IOException {
        when(model.embed(anyList())).thenReturn(List.of(new float[]{1}));
        when(model.embed(anyString())).thenReturn(new float[]{1});
        TopicFinder realFinder = new TopicFinder(model, new ClassPathResource("admin/topics.txt"));
        realFinder.prepare();

        List<FoundTopic> found = realFinder.find("sales");

        // Not ORDER and SEARCH: AdminQuestionService finds them without the model
        assertEquals(AdminTopic.values().length - 2, found.size());
        assertTrue(found.stream().noneMatch(topic -> topic.topic() == AdminTopic.ORDER || topic.topic() == AdminTopic.SEARCH));
    }
}
