package vn.f19.contrast.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.f19.contrast.entity.GlobalOtpCounter;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface GlobalOtpCounterRepository extends JpaRepository<GlobalOtpCounter, Long> {
    
    /**
     * Find the global counter for a specific date
     * @param countDate The date to find the counter for
     * @return Optional containing the counter if found
     */
    Optional<GlobalOtpCounter> findByCountDate(LocalDate countDate);
} 