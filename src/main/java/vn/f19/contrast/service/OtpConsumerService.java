package vn.f19.contrast.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.f19.contrast.entity.GlobalOtpCounter;
import vn.f19.contrast.entity.OtpDailyCounter;
import vn.f19.contrast.repository.GlobalOtpCounterRepository;
import vn.f19.contrast.repository.OtpDailyCounterRepository;

import java.io.IOException;
import java.time.LocalDate;

/**
 * Kafka consumer service for OTP messages
 * Listens to the OTP topic and sends SMS using SpeedSMSAPI
 */
@Service
public class OtpConsumerService {

    private static final Logger logger = LoggerFactory.getLogger(OtpConsumerService.class);
    
    @Value("${app.sms.device-id:CONTRAST}")
    private String deviceId;
    
    @Value("${app.sms.type:5}")
    private int smsType;
    
    @Autowired
    private SpeedSMSAPI speedSMSAPI;

    @Autowired
    private TingTingAPI tingTingAPI;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private OtpDailyCounterRepository otpDailyCounterRepository;
    
    @Autowired
    private GlobalOtpCounterRepository globalOtpCounterRepository;
    
    @Autowired
    private OtpConfigurationService otpConfigurationService;
    
    /**
     * Kafka listener for OTP messages
     * @param message The OTP message in JSON format
     */
    @KafkaListener(topics = "${spring.kafka.topic-otp}", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void consumeOtpMessage(String message) {
        try {
            logger.info("Đã nhận tin nhắn OTP: {}", message);
            
            // Parse the JSON message
            JsonNode otpData = objectMapper.readTree(message);
            
            // Extract the phone number and OTP code
            String phoneNumber = otpData.get("phoneNumber").asText();
            String otpCode = otpData.get("otpCode").asText();
            
            // Get the limits from the database
            int perPhoneLimit = otpConfigurationService.getDailyLimitPerPhone();
            int globalLimit = otpConfigurationService.getGlobalDailyLimit();
            
            LocalDate today = LocalDate.now();
            
            // Check if the global daily limit has been reached
            GlobalOtpCounter globalCounter = getOrCreateGlobalCounter(today);
            if (globalCounter.getCount() >= globalLimit) {
                logger.warn("Đã đạt giới hạn gửi OTP toàn cục hàng ngày ({}/{}). Bỏ qua tin nhắn OTP.", 
                        globalCounter.getCount(), globalLimit);
                return;
            }
            
            // Check if the daily limit has been reached for this phone number
            OtpDailyCounter phoneCounter = getOrCreatePhoneCounter(phoneNumber, today);
            if (phoneCounter.getCount() >= perPhoneLimit) {
                logger.warn("Đã đạt giới hạn gửi OTP hàng ngày ({}/{}) cho số điện thoại: {}", 
                        phoneCounter.getCount(), perPhoneLimit, phoneNumber);
                return;
            }
            
            // Check if message contains deviceId
            String messageDeviceId = deviceId;
            if (otpData.has("deviceId")) {
                messageDeviceId = otpData.get("deviceId").asText();
            }
            
            // Format the message
            //String smsContent = "Contrast Coffee mã OTP của bạn là: " + otpCode + ".Mã có hiệu lực trong 5 phút.";
            String smsContent = "[TING TING] Ma OTP cua ban la " + otpCode + ". #tingting.dev";
            
            // Send SMS via SpeedSMS API
            //JsonNode response = speedSMSAPI.sendSMS(phoneNumber, smsContent, smsType, messageDeviceId);
            JsonNode response = tingTingAPI.sendSMS(phoneNumber, smsContent);
            
            // Increment the counters only if message was sent successfully
            phoneCounter.incrementCount();
            globalCounter.incrementCount();
            
            otpDailyCounterRepository.save(phoneCounter);
            globalOtpCounterRepository.save(globalCounter);
            
            logger.info("SMS đã gửi đến {}, phản hồi: {} (Số điện thoại: {}/{}, Toàn cục: {}/{})", 
                    phoneNumber, response, phoneCounter.getCount(), perPhoneLimit, 
                    globalCounter.getCount(), globalLimit);
            
        } catch (IOException e) {
            logger.error("Lỗi xử lý tin nhắn OTP: {}", e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Lỗi không xác định khi xử lý tin nhắn OTP: {}", e.getMessage(), e);
        }
    }
    
    /**
     * Get the counter for a specific phone number and date, or create a new one if it doesn't exist
     * @param phoneNumber The phone number
     * @param date The date to get the counter for
     * @return The counter
     */
    private OtpDailyCounter getOrCreatePhoneCounter(String phoneNumber, LocalDate date) {
        return otpDailyCounterRepository.findByPhoneNumberAndCountDate(phoneNumber, date)
                .orElseGet(() -> {
                    OtpDailyCounter newCounter = new OtpDailyCounter(phoneNumber, date);
                    return otpDailyCounterRepository.save(newCounter);
                });
    }
    
    /**
     * Get the global counter for a specific date, or create a new one if it doesn't exist
     * @param date The date to get the counter for
     * @return The global counter
     */
    private GlobalOtpCounter getOrCreateGlobalCounter(LocalDate date) {
        return globalOtpCounterRepository.findByCountDate(date)
                .orElseGet(() -> {
                    GlobalOtpCounter newCounter = new GlobalOtpCounter(date);
                    return globalOtpCounterRepository.save(newCounter);
                });
    }
}