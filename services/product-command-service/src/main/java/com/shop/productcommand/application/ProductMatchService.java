package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductMatch;
import com.shop.productcommand.domain.ProductStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** "Goes well with": the admin connects products, and the website and Ask Kadai show them. */
@Service
public class ProductMatchService {

    static final int MAX_MATCHES = 6; // one row on the product page

    private final ProductMatchRepository matchRepository;
    private final ProductRepository productRepository;

    public ProductMatchService(ProductMatchRepository matchRepository, ProductRepository productRepository) {
        this.matchRepository = matchRepository;
        this.productRepository = productRepository;
    }

    /** For the admin: also products that customers cannot see now. */
    @Transactional(readOnly = true)
    public List<Product> getMatches(Long productId) {
        checkExists(productId);
        List<Long> ids = matchRepository.findByProduct(productId).stream()
                .map(match -> match.getOther(productId))
                .toList();
        List<Product> products = productRepository.findAllById(ids).stream()
                .sorted(Comparator.comparing(Product::getName))
                .toList();
        products.forEach(product -> product.getAttributes().size()); // load them before the transaction ends
        return products;
    }

    /** For customers: only products that they can buy. Empty if the product itself is not for sale. */
    @Transactional(readOnly = true)
    public List<Product> getPublishedMatches(Long productId) {
        boolean isForSale = productRepository.findById(productId).filter(Product::isPublished).isPresent();
        return isForSale ? getMatches(productId).stream().filter(Product::isPublished).toList() : List.of();
    }

    /** Nothing happens if the two are already connected, so two clicks are not a problem. */
    @Transactional
    public void connect(Long productId, Long otherId) {
        ProductMatch match = new ProductMatch(productId, otherId);
        if (find(match).isPresent()) {
            return;
        }
        checkHasPlace(productId);
        checkHasPlace(otherId);
        matchRepository.save(match);
    }

    @Transactional
    public void disconnect(Long productId, Long otherId) {
        find(new ProductMatch(productId, otherId)).ifPresent(matchRepository::delete);
    }

    private Optional<ProductMatch> find(ProductMatch match) {
        return matchRepository.findByFirstIdAndSecondId(match.getFirstId(), match.getSecondId());
    }

    /** Products that we stopped selling do not count, otherwise they would take the places forever. */
    private void checkHasPlace(Long productId) {
        long count = getMatches(productId).stream()
                .filter(product -> product.getStatus() != ProductStatus.RETIRED)
                .count();
        if (count >= MAX_MATCHES) {
            String name = productRepository.findById(productId).orElseThrow().getName();
            throw new BusinessRuleException("TOO_MANY_MATCHES",
                    name + " already has " + MAX_MATCHES + " products. Remove one first.");
        }
    }

    private void checkExists(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new NotFoundException("Product " + productId + " was not found.");
        }
    }
}
