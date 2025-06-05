package vn.f19.contrast.service.impl;

import java.util.List;
import java.util.HashMap;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Random;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.keycloak.representations.idm.UserSessionRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;

import vn.f19.contrast.constant.OTPType;
import vn.f19.contrast.dto.ChangePasswordRequest;
import vn.f19.contrast.dto.LoginRequest;
import vn.f19.contrast.dto.LoginResponse;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.service.AuthService;
import vn.f19.contrast.util.JwtUtil;
import vn.f19.contrast.dto.ForgotPasswordRequest;
import vn.f19.contrast.dto.ResetPasswordRequest;
import vn.f19.contrast.entity.PasswordResetToken;
import vn.f19.contrast.repository.PasswordResetTokenRepository;
import vn.f19.contrast.dto.SendOtpRequest;
import vn.f19.contrast.dto.SendOtpResponse;
import vn.f19.contrast.entity.OtpEntity;
import vn.f19.contrast.repository.OtpRepository;
import vn.f19.contrast.dto.VerifyOtpRequest;
import vn.f19.contrast.dto.VerifyOtpResponse;
import vn.f19.contrast.entity.UserDevice;
import vn.f19.contrast.repository.UserDeviceRepository;
import vn.f19.contrast.service.IAuthenticationFacade;
import vn.f19.contrast.dto.CurrentUserDto;
import org.springframework.kafka.core.KafkaTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AuthServiceImpl implements AuthService {

	@Value("${keycloak.auth-server-url}")
	private String BASE_URL;
	@Value("${keycloak.token-path}")
	private String TOKEN_PATH;
	@Value("${keycloak.clientSecret}")
	private String CLIENT_SECRET;
	@Value("${keycloak.grant-type}")
	private String GRANT_TYPE;
	@Value("${keycloak.clientId}")
	private String CLIENT_ID;

	@Value("${keycloak.realm}")
	private String keycloakRealm;
	@Value("${keycloak.max-concurent-sessions}")
	private int maxConcurentSessions;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private Keycloak keycloak;


	@Autowired
	private PasswordResetTokenRepository passwordResetTokenRepository;

	@Autowired
	private OtpRepository otpRepository;

	@Autowired
	private UserDeviceRepository userDeviceRepository;

	@Autowired
	private IAuthenticationFacade authenticationFacade;

	@Value("${spring.kafka.topic-otp:topic-otp}")
	private String topicOtp;

	@Autowired
	private KafkaTemplate<String, String> kafkaTemplate;

	@Autowired
	private ObjectMapper objectMapper;

	@Override
	public ResponseDto login(LoginRequest request) {
		if (getActiveSessionsCount(request.getUsername()) >= maxConcurentSessions) {
			// return ResponseDto.error("Maximum concurrent sessions reached");
		}

		String tokenUrl = BASE_URL.concat(TOKEN_PATH);
		try {
			HttpEntity<MultiValueMap<String, String>> httpEntity = createLoginRequest(request.getUsername(),
					request.getPassword(), CLIENT_ID, CLIENT_SECRET, GRANT_TYPE, request.isRememberMe());

			ResponseEntity<LoginResponse> loginResponse = restTemplate.postForEntity(tokenUrl, httpEntity,
					LoginResponse.class);
			
			LoginResponse response = loginResponse.getBody();
			
			// Handle mobile device registration if deviceId is provided
			if (request.getDeviceId() != null && !request.getDeviceId().trim().isEmpty()) {
				// Get user ID from Keycloak
				List<UserRepresentation> users = keycloak.realm(keycloakRealm).users().search(request.getUsername());
				if (!users.isEmpty()) {
					String userId = users.get(0).getId();
					
					// Check if device is already registered for this user
					Optional<UserDevice> existingDevice = userDeviceRepository.findByUserIdAndDeviceId(userId, request.getDeviceId());
					
					if (existingDevice.isPresent()) {
						// Update existing device
						UserDevice device = existingDevice.get();
						device.setFcmToken(request.getFcmToken());
						device.setPlatform(request.getPlatform());
						device.setActive(true);
						device.setLastLoginDate(LocalDateTime.now());
						device.setUpdatedAt(LocalDateTime.now());
						userDeviceRepository.save(device);
						response.setDeviceRegistered(true);
					} else {
						// Register new device
						UserDevice newDevice = new UserDevice();
						newDevice.setUserId(userId);
						newDevice.setDeviceId(request.getDeviceId());
						newDevice.setFcmToken(request.getFcmToken());
						newDevice.setPlatform(request.getPlatform());
						newDevice.setActive(true);
						newDevice.setLastLoginDate(LocalDateTime.now());
						newDevice.setCreatedAt(LocalDateTime.now());
						userDeviceRepository.save(newDevice);
						response.setDeviceRegistered(true);
					}
				}
			}
			
			return ResponseDto.success(response);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseDto.error("Sai tài khoản hoặc mật khẩu !");
		}
	}

	private HttpEntity<MultiValueMap<String, String>> createLoginRequest(String username, String password,
			String clientId, String clientSecret, String grantType, boolean rememberMe) {

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

		MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
		map.add("username", username);
		map.add("password", password);
		map.add("client_id", clientId);
		map.add("client_secret", clientSecret);
		map.add("grant_type", grantType);

		if (rememberMe) {
			map.add("scope", "offline_access");
			map.add("remember_me", "true");
		}

		return new HttpEntity<>(map, headers);
	}

	private int getActiveSessionsCount(String username) {
		try {
			List<UserRepresentation> getUser = keycloak.realm(keycloakRealm).users().search(username);
			if (getUser.isEmpty()) {
				return 0;
			}
			String userId = getUser.get(0).getId();

			List<UserSessionRepresentation> sessions = keycloak.realm(keycloakRealm).users().get(userId)
					.getUserSessions();
			return sessions.size();
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}
	}

	@Override
	public ResponseDto logout(String refreshToken, String deviceId) {
		String logoutUrl = BASE_URL + "/realms/" + keycloakRealm + "/protocol/openid-connect/logout";

		try {
			// Get JWT token from authentication facade
			Authentication authentication = authenticationFacade.getAuthentication();
			String accessToken = null;
			
			if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
				Jwt jwt = (Jwt) authentication.getPrincipal();
				accessToken = jwt.getTokenValue();
			}

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

			MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
			map.add("client_id", CLIENT_ID);
			map.add("client_secret", CLIENT_SECRET);

			// Add tokens to the request
			if (accessToken != null) {
				map.add("token", accessToken);
				map.add("token_type_hint", "access_token");
			}

			if (refreshToken != null && !refreshToken.isEmpty()) {
				// If both tokens are provided, prioritize refresh token for logout
				// as it will invalidate the entire session
				map.add("refresh_token", refreshToken);
			}

			HttpEntity<MultiValueMap<String, String>> httpEntity = new HttpEntity<>(map, headers);
			restTemplate.postForEntity(logoutUrl, httpEntity, String.class);

			// Optionally, you can also call the token revocation endpoint
			revokeToken(accessToken, refreshToken);
			
			// If deviceId is provided, mark it as inactive
			if (deviceId != null && !deviceId.trim().isEmpty() && accessToken != null) {
				try {
					// Extract user info from the access token
					String userId = JwtUtil.extractUserId(accessToken, keycloakRealm);
					if (userId != null) {
						Optional<UserDevice> device = userDeviceRepository.findByUserIdAndDeviceId(userId, deviceId);
						if (device.isPresent()) {
							UserDevice userDevice = device.get();
							userDevice.setActive(false);
							userDevice.setUpdatedAt(LocalDateTime.now());
							userDeviceRepository.save(userDevice);
						}
					}
				} catch (Exception e) {
					// Log the error but don't fail the entire logout process
					System.err.println("Error updating device status: " + e.getMessage());
				}
			}

			return ResponseDto.success("Đăng xuất thành công !");
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	private void revokeToken(String accessToken, String refreshToken) {
		String revocationUrl = BASE_URL + "/realms/" + keycloakRealm + "/protocol/openid-connect/revoke";

		try {
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

			// First revoke the access token if available
			if (accessToken != null && !accessToken.isEmpty()) {
				MultiValueMap<String, String> accessTokenMap = new LinkedMultiValueMap<>();
				accessTokenMap.add("client_id", CLIENT_ID);
				accessTokenMap.add("client_secret", CLIENT_SECRET);
				accessTokenMap.add("token", accessToken);
				accessTokenMap.add("token_type_hint", "access_token");

				HttpEntity<MultiValueMap<String, String>> accessTokenEntity = new HttpEntity<>(accessTokenMap, headers);
				restTemplate.postForEntity(revocationUrl, accessTokenEntity, String.class);
			}

			// Then revoke the refresh token if available
			if (refreshToken != null && !refreshToken.isEmpty()) {
				MultiValueMap<String, String> refreshTokenMap = new LinkedMultiValueMap<>();
				refreshTokenMap.add("client_id", CLIENT_ID);
				refreshTokenMap.add("client_secret", CLIENT_SECRET);
				refreshTokenMap.add("token", refreshToken);
				refreshTokenMap.add("token_type_hint", "refresh_token");

				HttpEntity<MultiValueMap<String, String>> refreshTokenEntity = new HttpEntity<>(refreshTokenMap,
						headers);
				restTemplate.postForEntity(revocationUrl, refreshTokenEntity, String.class);
			}
		} catch (Exception e) {
			// Log the error but don't fail the entire logout process
			System.err.println("Lỗi: " + e.getMessage());
		}
	}

	@Override
	public ResponseDto refreshToken(String refreshToken, String deviceId) {
		String tokenUrl = BASE_URL.concat(TOKEN_PATH);
		try {
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

			MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
			map.add("client_id", CLIENT_ID);
			map.add("client_secret", CLIENT_SECRET);
			map.add("grant_type", "refresh_token");
			map.add("refresh_token", refreshToken);

			HttpEntity<MultiValueMap<String, String>> httpEntity = new HttpEntity<>(map, headers);
			ResponseEntity<LoginResponse> loginResponse = restTemplate.postForEntity(tokenUrl, httpEntity,
					LoginResponse.class);
			
			LoginResponse response = loginResponse.getBody();
			
			// Handle device registration status if deviceId is provided
			if (deviceId != null && !deviceId.trim().isEmpty()) {
				try {
					// Extract user info from the access token
					String accessToken = response.getAccess_token();
					String userId = JwtUtil.extractUserId(accessToken, keycloakRealm);
					
					if (userId != null) {
						// Check if device is already registered for this user
						Optional<UserDevice> existingDevice = userDeviceRepository.findByUserIdAndDeviceId(userId, deviceId);
						
						if (existingDevice.isPresent()) {
							// Update existing device's last login date
							UserDevice device = existingDevice.get();
							device.setActive(true);
							device.setLastLoginDate(LocalDateTime.now());
							device.setUpdatedAt(LocalDateTime.now());
							userDeviceRepository.save(device);
							response.setDeviceRegistered(true);
						} else {
							// Device not found - this shouldn't typically happen during refresh
							// but we'll handle it by setting deviceRegistered to false
							response.setDeviceRegistered(false);
						}
					}
				} catch (Exception e) {
					// Log the error but don't fail the token refresh process
					System.err.println("Error updating device status during token refresh: " + e.getMessage());
				}
			}

			return ResponseDto.success(response);
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}


	private boolean validatePassword(String username, String password) {
		try {
			String tokenUrl = BASE_URL.concat(TOKEN_PATH);

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

			MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
			map.add("username", username);
			map.add("password", password);
			map.add("client_id", CLIENT_ID);
			map.add("client_secret", CLIENT_SECRET);
			map.add("grant_type", "password");

			HttpEntity<MultiValueMap<String, String>> httpEntity = new HttpEntity<>(map, headers);

			restTemplate.postForEntity(tokenUrl, httpEntity, Object.class);
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	@Override
	public ResponseDto changePassword(ChangePasswordRequest request) {
		try {
			// Get user ID from authentication facade
			CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
			String userId = currentUser.getId();
			
			// Validate request
			if (request.getNewPassword() == null || request.getNewPassword().isEmpty()) {
				return ResponseDto.error("Mật khẩu mới không được để trống !");
			}

			if (!request.getNewPassword().equals(request.getConfirmPassword())) {
				return ResponseDto.error("Mật khẩu mới và xác nhận mật khẩu không trùng khớp !");
			}

			if (!validatePassword(currentUser.getUsername(), request.getCurrentPassword())) {
				return ResponseDto.error("Mật khẩu hiện tại không chính xác !");
			}

			CredentialRepresentation credential = new CredentialRepresentation();
			credential.setType(CredentialRepresentation.PASSWORD);
			credential.setValue(request.getNewPassword());
			credential.setTemporary(false);

			keycloak.realm(keycloakRealm).users().get(userId).resetPassword(credential);

			// Set the passwordChanged attribute to true to indicate that the user has
			// changed their password
			UserRepresentation user = keycloak.realm(keycloakRealm).users().get(userId).toRepresentation();
			if (user.getAttributes() == null) {
				user.setAttributes(new java.util.HashMap<>());
			}
			user.getAttributes().put("passwordChanged", java.util.List.of("true"));
			keycloak.realm(keycloakRealm).users().get(userId).update(user);

			return ResponseDto.success("Đổi mật khẩu thành công !");
		} catch (Exception e) {
			return ResponseDto.error("Lỗi : " + e.getMessage());
		}
	}

	@Override
	@Transactional
	public ResponseDto forgotPassword(ForgotPasswordRequest request) {
		try {
			String phoneNumber = request.getPhoneNumber();
			
			// Validate phone number
			if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
				return ResponseDto.error("Số điện thoại không được để trống !");
			}
			List<UserRepresentation> users =keycloak.realm(keycloakRealm)
					.users()
					.search(phoneNumber, 0, 1);
			if (users.isEmpty()) {
				return ResponseDto.error("Không tìm thấy tài khoản với số điện thoại này");
			}
			
			// Create and send OTP
			SendOtpRequest otpRequest = new SendOtpRequest(phoneNumber, OTPType.FORGOT_PASSWORD);
			ResponseDto otpResponse = sendOtp(otpRequest);
			
			if (otpResponse.getCode() == 200) {
				return ResponseDto.success("Mã OTP đã được gửi đến số điện thoại của bạn");
			} else {
				// If there was an error sending OTP, return the error
				return ResponseDto.error(otpResponse.getMsg());
			}
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	@Override
	@Transactional
	public ResponseDto resetPassword(ResetPasswordRequest request) {
		try {
			String phoneNumber = request.getPhoneNumber();
			String otpCode = request.getOtpCode();
			String newPassword = request.getNewPassword();
			String confirmPassword = request.getConfirmPassword();

			// Validate inputs
			if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
				return ResponseDto.error("Số điện thoại không được để trống");
			}

			if (otpCode == null || otpCode.trim().isEmpty()) {
				return ResponseDto.error("Mã OTP không được để trống");
			}

			if (newPassword == null || newPassword.trim().isEmpty()) {
				return ResponseDto.error("Mật khẩu mới không được để trống");
			}

			if (!newPassword.equals(confirmPassword)) {
				return ResponseDto.error("Mật khẩu mới và xác nhận mật khẩu không trùng khớp");
			}

			// Verify OTP
//			VerifyOtpRequest verifyRequest = new VerifyOtpRequest();
//			verifyRequest.setPhoneNumber(phoneNumber);
//			verifyRequest.setOtpCode(otpCode);
//
//			ResponseDto verifyResponse = verifyOtp(verifyRequest);
//
//			if (verifyResponse.getCode() != 200) {
//				// OTP verification failed
//				return ResponseDto.error(verifyResponse.getMsg());
//			}
			// Verify OTP if provided
			if (request.getOtpCode() != null && !request.getOtpCode().isEmpty()) {
//				Optional<OtpEntity> otpOptional = otpRepository.findByPhoneNumberAndOtpCodeAndUsedTrue(
//						request.getPhoneNumber(),
//						request.getOtpCode()
//				);
				Optional<OtpEntity> otpOptional = otpRepository.findByPhoneNumberAndOtpCodeAndUsedTrueAndExpiryDateAfter(
						request.getPhoneNumber(),
						request.getOtpCode(),
						LocalDateTime.now()
				);

				if (otpOptional.isEmpty()) {
					return ResponseDto.error("Mã OTP không hợp lệ hoặc đã hết hạn");
				}

				OtpEntity otp = otpOptional.get();
				otp.setUsed(true);
				otpRepository.save(otp);
			}
			
			// Find user by phone number
			//List<UserRepresentation> users = keycloak.realm(keycloakRealm).users().searchByAttributes("phoneNumber:" + phoneNumber);
			List<UserRepresentation> users =keycloak.realm(keycloakRealm)
					.users()
					.search(phoneNumber, 0, 1);
			if (users.isEmpty()) {
				return ResponseDto.error("Không tìm thấy tài khoản với số điện thoại này");
			}
			
			// Reset password for the user
			UserRepresentation user = users.get(0);
			String userId = user.getId();
			
			CredentialRepresentation credential = new CredentialRepresentation();
			credential.setType(CredentialRepresentation.PASSWORD);
			credential.setValue(newPassword);
			credential.setTemporary(false);
			
			keycloak.realm(keycloakRealm).users().get(userId).resetPassword(credential);
			
			// Mark the user's password as changed
			if (user.getAttributes() == null) {
				user.setAttributes(new java.util.HashMap<>());
			}
			user.getAttributes().put("passwordChanged", java.util.List.of("true"));
			keycloak.realm(keycloakRealm).users().get(userId).update(user);
			
			return ResponseDto.success("Đặt lại mật khẩu thành công");
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	@Override
	@Transactional
	public ResponseDto sendOtp(SendOtpRequest request) {
		try {
			// Validate phone number
			if (request.getPhoneNumber() == null || request.getPhoneNumber().trim().isEmpty()) {
				return ResponseDto.error("Số điện thoại không được để trống !");
			}

			if(!OTPType.FORGOT_PASSWORD.equals(request.getType())) {
				// Check if phone number is already registered
				List<UserRepresentation> existingUsersByUsername = keycloak.realm(keycloakRealm).users().search(request.getPhoneNumber());

				if (!existingUsersByUsername.isEmpty()) {
					return ResponseDto.error("Số điện thoại đã được đăng ký!");
				}
			}
			
			// Check for existing unexpired OTP
			Optional<OtpEntity> existingOtp = otpRepository.findByPhoneNumberAndUsedFalseAndExpiryDateAfter(
				request.getPhoneNumber(),
				LocalDateTime.now()
			);
			
			if (existingOtp.isPresent()) {
				return ResponseDto.error("Mã OTP đã được gửi đến số điện thoại " + request.getPhoneNumber() + ". Vui lòng đợi hết thời gian chờ.");
			}
			
			// Generate 6-digit OTP
			String otpCode = generateOtp();
			
			// Set OTP expiry time (5 minutes from now)
			LocalDateTime now = LocalDateTime.now();
			LocalDateTime expiryTime = now.plusMinutes(5);
			
			// Save OTP to database
			OtpEntity otpEntity = new OtpEntity();
			otpEntity.setPhoneNumber(request.getPhoneNumber());
			otpEntity.setOtpCode(otpCode);
			otpEntity.setCreatedAt(now);
			otpEntity.setExpiryDate(expiryTime);
			otpEntity.setUsed(false);
			
			otpRepository.save(otpEntity);
			
			// Send OTP to Kafka queue
			try {
				// Create OTP message payload
				HashMap<String, Object> otpMessage = new HashMap<>();
				otpMessage.put("phoneNumber", request.getPhoneNumber());
				otpMessage.put("otpCode", otpCode);
				otpMessage.put("expiryTime", expiryTime);
				
				// Convert to JSON string
				String otpMessageJson = objectMapper.writeValueAsString(otpMessage);
				
				// Send to Kafka topic
				kafkaTemplate.send(topicOtp, request.getPhoneNumber(), otpMessageJson);
				
				System.out.println("OTP sent to Kafka queue: " + otpMessageJson);
			} catch (Exception e) {
				System.err.println("Error sending OTP to Kafka queue: " + e.getMessage());
				// Continue execution even if Kafka sending fails
			}
			
			// Create response
			SendOtpResponse response = new SendOtpResponse();
			response.setMessage("OTP gửi thành công đến số điện thoại " + request.getPhoneNumber());
			response.setOtpId(otpEntity.getId().toString());
			response.setExpiryTimeInMillis(expiryTime.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
			
			return ResponseDto.success(response);
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}
	
	private String generateOtp() {
		// Generate a random 6-digit number
		Random random = new Random();
		int otp = 100000 + random.nextInt(900000);
		return String.valueOf(otp);
	}

	@Override
	@Transactional
	public ResponseDto verifyOtp(VerifyOtpRequest request) {
		try {
			// Validate phone number and OTP
			if (request.getPhoneNumber() == null || request.getPhoneNumber().trim().isEmpty()) {
				return ResponseDto.error("Số điện thoại không được để trống !");
			}
			
			if (request.getOtpCode() == null || request.getOtpCode().trim().isEmpty()) {
				return ResponseDto.error("Mã OTP không được để trống !");
			}
			// Check if OTP is valid
			Optional<OtpEntity> otpOptional = otpRepository.findByPhoneNumberAndOtpCodeAndUsedFalseAndExpiryDateAfter(
					request.getPhoneNumber(), 
					request.getOtpCode(), 
					LocalDateTime.now()
			);
			
			if (otpOptional.isEmpty()) {
				return ResponseDto.error("Mã OTP không hợp lệ hoặc đã hết hạn !");
			}
			
			// Mark OTP as used
			OtpEntity otp = otpOptional.get();
			otp.setUsed(true);
			otpRepository.save(otp);
			
			// OTP is valid
			VerifyOtpResponse response = new VerifyOtpResponse(true, "Xác thực OTP thành công !");
			return ResponseDto.success(response);
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	@Override
	public ResponseDto getFcmToken(String userId) {
		try {
			// Get all active devices for the user
			List<UserDevice> userDevices = userDeviceRepository.findByUserIdAndActive(userId, true);
			
			if (userDevices.isEmpty()) {
				return ResponseDto.error("Không tìm thấy thiết bị nào được đăng ký cho người dùng này");
			}
			
			// Create a list to hold all FCM tokens
			List<String> fcmTokens = new java.util.ArrayList<>();
			for (UserDevice device : userDevices) {
				if (device.getFcmToken() != null && !device.getFcmToken().isEmpty()) {
					fcmTokens.add(device.getFcmToken());
				}
			}
			
			if (fcmTokens.isEmpty()) {
				return ResponseDto.error("Không tìm thấy FCM token nào cho người dùng này");
			}
			
			return ResponseDto.success(fcmTokens);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseDto.error("Lỗi khi lấy FCM token: " + e.getMessage());
		}
	}
}
