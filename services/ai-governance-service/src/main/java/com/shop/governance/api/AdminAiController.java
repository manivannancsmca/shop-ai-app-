package com.shop.governance.api;

import com.shop.governance.application.SettingsService;
import com.shop.governance.application.UsageReport;
import com.shop.governance.application.UsageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** For the admin page "AI assistant". SecurityConfig checks the role. */
@RestController
@RequestMapping("/api/admin/ai")
public class AdminAiController {

    private final UsageService usageService;
    private final SettingsService settingsService;

    public AdminAiController(UsageService usageService, SettingsService settingsService) {
        this.usageService = usageService;
        this.settingsService = settingsService;
    }

    @GetMapping("/usage")
    public UsageReport usage(@RequestParam(defaultValue = "7") @Min(1) @Max(90) int days) {
        return usageService.getReport(days);
    }

    @GetMapping("/settings")
    public SettingsResponse settings() {
        return SettingsResponse.from(settingsService.get());
    }

    @PutMapping("/settings")
    public SettingsResponse changeSettings(@AuthenticationPrincipal Jwt login,
                                           @Valid @RequestBody SettingsRequest request) {
        return SettingsResponse.from(settingsService.change(request.toChange(), login.getSubject()));
    }
}
