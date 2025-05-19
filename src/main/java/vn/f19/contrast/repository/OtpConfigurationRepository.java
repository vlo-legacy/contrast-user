package vn.f19.contrast.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.f19.contrast.entity.OtpConfiguration;

import java.util.Optional;

@Repository
public interface OtpConfigurationRepository extends JpaRepository<OtpConfiguration, Long> {
    
    /**
     * Find configuration by key
     * @param key The configuration key
     * @return Optional containing the configuration if found
     */
    Optional<OtpConfiguration> findByKey(String key);
} 