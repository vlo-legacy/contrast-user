package vn.f19.contrast.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.f19.contrast.entity.OtpEntity;

@Repository
public interface OtpRepository extends JpaRepository<OtpEntity, Long> {
    Optional<OtpEntity> findByPhoneNumberAndOtpCodeAndUsedFalseAndExpiryDateAfter(String phoneNumber, String otpCode, LocalDateTime currentTime);
    Optional<OtpEntity> findByPhoneNumberAndOtpCodeAndUsedTrueAndExpiryDateAfter(String phoneNumber, String otpCode, LocalDateTime currentTime);
    Optional<OtpEntity> findByPhoneNumberAndOtpCodeAndUsedTrue(String phoneNumber, String otpCode);
    Optional<OtpEntity> findByPhoneNumberAndUsedFalseAndExpiryDateAfter(String phoneNumber, LocalDateTime currentTime);
} 