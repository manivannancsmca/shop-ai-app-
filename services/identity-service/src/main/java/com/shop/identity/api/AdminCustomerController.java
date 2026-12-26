package com.shop.identity.api;

import com.shop.identity.application.CorrectedPage;
import com.shop.identity.application.CustomerService;
import com.shop.identity.domain.User;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Find, block and unblock customers. SecurityConfig allows only users with the role ADMIN. */
@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final CustomerService customerService;

    public AdminCustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * POST and not GET, because the text can be a name or an email. The address of a call is written
     * into logs and traces, and personal data must not be there. The body is not written anywhere.
     */
    @PostMapping("/search")
    public CustomerPageResponse search(@Valid @RequestBody SearchCustomersRequest request) {
        CorrectedPage<User> result = customerService.search(
                request.text(), request.onlyBlocked(), request.options(), request.page(), request.size());
        List<CustomerResponse> customers = result.page().getContent().stream().map(CustomerResponse::from).toList();
        return new CustomerPageResponse(customers, request.page(), request.size(),
                result.page().getTotalElements(), result.correctedText());
    }

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable String id) {
        return CustomerResponse.from(customerService.getCustomer(id));
    }

    @PostMapping("/{id}/block")
    public CustomerResponse block(@AuthenticationPrincipal Jwt login, @PathVariable String id,
                                  @Valid @RequestBody BlockCustomerRequest request) {
        return CustomerResponse.from(
                customerService.block(id, request.version(), request.reason(), login.getSubject()));
    }

    @PostMapping("/{id}/unblock")
    public CustomerResponse unblock(@AuthenticationPrincipal Jwt login, @PathVariable String id,
                                    @Valid @RequestBody VersionRequest request) {
        return CustomerResponse.from(customerService.unblock(id, request.version(), login.getSubject()));
    }
}
