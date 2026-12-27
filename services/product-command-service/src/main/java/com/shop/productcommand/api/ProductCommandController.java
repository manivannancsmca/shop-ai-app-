package com.shop.productcommand.api;

import com.shop.productcommand.application.CorrectedPage;
import com.shop.productcommand.application.ListOptions;
import com.shop.productcommand.application.ProductCommandService;
import com.shop.productcommand.domain.Product;
import com.shop.productcommand.domain.ProductStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/** Admin API. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/products")
public class ProductCommandController {

    private final ProductCommandService productCommandService;

    public ProductCommandController(ProductCommandService productCommandService) {
        this.productCommandService = productCommandService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) {
        Product product = productCommandService.createProduct(
                request.sku(), request.name(), request.description(), request.brand(),
                request.categoryId(), request.price(), request.attributes());
        return ProductResponse.from(product);
    }

    @PutMapping("/{id}")
    public ProductResponse changeDetails(@PathVariable Long id, @Valid @RequestBody ChangeDetailsRequest request) {
        Product product = productCommandService.changeDetails(
                id, request.version(), request.name(), request.description(), request.brand(),
                request.categoryId(), request.attributes());
        return ProductResponse.from(product);
    }

    @PutMapping("/{id}/price")
    public ProductResponse changePrice(@PathVariable Long id, @Valid @RequestBody ChangePriceRequest request) {
        return ProductResponse.from(productCommandService.changePrice(id, request.version(), request.price()));
    }

    /** The file is not JSON, so the version is in the address here. */
    @PutMapping(path = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductResponse changePhoto(@PathVariable Long id, @RequestParam Long version,
                                       @RequestPart MultipartFile file) throws IOException {
        return ProductResponse.from(productCommandService.changePhoto(id, version, file.getBytes()));
    }

    @DeleteMapping("/{id}/photo")
    public ProductResponse removePhoto(@PathVariable Long id, @RequestParam Long version) {
        return ProductResponse.from(productCommandService.removePhoto(id, version));
    }

    @PostMapping("/{id}/publish")
    public ProductResponse publish(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return ProductResponse.from(productCommandService.publish(id, request.version()));
    }

    @PostMapping("/{id}/retire")
    public ProductResponse retire(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return ProductResponse.from(productCommandService.retire(id, request.version()));
    }

    /** The admin screen reads from MySQL, so it always shows the newest value. */
    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return ProductResponse.from(productCommandService.getProduct(id));
    }

    /**
     * q = words from the name, SKU, brand or category. A part of a word is enough, and typing mistakes are allowed.
     * minPrice and maxPrice are included. A product has no date, so from and to do nothing.
     */
    @GetMapping
    public ProductPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                    @RequestParam(required = false) ProductStatus status,
                                    @RequestParam(required = false) @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal minPrice,
                                    @RequestParam(required = false) @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal maxPrice,
                                    @ParameterObject ListOptions options,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        CorrectedPage<Product> result = productCommandService.listProducts(q, status, minPrice, maxPrice,
                options, page, size);
        List<ProductResponse> products = result.page().getContent().stream().map(ProductResponse::from).toList();
        return new ProductPageResponse(products, page, size, result.page().getTotalElements(), result.correctedText());
    }
}
