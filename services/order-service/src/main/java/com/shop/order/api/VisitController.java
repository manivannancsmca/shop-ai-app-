package com.shop.order.api;

import com.shop.order.application.SalesReportService;
import com.shop.order.domain.TrafficSource;
import com.shop.order.domain.VisitStep;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The website tells us "somebody looked at a product". Everybody can call it, because guests visit the shop too.
 * We save no name, no address and no cookie, only a number for each day.
 */
@RestController
public class VisitController {

    public record VisitRequest(@NotNull VisitStep step, @NotNull TrafficSource source) {
    }

    private final SalesReportService salesReportService;

    public VisitController(SalesReportService salesReportService) {
        this.salesReportService = salesReportService;
    }

    @PostMapping("/api/visits")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void count(@Valid @RequestBody VisitRequest request) {
        salesReportService.countVisit(request.step(), request.source());
    }
}
