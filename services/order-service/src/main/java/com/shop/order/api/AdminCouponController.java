package com.shop.order.api;

import com.shop.order.application.CouponService;
import com.shop.order.application.ListOptions;
import com.shop.order.domain.Coupon;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** An admin creates and stops coupons. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/coupons")
public class AdminCouponController {

    private final CouponService couponService;

    public AdminCouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    /** q: a part of the code. */
    @GetMapping
    public CouponPageResponse list(@RequestParam(defaultValue = "") @Size(max = 200) String q,
                                   @ParameterObject ListOptions options,
                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<Coupon> result = couponService.list(q, options, page, size);
        List<CouponResponse> coupons = result.getContent().stream().map(this::toResponse).toList();
        return new CouponPageResponse(coupons, page, size, result.getTotalElements());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CouponResponse create(@Valid @RequestBody CreateCouponRequest request) {
        return toResponse(couponService.create(request.code(), request.customerId(), request.category(), request.percent(),
                request.amount(), request.minimumTotal(), request.maxUses(), request.firstDay(), request.lastDay()));
    }

    /** Works at once, also for a customer who has the coupon in the cart. Old orders stay the same. */
    @PostMapping("/{id}/stop")
    public CouponResponse stop(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return toResponse(couponService.stop(id, request.version()));
    }

    @PostMapping("/{id}/start")
    public CouponResponse start(@PathVariable Long id, @Valid @RequestBody VersionRequest request) {
        return toResponse(couponService.start(id, request.version()));
    }

    private CouponResponse toResponse(Coupon coupon) {
        return CouponResponse.from(coupon, couponService.countUses(coupon));
    }
}
