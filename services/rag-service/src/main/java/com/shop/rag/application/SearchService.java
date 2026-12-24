package com.shop.rag.application;

import com.shop.rag.domain.Chunk;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the parts of our documents that can answer a question. It searches in two ways:
 * by words (good for exact words like "UPI") and by meaning (finds "give back" when the text says "return").
 */
@Service
public class SearchService {

    // We have few documents. A long list would give points to parts that only share a word like "order".
    // With thousands of documents, take 50
    private static final int HITS_PER_SEARCH = 5;
    private static final int MAX_RESULTS = 4; // more parts mean more tokens, and a slower answer

    private final ElasticsearchOperations elasticsearch;
    private final TextEmbedder textEmbedder;
    private final double minSimilarity;

    public SearchService(ElasticsearchOperations elasticsearch, TextEmbedder textEmbedder,
                         @Value("${knowledge.min-similarity}") double minSimilarity) {
        this.elasticsearch = elasticsearch;
        this.textEmbedder = textEmbedder;
        this.minSimilarity = minSimilarity;
    }

    /** Best part first. Empty if our documents say nothing about the question. */
    public List<Chunk> search(String question) {
        List<SearchHit<Chunk>> byMeaning = searchByMeaning(question);

        // There is always a "most similar" part, also for "tell me a joke". So we check how similar it is
        if (byMeaning.isEmpty() || similarity(byMeaning.getFirst()) < minSimilarity) {
            return List.of();
        }
        List<SearchHit<Chunk>> byWords = searchByWords(question);

        Map<String, Chunk> chunks = new HashMap<>();
        byMeaning.forEach(hit -> chunks.put(hit.getId(), hit.getContent()));
        byWords.forEach(hit -> chunks.put(hit.getId(), hit.getContent()));

        List<Chunk> best = new ArrayList<>();
        for (String id : RankFusion.fuse(getIds(byMeaning), getIds(byWords))) {
            if (best.size() < MAX_RESULTS) {
                best.add(chunks.get(id));
            }
        }
        return best;
    }

    private List<SearchHit<Chunk>> searchByMeaning(String question) {
        List<Float> vector = new ArrayList<>();
        for (float number : textEmbedder.embedQuestion(question)) {
            vector.add(number);
        }
        NativeQuery query = NativeQuery.builder()
                .withKnnSearches(knn -> knn
                        .field("embedding")
                        .queryVector(vector)
                        .k(HITS_PER_SEARCH)
                        .numCandidates(HITS_PER_SEARCH))
                .withPageable(PageRequest.of(0, HITS_PER_SEARCH))
                .build();
        return elasticsearch.search(query, Chunk.class).getSearchHits();
    }

    private List<SearchHit<Chunk>> searchByWords(String question) {
        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.multiMatch(m -> m.query(question).fields("title", "section^2", "text")))
                .withPageable(PageRequest.of(0, HITS_PER_SEARCH))
                .build();
        return elasticsearch.search(query, Chunk.class).getSearchHits();
    }

    /** Elasticsearch does not allow scores below zero, so it changes them: score = (1 + similarity) / 2. */
    private double similarity(SearchHit<Chunk> hit) {
        return 2 * hit.getScore() - 1;
    }

    private List<String> getIds(List<SearchHit<Chunk>> hits) {
        return hits.stream().map(SearchHit::getId).toList();
    }
}
