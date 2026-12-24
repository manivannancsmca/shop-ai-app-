package com.shop.governance.application;

import com.shop.governance.domain.AiSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiSettingsRepository extends JpaRepository<AiSettings, Integer> {
}
