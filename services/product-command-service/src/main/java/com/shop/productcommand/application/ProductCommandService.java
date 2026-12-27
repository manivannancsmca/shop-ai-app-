package com.shop.productcommand.application;

import com.shop.productcommand.domain.BusinessRuleException;
import com.shop.productcommand.domain.Category;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductPhoto;
import com.shop.productcommand.domain.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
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
    private final ProductPhotoRepository photoRepository;
    private final PhotoCleaner photoCleaner;
    private final ReviewRepository reviewRepository;
    private final ReviewFinder reviewFinder;

    public ProductCommandService(ProductRepository productRepository,
                                 CategoryRepository categoryRepository,
                                 ProductEventService productEventService,
                                 ProductPhotoRepository photoRepository,
                                 PhotoCleaner photoCleaner,
                                 ReviewRepository reviewRepository,
                                 ReviewFinder reviewFinder) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productEventService = productEventService;
        this.photoRepository = photoRepository;
        this.photoCleaner = photoCleaner;
        this.reviewRepository = reviewRepository;
        this.reviewFinder = reviewFinder;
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
        Product saved = saveAndTellOthers(product, "ProductUpdated");
        // So the admin finds the reviews by the new name
        if (reviewRepository.changeProductText(id, saved.toSearchText()) > 0) {
            reviewFinder.updateProduct(id, saved.toSearchText());
        }
        return saved;
    }

    @Transactional
    public Product changePrice(Long id, Long version, BigDecimal newPrice) {
        Product product = findProductForChange(id, version);
        product.changePrice(newPrice);
        return saveAndTellOthers(product, "PriceChanged");
    }

    @Transactional
    public Product changePhoto(Long id, Long version, byte[] file) {
        Product product = findProductForChange(id, version);
        ProductPhoto photo = photoRepository.save(new ProductPhoto(photoCleaner.clean(file)));
        return replacePhoto(product, photo.getId());
    }

    @Transactional
    public Product removePhoto(Long id, Long version) {
        return replacePhoto(findProductForChange(id, version), null);
    }

    /** The event has only the id of the photo. A picture is much too big for Kafka. */
    private Product replacePhoto(Product product, String newPhotoId) {
        String oldPhotoId = product.getPhotoId();
        product.changePhoto(newPhotoId);
        Product saved = saveAndTellOthers(product, "ProductUpdated");
        if (oldPhotoId != null) {
            photoRepository.deleteById(oldPhotoId);
        }
        return saved;
    }

    public byte[] getPhoto(String photoId) {
        return photoRepository.findById(photoId)
                .orElseThrow(() -> new NotFoundException("Photo " + photoId + " was not found."))
                .getData();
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

    /**
     * For the admin product list, see ProductFilter. A null status means all products.
     * If nothing has these words, maybe there is a typing mistake. Then we search again with the closest words.
     */
    @Transactional(readOnly = true)
    public CorrectedPage<Product> listProducts(String text, ProductStatus status, BigDecimal minPrice, BigDecimal maxPrice,
                                               ListOptions options, int page, int size) {
        Sort sort = options.toSort(Sort.by("id").descending(), "id", "name", "category.name", "price", "status");
        PageRequest pageRequest = PageRequest.of(page, size, sort);
        Specification<Product> price = ProductFilter.ofPrice(minPrice, maxPrice);
        Page<Product> products = productRepository.findAll(ProductFilter.of(text, status).and(price), pageRequest);
        String correctedText = null;
        if (products.getTotalElements() == 0) {
            String closestText = correctTypingMistakes(text);
            Page<Product> closest = productRepository.findAll(ProductFilter.of(closestText, status).and(price),
                    pageRequest);
            if (closest.getTotalElements() > 0) {
                products = closest;
                correctedText = closestText;
            }
        }
        products.forEach(product -> product.getAttributes().size());
        return new CorrectedPage<>(products, correctedText);
    }

    /** "fresh tomatto" becomes "fresh tomatoes". A word that is in a product, or that is close to nothing, stays. */
    private String correctTypingMistakes(String text) {
        List<String> words = new ArrayList<>(ProductFilter.splitWords(text));
        List<String> rightWords = words.stream()
                .filter(word -> productRepository.exists(ProductFilter.of(word, null)))
                .toList();
        if (rightWords.size() < words.size()) {
            List<String> names = productRepository.findAllNames();
            words.replaceAll(word -> rightWords.contains(word)
                    ? word
                    : ClosestWord.find(word, names, rightWords).orElse(word));
        }
        return String.join(" ", words);
    }

    public List<Category> listCategories() {
        return categoryRepository.findAll(Sort.by("name"));
    }

    /** For other services: products that can be sold now. */
    @Transactional(readOnly = true)
    public List<Product> getPublishedProducts(List<Long> ids) {
        return productRepository.findByIdInAndStatus(ids, ProductStatus.PUBLISHED);
    }

    /** Also products that we no longer sell, because old orders show them. Only admins may see a draft. */
    @Transactional(readOnly = true)
    public List<Product> getProductsWithPhoto(List<Long> ids) {
        return productRepository.findByIdInAndStatusNotAndPhotoIdIsNotNull(ids, ProductStatus.DRAFT);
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
