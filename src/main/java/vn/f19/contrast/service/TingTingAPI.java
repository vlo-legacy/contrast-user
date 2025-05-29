package vn.f19.contrast.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * TingTing API client for sending SMS messages
 */
@Service
public class TingTingAPI {
    private static final Logger logger = LoggerFactory.getLogger(TingTingAPI.class);
    private static final String API_URL = "https://v1.tingting.im/api";
    private static final int DEFAULT_TIMEOUT_SECONDS = 10;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    @Value("${app.sms.tingting.sender:TingTing}")
    private String sender;

    @Autowired
    public TingTingAPI(
            ObjectMapper objectMapper,
            @Value("${app.sms.tingting.api-key}") String apiKey) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(DEFAULT_TIMEOUT_SECONDS))
                .version(HttpClient.Version.HTTP_2)
                .build();

        logger.info("TingTing API được khởi tạo với API key: {}****", apiKey.substring(0, 4));
    }

    /**
     * Send SMS message using TingTing API
     * @param to Recipient phone number
     * @param content SMS content
     * @return API response as JsonNode
     * @throws IOException If an I/O error occurs
     */
    public JsonNode sendSMS(String to, String content) throws IOException {
        if (to == null || to.trim().isEmpty()) {
            throw new IllegalArgumentException("Số điện thoại không được để trống");
        }

        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Nội dung SMS không được để trống");
        }

        try {
            logger.info("Đang gửi SMS đến {}, sender: {}", to, sender);

            Map<String, Object> payload = new HashMap<>();
            payload.put("to", to);
            payload.put("content", content);
            payload.put("sender", sender);

            String jsonPayload = objectMapper.writeValueAsString(payload);
            logger.debug("Nội dung yêu cầu SMS: {}", jsonPayload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL + "/sms"))
                    .header("Content-Type", "application/json")
                    .header("apikey", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                    .timeout(Duration.ofSeconds(DEFAULT_TIMEOUT_SECONDS))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            String responseBody = response.body();

            checkResponse(response.statusCode(), responseBody);

            logger.info("SMS đã gửi thành công đến {}", to);
            logger.debug("Phản hồi SMS: {}", responseBody);

            return objectMapper.readTree(responseBody);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Yêu cầu bị gián đoạn", e);
        }
    }

    /**
     * Encode non-ASCII characters to Unicode escape sequences
     */
    private String encodeNonAsciiCharacters(String value) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c > 127) {
                String hex = String.format("%04x", (int) c);
                sb.append("\\u").append(hex);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Check response status and throw appropriate exception
     */
    private void checkResponse(int statusCode, String responseBody) throws IOException {
        if (statusCode != HttpStatus.OK.value()) {
            logger.error("Lỗi API - Trạng thái: {}, Phản hồi: {}", statusCode, responseBody);

            String errorMessage;
            try {
                JsonNode errorNode = objectMapper.readTree(responseBody);
                errorMessage = errorNode.has("message")
                        ? errorNode.get("message").asText()
                        : "Lỗi API không xác định";
            } catch (Exception e) {
                errorMessage = responseBody;
            }

            throw new IOException("Lỗi API: " + errorMessage);
        }
    }
}
