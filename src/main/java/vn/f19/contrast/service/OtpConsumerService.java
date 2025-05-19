package vn.f19.contrast.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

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
    private ObjectMapper objectMapper;
    
    /**
     * Kafka listener for OTP messages
     * @param message The OTP message in JSON format
     */
    @KafkaListener(topics = "${spring.kafka.topic-otp}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeOtpMessage(String message) {
        try {
            logger.info("Đã nhận tin nhắn OTP: {}", message);
            
            // Parse the JSON message
            JsonNode otpData = objectMapper.readTree(message);
            
            // Extract the phone number and OTP code
            String phoneNumber = otpData.get("phoneNumber").asText();
            String otpCode = otpData.get("otpCode").asText();
            
            // Check if message contains deviceId
            String messageDeviceId = deviceId;
            if (otpData.has("deviceId")) {
                messageDeviceId = otpData.get("deviceId").asText();
            }
            
            // Format the message
            String smsContent = "Contrast Coffee mã OTP của bạn là: " + otpCode + ". Mã có hiệu lực trong 5 phút.";
            
            // Send SMS via SpeedSMS API
            JsonNode response = speedSMSAPI.sendSMS(phoneNumber, smsContent, smsType, messageDeviceId);
            
            logger.info("SMS đã gửi đến {}, phản hồi: {}", phoneNumber, response);
            
        } catch (IOException e) {
            logger.error("Lỗi xử lý tin nhắn OTP: {}", e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Lỗi không xác định khi xử lý tin nhắn OTP: {}", e.getMessage(), e);
        }
    }
}