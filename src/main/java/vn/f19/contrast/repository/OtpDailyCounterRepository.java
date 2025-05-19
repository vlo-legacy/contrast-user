package vn.f19.contrast.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.f19.contrast.entity.OtpDailyCounter;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface OtpDailyCounterRepository extends JpaRepository<OtpDailyCounter, Long> {
    
    /**
     * Find the counter for a specific phone number and date
     * @param phoneNumber The phone number
     * @param countDate The date to find the counter for
     * @return Optional containing the counter if found
     */
    Optional<OtpDailyCounter> findByPhoneNumberAndCountDate(String phoneNumber, LocalDate countDate);
} 