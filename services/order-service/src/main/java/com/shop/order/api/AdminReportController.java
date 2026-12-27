package com.shop.order.api;

import com.shop.order.application.ReturnReport;
import com.shop.order.application.ReturnReportService;
import com.shop.order.application.SalesReport;
import com.shop.order.application.SalesReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** The numbers for the dashboard and the reports. SecurityConfig allows only users with the role ADMIN. */
@RestController
public class AdminReportController {

    private final SalesReportService salesReportService;
    private final ReturnReportService returnReportService;

    public AdminReportController(SalesReportService salesReportService, ReturnReportService returnReportService) {
        this.salesReportService = salesReportService;
        this.returnReportService = returnReportService;
    }

    /** For example ?from=2026-12-01&to=2026-12-31. Both days are included. */
    @GetMapping("/api/admin/reports/sales")
    public SalesReport getSales(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return salesReportService.create(from, to);
    }

    /** Which products came back, and how much money went back to the customers. Both days are included. */
    @GetMapping("/api/admin/reports/returns")
    public ReturnReport getReturns(@RequestParam LocalDate from, @RequestParam LocalDate to) {
        return returnReportService.create(from, to);
    }
}
