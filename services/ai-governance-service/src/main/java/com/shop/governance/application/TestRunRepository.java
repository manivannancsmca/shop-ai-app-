package com.shop.governance.application;

import com.shop.governance.domain.TestRun;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestRunRepository extends JpaRepository<TestRun, Long> {

    List<TestRun> findTop20ByOrderByIdDesc();

    Optional<TestRun> findFirstByOrderByIdDesc();

    /** Loads the results too. */
    @EntityGraph(attributePaths = "results")
    Optional<TestRun> findWithResultsById(Long id);
}
