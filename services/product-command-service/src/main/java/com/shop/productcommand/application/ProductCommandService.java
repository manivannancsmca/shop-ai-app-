package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Category;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Everything an admin can do with a product.
 * Every change follows the same steps: load, check version, change, save, write event.
 */
@Service
public class ProductCommandService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductEventService productEventService;

    public ProductCommandService(ProductRepository productRepository,
                                 CategoryRepository categoryRepository,
                                 ProductEventService productEventService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productEventService = productEventService;
    }

    /** Saves a draft. No event, because customers must not see drafts. */
    @Transactional
    public Product createProduct(String sku, String name, String description, String brand,
                                 Long categoryId, BigDecimal price, Map<String, String> attributes) {
        if (productRepository.existsBySku(sku)) {
            throw new BusinessRuleException("SKU_ALREADY_EXISTS", "A product with SKU " + sku + " already exists.");
        }
        Category category = findCategory(categoryId);
        Product product = new Product(sku, name, description, brand, category, price, attributes);
        return productRepository.save(product);
    }

    @Transactional
    public Product changeDetails(Long id, Long version, String name, String description, String brand,
                                 Long categoryId, Map<String, String> attributes) {
        Product product = findProductForChange(id, version);
        product.changeDetails(name, description, brand, findCategory(categoryId), attributes);
        return saveAndTellOthers(product, "ProductUpdated");
    }

    @Transactional
    public Product changePrice(Long id, Long version, BigDecimal newPrice) {
        Product product = findProductForChange(id, version);
        product.changePrice(newPrice);
        return saveAndTellOthers(product, "PriceChanged");
    }

    @Transactional
    public Product publish(Long id, Long version) {
        Product product = findProductForChange(id, version);
        product.publish();
        return saveAndTellOthers(product, "ProductPublished");
    }

    @Transactional
    public Product retire(Long id, Long version) {
        Product product = findProductForChange(id, version);
        product.retire();
        return saveAndTellOthers(product, "ProductRetired");
    }

    @Transactional(readOnly = true)
    public Product getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " was not found."));
        product.getAttributes().size(); // load the attributes before the transaction ends
        return product;
    }

    /** For the admin product list. A null status means all products. */
    @Transactional(readOnly = true)
    public Page<Product> listProducts(ProductStatus status, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").descending());
        Page<Product> products;
        if (status == null) {
            products = productRepository.findAll(pageRequest);
        } else {
            products = productRepository.findByStatus(status, pageRequest);
        }
        products.forEach(product -> product.getAttributes().size());
        return products;
    }

    /** For other services: products that can be sold now. */
    @Transactional(readOnly = true)
    public List<Product> getPublishedProducts(List<Long> ids) {
        return productRepository.findByIdInAndStatus(ids, ProductStatus.PUBLISHED);
    }

    private Product findProductForChange(Long id, Long version) {
        Product product = getProduct(id);
        if (!product.getVersion().equals(version)) {
            throw new BusinessRuleException("STALE_VERSION",
                    "Someone else changed this product. Load it again and retry.");
        }
        return product;
    }

    private Product saveAndTellOthers(Product product, String eventType) {
        // Flush now, so the event contains the new version number
        Product saved = productRepository.saveAndFlush(product);

        boolean customersCanSeeChange = saved.isPublished() || eventType.equals("ProductRetired");
        if (customersCanSeeChange) {
            productEventService.saveEvent(eventType, saved);
        }
        return saved;
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category " + categoryId + " was not found."));
    }
}
