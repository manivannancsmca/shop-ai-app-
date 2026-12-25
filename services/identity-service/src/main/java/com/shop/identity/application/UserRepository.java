package com.shop.identity.application;

import com.shop.identity.domain.Role;
import com.shop.identity.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);

    Optional<User> findByIdAndRole(String id, Role role);

    @Query("select u.id from User u where u.role = :role")
    List<String> findIdsByRole(Role role);

    // "locate" and not "like", because the "_" in an email has a special meaning in "like"
    @Query("""
            select u from User u
            where u.role = :role
              and (locate(:text, u.email) > 0 or locate(:text, u.fullName) > 0)
              and (:onlyBlocked = false or u.blockedAt is not null)
            """)
    Page<User> search(Role role, String text, boolean onlyBlocked, Pageable pageable);
}
