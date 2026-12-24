package com.shop.order.api;

import com.shop.order.application.SalesReport;
import com.shop.order.application.SalesReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** The numbers for the dashboard. SecurityConfig allows only users with the role ADMIN. */
@RestController
public class AdminReportController {

    private final SalesReportService salesReportService;

    public AdminReportController(SalesReportService salesReportService) {
        this.salesReportService = salesReportService;
    }

    /** For example ?from=2026-12-01&to=2026-12-31. Both days are included. */
    @GetMapping("/api/admin/reports/sales")
    public SalesReport getSales(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return salesReportService.create(from, to);
    }
}
