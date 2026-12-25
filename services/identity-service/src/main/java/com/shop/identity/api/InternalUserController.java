package com.shop.identity.api;

import com.shop.identity.application.UserRepository;
import com.shop.identity.domain.Role;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** For our other services only. notification-service asks here where to send an email. */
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

    /** Who gets an email if something is wrong in the shop. */
    @GetMapping("/internal/admins")
    public List<String> getAdminIds() {
        return userRepository.findIdsByRole(Role.ADMIN);
    }
}
