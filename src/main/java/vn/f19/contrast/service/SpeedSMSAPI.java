package vn.f19.contrast.service;

import com.fasterxml.jackson.core.JsonProcessingException;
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
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * SpeedSMS API client for sending SMS messages
 */
@Service
public class SpeedSMSAPI {
	private static final Logger logger = LoggerFactory.getLogger(SpeedSMSAPI.class);
	private static final String API_URL = "https://api.speedsms.vn/index.php";
	private static final int DEFAULT_TIMEOUT_SECONDS = 10;
	
	private final HttpClient httpClient;
	private final ObjectMapper objectMapper;
	private final String accessToken;
	@Value("${app.sms.device-id:123}")
	private String smsDeviceId;
	
	/**
	 * SMS types supported by SpeedSMS
	 */
	public static class SmsType {
		public static final int DEVICEID_OTP = 5;
	}
	
	@Autowired
	public SpeedSMSAPI(
			ObjectMapper objectMapper,
			@Value("${app.sms.access-token:3qJw0oM2ws8LUm4H6cujvksttVtpUO9n}") String accessToken) {
		this.objectMapper = objectMapper;
		this.accessToken = accessToken;
		this.httpClient = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(DEFAULT_TIMEOUT_SECONDS))
				.version(HttpClient.Version.HTTP_2)
				.build();
		
		logger.info("SpeedSMS API được khởi tạo với token: {}****", accessToken.substring(0, 4));
	}
	
	/**
	 * Get user account information from SpeedSMS
	 * @return User account information as a JsonNode
	 * @throws IOException If an I/O error occurs
	 */
	public JsonNode getUserInfo() throws IOException {
		try {
			HttpRequest request = createGetRequest("/user/info");
			
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			String responseBody = response.body();
			
			checkResponse(response.statusCode(), responseBody);
			
			logger.debug("Phản hồi thông tin người dùng: {}", responseBody);
			return objectMapper.readTree(responseBody);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("Yêu cầu bị gián đoạn", e);
		}
	}

	public JsonNode sendSMS(String phoneNumber, String content, int type, String deviceId) throws IOException {
		if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
			throw new IllegalArgumentException("Số điện thoại không được để trống");
		}
		
		if (content == null || content.trim().isEmpty()) {
			throw new IllegalArgumentException("Nội dung SMS không được để trống");
		}
		
		try {
			logger.info("Đang gửi SMS đến {}, loại: {}, thiết bị: {}", phoneNumber, type, deviceId);
			
			Map<String, Object> payload = new HashMap<>();
			payload.put("to", new String[] { phoneNumber });
			payload.put("content", content);
			payload.put("type", SmsType.DEVICEID_OTP);
			payload.put("brandname", smsDeviceId);
			
			String jsonPayload = objectMapper.writeValueAsString(payload);
			logger.debug("Nội dung yêu cầu SMS: {}", jsonPayload);
			
			HttpRequest request = createPostRequest("/sms/send", jsonPayload);
			
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			String responseBody = response.body();
			
			checkResponse(response.statusCode(), responseBody);
			
			logger.info("SMS đã gửi thành công đến {}", phoneNumber);
			logger.debug("Phản hồi SMS: {}", responseBody);
			
			return objectMapper.readTree(responseBody);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("Yêu cầu bị gián đoạn", e);
		} catch (JsonProcessingException e) {
			throw new IOException("Không thể chuyển đổi yêu cầu thành JSON", e);
		}
	}

	public JsonNode checkBalance() throws IOException {
		try {
			HttpRequest request = createGetRequest("/user/balance");
			
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			String responseBody = response.body();
			
			checkResponse(response.statusCode(), responseBody);
			
			logger.debug("Phản hồi số dư: {}", responseBody);
			return objectMapper.readTree(responseBody);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("Yêu cầu bị gián đoạn", e);
		}
	}
	
	/**
	 * Create GET request with authorization
	 */
	private HttpRequest createGetRequest(String path) {
		return HttpRequest.newBuilder()
				.uri(URI.create(API_URL + path))
				.header("Authorization", createAuthHeader())
				.header("Accept", "application/json")
				.GET()
				.timeout(Duration.ofSeconds(DEFAULT_TIMEOUT_SECONDS))
				.build();
	}
	
	/**
	 * Create POST request with JSON payload and authorization
	 */
	private HttpRequest createPostRequest(String path, String jsonBody) {
		return HttpRequest.newBuilder()
				.uri(URI.create(API_URL + path))
				.header("Authorization", createAuthHeader())
				.header("Content-Type", "application/json")
				.header("Accept", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
				.timeout(Duration.ofSeconds(DEFAULT_TIMEOUT_SECONDS))
				.build();
	}
	
	/**
	 * Create Basic Auth header with access token
	 */
	private String createAuthHeader() {
		String credentials = accessToken + ":x";
		return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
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
