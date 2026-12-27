package com.shop.productquery.application;

import com.shop.productquery.domain.ProductDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.elasticsearch.UncategorizedElasticsearchException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Asks Elasticsearch first. If it does not answer, we use the simple list from MySQL.
 * A customer can still find milk and buy it, only the search is not so clever.
 *
 * After an error we do not ask Elasticsearch for 30 seconds, so not every customer has to wait
 * for the same error. TextEmbedder does the same for the AI model.
 * But if Elasticsearch only refuses one bad search, the other customers keep the normal search.
 */
@Service
public class CatalogueService {

    private static final Logger log = LoggerFactory.getLogger(CatalogueService.class);
    private static final Duration PAUSE = Duration.ofSeconds(30);

    private final ProductSearchService searchService;
    private final SuggestionService suggestionService;
    private final BackupProductClient backupClient;
    private final StockClient stockClient;
    private final ProductIndexSetup indexSetup;
    private volatile Instant pauseUntil = Instant.MIN; // volatile: all threads see the new value at once

    public CatalogueService(ProductSearchService searchService, SuggestionService suggestionService,
                            BackupProductClient backupClient, StockClient stockClient,
                            ProductIndexSetup indexSetup) {
        this.searchService = searchService;
        this.suggestionService = suggestionService;
        this.backupClient = backupClient;
        this.stockClient = stockClient;
        this.indexSetup = indexSetup;
    }

    public ProductDocument getProduct(Long id) {
        return searchOrBackup(
                () -> searchService.getProduct(id),
                () -> backupClient.get(id).toDocument());
    }

    public CataloguePage search(String text, SearchFilter filter, SortOption sort, int page, int size) {
        Map<Long, Double> stars = sort == SortOption.BEST_RATED ? getStars() : Map.of();
        return searchOrBackup(
                () -> toPage(searchService.search(text, filter, sort, stars, page, size)),
                () -> searchBackup(text, filter, sort, stars, page, size));
    }

    /** Product id -> average stars. A product without reviews is missing. */
    private Map<Long, Double> getStars() {
        return backupClient.getAllRatings().stream()
                .collect(Collectors.toMap(ProductRating::productId, ProductRating::averageRating));
    }

    /**
     * The stars and the stock are not in Elasticsearch, so we ask the other services which products fit.
     * Null if the customer did not choose these filters. Then we ask nobody.
     */
    public List<Long> findAllowedProducts(Integer minRating, boolean inStock) {
        if (minRating == null) {
            return inStock ? stockClient.findProductsInStock() : null;
        }
        List<Long> rated = backupClient.findRatedProducts(minRating);
        if (!inStock) {
            return rated;
        }
        List<Long> available = stockClient.findProductsInStock();
        return rated.stream().filter(available::contains).toList();
    }

    public List<String> findBrands(String text, String category) {
        return searchOrBackup(
                () -> searchService.findBrands(text, category),
                () -> backupClient.find(text, category).stream().map(BackupProduct::brand).distinct().sorted().toList());
    }

    /** Suggestions are only a small help, so without Elasticsearch there are none. */
    public List<Suggestion> suggest(String text) {
        return searchOrBackup(() -> suggestionService.suggest(text), List::of);
    }

    private <T> T searchOrBackup(Supplier<T> search, Supplier<T> backup) {
        // A new index is empty at first. Without this, the customers would see a shop without products
        if (indexSetup.isFilling() || Instant.now().isBefore(pauseUntil)) {
            return backup.get();
        }
        try {
            return search.get();
        } catch (DataAccessException exception) {
            if (isBadSearch(exception)) {
                log.warn("Elasticsearch refused one search, we use the list from MySQL for it. Problem: {}", exception.getMessage());
                return backup.get();
            }
            pauseUntil = Instant.now().plus(PAUSE);
            log.warn("No search for {} seconds, we use the list from MySQL. Is Elasticsearch running? Problem: {}",
                    PAUSE.toSeconds(), exception.getMessage());
            return backup.get();
        }
    }

    /** 400 = Elasticsearch works, but it does not like this one question. */
    private boolean isBadSearch(DataAccessException exception) {
        return exception instanceof UncategorizedElasticsearchException refused
                && Integer.valueOf(400).equals(refused.getStatusCode());
    }

    private CataloguePage toPage(ProductSearchResult result) {
        List<ProductDocument> products = result.hits().stream().map(hit -> hit.getContent()).toList();
        return new CataloguePage(products, result.hits().getTotalHits(), result.onlySimilar(), false);
    }

    /**
     * The list is short, so we can do the other filters and the pages here.
     * It does not have all products, so "only new" means here: the newest products of this list.
     */
    private CataloguePage searchBackup(String text, SearchFilter filter, SortOption sort, Map<Long, Double> stars,
                                       int page, int size) {
        List<String> brands = filter.brands();
        List<ProductDocument> found = backupClient.find(text, filter.category()).stream()
                .map(BackupProduct::toDocument)
                .sorted(toComparator(SortOption.NEWEST_FIRST, stars))
                .limit(filter.onlyNew() ? ProductSearchService.NEW_PRODUCTS : Long.MAX_VALUE)
                .filter(product -> brands == null || brands.isEmpty() || brands.contains(product.brand()))
                .filter(product -> filter.productIds() == null || filter.productIds().contains(product.id()))
                .filter(product -> filter.minPrice() == null || product.price().compareTo(filter.minPrice()) >= 0)
                .filter(product -> filter.maxPrice() == null || product.price().compareTo(filter.maxPrice()) <= 0)
                .sorted(toComparator(sort, stars))
                .toList();
        List<ProductDocument> onePage = found.stream().skip((long) page * size).limit(size).toList();
        return new CataloguePage(onePage, found.size(), false, true);
    }

    private Comparator<ProductDocument> toComparator(SortOption sort, Map<Long, Double> stars) {
        return switch (sort) {
            case BEST_MATCH -> Comparator.comparing(ProductDocument::name);
            case PRICE_LOW_TO_HIGH -> Comparator.comparing(ProductDocument::price);
            case PRICE_HIGH_TO_LOW -> Comparator.comparing(ProductDocument::price).reversed();
            case NEWEST_FIRST -> Comparator.comparing(ProductDocument::id).reversed();
            // The list is sorted by id already, so with the same stars the newest product stays first
            case BEST_RATED -> Comparator.comparing((ProductDocument product) -> stars.getOrDefault(product.id(), 0.0)).reversed();
        };
    }
}
