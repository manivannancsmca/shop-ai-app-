package com.shop.identity.api;

import com.shop.identity.application.UserRepository;
import com.shop.identity.domain.Role;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * For our other services only. notification-service asks here where to send an email,
 * and payment-service asks for the names for its search.
 */
@RestController
public class InternalUserController {

    private final UserRepository userRepository;

    public InternalUserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/internal/users/{id}")
    public ResponseEntity<InternalUserResponse> getUser(@PathVariable String id) {
        return ResponseEntity.of(userRepository.findById(id) // 404 if there is no such user
                .map(user -> new InternalUserResponse(user.getEmail(), user.getFullName())));
    }

    /** Many users with one call. Who does not exist is not in the answer. POST, because so many ids are too long for an address. */
    @PostMapping("/internal/users/list")
    public List<InternalCustomerResponse> getUsers(@RequestBody @Size(max = 500) List<String> ids) {
        return userRepository.findAllById(ids).stream()
                .map(user -> new InternalCustomerResponse(user.getId(), user.getEmail(), user.getFullName()))
                .toList();
    }

    /** Who gets an email if something is wrong in the shop. */
    @GetMapping("/internal/admins")
    public List<String> getAdminIds() {
        return userRepository.findIdsByRole(Role.ADMIN);
    }
}
