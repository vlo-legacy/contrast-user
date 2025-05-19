package vn.f19.contrast.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.f19.contrast.entity.OtpConfiguration;
import vn.f19.contrast.repository.OtpConfigurationRepository;

import java.util.Optional;

@Service
public class OtpConfigurationService {
    
    private static final Logger logger = LoggerFactory.getLogger(OtpConfigurationService.class);
    
    public static final String DAILY_LIMIT_PER_PHONE_KEY = "otp.daily.limit.per.phone";
    public static final String GLOBAL_DAILY_LIMIT_KEY = "otp.daily.limit.global";
    public static final int DEFAULT_DAILY_LIMIT_PER_PHONE = 10;
    public static final int DEFAULT_GLOBAL_DAILY_LIMIT = 1000;
    
    @Value("${app.sms.daily-limit.per-phone:10}")
    private int configuredDailyLimitPerPhone;
    
    @Value("${app.sms.daily-limit.global:1000}")
    private int configuredGlobalDailyLimit;
    
    @Autowired
    private OtpConfigurationRepository otpConfigurationRepository;
    
    @PostConstruct
    @Transactional
    public void initDefaultConfigurations() {
        // Initialize the per-phone daily limit configuration if it doesn't exist
        Optional<OtpConfiguration> perPhoneLimitConfig = otpConfigurationRepository.findByKey(DAILY_LIMIT_PER_PHONE_KEY);
        
        if (perPhoneLimitConfig.isEmpty()) {
            OtpConfiguration config = new OtpConfiguration(
                DAILY_LIMIT_PER_PHONE_KEY,
                String.valueOf(configuredDailyLimitPerPhone),
                "Giới hạn số lượng OTP được gửi mỗi ngày cho mỗi số điện thoại"
            );
            otpConfigurationRepository.save(config);
            logger.info("Đã khởi tạo cấu hình giới hạn OTP hàng ngày cho mỗi số điện thoại: {}", configuredDailyLimitPerPhone);
        }
        
        // Initialize the global daily limit configuration if it doesn't exist
        Optional<OtpConfiguration> globalLimitConfig = otpConfigurationRepository.findByKey(GLOBAL_DAILY_LIMIT_KEY);
        
        if (globalLimitConfig.isEmpty()) {
            OtpConfiguration config = new OtpConfiguration(
                GLOBAL_DAILY_LIMIT_KEY,
                String.valueOf(configuredGlobalDailyLimit),
                "Giới hạn tổng số OTP được gửi mỗi ngày trên toàn hệ thống"
            );
            otpConfigurationRepository.save(config);
            logger.info("Đã khởi tạo cấu hình giới hạn OTP hàng ngày toàn cục: {}", configuredGlobalDailyLimit);
        }
    }
    
    /**
     * Get the daily OTP limit per phone number
     * @return The daily limit per phone number
     */
    @Transactional(readOnly = true)
    public int getDailyLimitPerPhone() {
        return otpConfigurationRepository.findByKey(DAILY_LIMIT_PER_PHONE_KEY)
                .map(config -> {
                    Integer value = config.getValueAsInteger();
                    return value != null ? value : DEFAULT_DAILY_LIMIT_PER_PHONE;
                })
                .orElse(DEFAULT_DAILY_LIMIT_PER_PHONE);
    }
    
    /**
     * Get the global daily OTP limit for all phone numbers
     * @return The global daily limit
     */
    @Transactional(readOnly = true)
    public int getGlobalDailyLimit() {
        return otpConfigurationRepository.findByKey(GLOBAL_DAILY_LIMIT_KEY)
                .map(config -> {
                    Integer value = config.getValueAsInteger();
                    return value != null ? value : DEFAULT_GLOBAL_DAILY_LIMIT;
                })
                .orElse(DEFAULT_GLOBAL_DAILY_LIMIT);
    }
    
    /**
     * Update the daily OTP limit per phone number
     * @param newLimit The new daily limit per phone number
     */
    @Transactional
    public void updateDailyLimitPerPhone(int newLimit) {
        if (newLimit < 1) {
            throw new IllegalArgumentException("Giới hạn phải là số dương");
        }
        
        OtpConfiguration config = otpConfigurationRepository.findByKey(DAILY_LIMIT_PER_PHONE_KEY)
                .orElseGet(() -> new OtpConfiguration(
                    DAILY_LIMIT_PER_PHONE_KEY,
                    String.valueOf(DEFAULT_DAILY_LIMIT_PER_PHONE),
                    "Giới hạn số lượng OTP được gửi mỗi ngày cho mỗi số điện thoại"
                ));
        
        config.setValue(String.valueOf(newLimit));
        otpConfigurationRepository.save(config);
        logger.info("Đã cập nhật giới hạn OTP hàng ngày cho mỗi số điện thoại: {}", newLimit);
    }
    
    /**
     * Update the global daily OTP limit
     * @param newLimit The new global daily limit
     */
    @Transactional
    public void updateGlobalDailyLimit(int newLimit) {
        if (newLimit < 1) {
            throw new IllegalArgumentException("Giới hạn phải là số dương");
        }
        
        OtpConfiguration config = otpConfigurationRepository.findByKey(GLOBAL_DAILY_LIMIT_KEY)
                .orElseGet(() -> new OtpConfiguration(
                    GLOBAL_DAILY_LIMIT_KEY,
                    String.valueOf(DEFAULT_GLOBAL_DAILY_LIMIT),
                    "Giới hạn tổng số OTP được gửi mỗi ngày trên toàn hệ thống"
                ));
        
        config.setValue(String.valueOf(newLimit));
        otpConfigurationRepository.save(config);
        logger.info("Đã cập nhật giới hạn OTP hàng ngày toàn cục: {}", newLimit);
    }
} 