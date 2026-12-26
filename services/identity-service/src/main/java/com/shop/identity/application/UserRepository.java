package com.shop.identity.application;

import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String>, JpaSpecificationExecutor<User> {

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);

    Optional<User> findByIdAndRole(String id, Role role);

    /** Names with a first name or a last name that starts with this letter. */
    @Query("""
            select u.fullName from User u
            where u.role = :role
              and (u.fullName like concat(:letter, '%') or u.fullName like concat('% ', :letter, '%'))
            """)
    List<String> findNamesWith(Role role, String letter, Limit limit);

    @Query("select u.id from User u where u.role = :role")
    List<String> findIdsByRole(Role role);
}
