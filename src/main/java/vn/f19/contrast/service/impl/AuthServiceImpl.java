package vn.f19.contrast.service.impl;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.Random;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.keycloak.representations.idm.UserSessionRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.transaction.annotation.Transactional;

import vn.f19.contrast.dto.*;
import vn.f19.contrast.service.AuthService;
import vn.f19.contrast.service.EmailService;
import vn.f19.contrast.util.JwtUtil;
import vn.f19.contrast.repository.PasswordResetTokenRepository;
import vn.f19.contrast.entity.OtpEntity;
import vn.f19.contrast.repository.OtpRepository;
import vn.f19.contrast.entity.UserDevice;
import vn.f19.contrast.repository.UserDeviceRepository;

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
	private EmailService emailService;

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
	public ResponseDto logout(String refreshToken, String authHeader, String deviceId) {
		String logoutUrl = BASE_URL + "/realms/" + keycloakRealm + "/protocol/openid-connect/logout";

		try {
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

			MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
			map.add("client_id", CLIENT_ID);
			map.add("client_secret", CLIENT_SECRET);

			// Extract access token from Authorization header if present
			String accessToken = null;
			if (authHeader != null && authHeader.startsWith("Bearer ")) {
				accessToken = authHeader.substring(7);
			}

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
	public ResponseDto changePassword(ChangePasswordRequest request, String authHeader) {
		try {
			// Validate request
			if (request.getNewPassword() == null || request.getNewPassword().isEmpty()) {
				return ResponseDto.error("Mật khẩu mới không được để trống !");
			}

			if (!request.getNewPassword().equals(request.getConfirmPassword())) {
				return ResponseDto.error("Mật khẩu mới và xác nhận mật khẩu không trùng khớp !");
			}

			if (authHeader == null || !authHeader.startsWith("Bearer ")) {
				return ResponseDto.error("Không có quyền !");
			}

			String token = authHeader.substring(7);

			String userId = JwtUtil.extractUserId(token, keycloakRealm);
			if (userId == null) {
				return ResponseDto.error("Không có quyền !");
			}

			String username = JwtUtil.extractUsername(token);
			if (username == null) {
				return ResponseDto.error("Không có quyền !");
			}

			if (!validatePassword(username, request.getCurrentPassword())) {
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
			String email = request.getEmail();
			// Validate phone number
			if ((phoneNumber == null || phoneNumber.trim().isEmpty()) &&
					(email == null || email.trim().isEmpty())) {
				return ResponseDto.error("Bạn phải nhập email hoặc số điện thoại !");
			}
			// Create and send OTP
			SendOtpRequest otpRequest = new SendOtpRequest();
			otpRequest.setPhoneNumber(phoneNumber);
			otpRequest.setEmail(email);

			// Gửi OTP
			ResponseDto otpResponse = sendOtp(otpRequest);
			if (otpResponse.getCode() == 200) {
				return ResponseDto.success("Mã OTP đã được gửi đến " +
						(phoneNumber != null ? "số điện thoại của bạn" : "email của bạn"));
			} else {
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
			VerifyOtpRequest verifyRequest = new VerifyOtpRequest();
			verifyRequest.setPhoneNumber(phoneNumber);
			verifyRequest.setOtpCode(otpCode);
			
			ResponseDto verifyResponse = verifyOtp(verifyRequest);
			
			if (verifyResponse.getCode() != 200) {
				// OTP verification failed
				return ResponseDto.error(verifyResponse.getMsg());
			}
			
			// Find user by phone number
			List<UserRepresentation> users = keycloak.realm(keycloakRealm).users().searchByAttributes("phoneNumber:" + phoneNumber);
			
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
			String otpCode = generateOtp();
			LocalDateTime now = LocalDateTime.now();
			LocalDateTime expiryTime = now.plusMinutes(5);

			OtpEntity otpEntity = new OtpEntity();
			otpEntity.setOtpCode(otpCode);
			otpEntity.setCreatedAt(now);
			otpEntity.setExpiryDate(expiryTime);
			otpEntity.setUsed(false);

			SendOtpResponse response = new SendOtpResponse();
			response.setExpiryTimeInMillis(expiryTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());

			if (request.getPhoneNumber() != null && !request.getPhoneNumber().trim().isEmpty()) {
				// Gửi OTP qua SMS
				otpEntity.setPhoneNumber(request.getPhoneNumber());
				otpRepository.save(otpEntity);


				response.setMessage("OTP đã được gửi đến số điện thoại " + request.getPhoneNumber());
			} else if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
				// Gửi OTP qua Email
				otpEntity.setEmail(request.getEmail());
				otpRepository.save(otpEntity);

				emailService.sendOtpEmail(request.getEmail(), otpCode);

				response.setMessage("OTP đã được gửi tới email " + request.getEmail());
			} else {
				return ResponseDto.error("Bạn phải nhập email hoặc số điện thoại !");
			}

			response.setOtpId(otpEntity.getId().toString());
			return ResponseDto.success(response);
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}


	@Transactional
	@Override
	public ResponseDto sendOtpToEmail(SendOtpEmailRequest request) {
		try {
			// Kiểm tra email có hợp lệ không
			if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
				return ResponseDto.error("Email không được để trống !");
			}

			System.out.println("Email nhận OTP: " + request.getEmail()); // In email nhận OTP

			// Generate 6-digit OTP
			String otpCode = generateOtp();
			System.out.println("Mã OTP: " + otpCode); // In mã OTP được tạo ra

			// Set expiry time
			LocalDateTime now = LocalDateTime.now();
			LocalDateTime expiryTime = now.plusMinutes(5);
			System.out.println("Thời gian hết hạn OTP: " + expiryTime); // In thời gian hết hạn OTP

			// Save OTP vào cơ sở dữ liệu
			OtpEntity otpEntity = new OtpEntity();
			otpEntity.setEmail(request.getEmail());
			otpEntity.setOtpCode(otpCode);
			otpEntity.setCreatedAt(now);
			otpEntity.setExpiryDate(expiryTime);
			otpEntity.setUsed(false);

			otpRepository.save(otpEntity);

			// In thông tin OTP đã lưu
			System.out.println("OTP đã được lưu vào cơ sở dữ liệu: " + otpEntity);

			// Gửi email
			emailService.sendOtpEmail(request.getEmail(), otpCode);
			System.out.println("Email OTP đã được gửi đi"); // In khi email đã được gửi

			// Tạo response
			SendOtpResponse response = new SendOtpResponse();
			response.setMessage("OTP đã được gửi tới email " + request.getEmail());
			response.setOtpId(otpEntity.getId().toString());
			response.setExpiryTimeInMillis(expiryTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());

			return ResponseDto.success(response);
		} catch (Exception e) {
			System.out.println("Lỗi khi gửi OTP: " + e.getMessage()); // In lỗi nếu có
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
			if (request.getPhoneNumber() == null && request.getEmail() == null) {
				VerifyOtpResponse response = new VerifyOtpResponse(false, "Số điện thoại hoặc email không được để trống !");
				return ResponseDto.success(response);
			}

			if (request.getOtpCode() == null || request.getOtpCode().trim().isEmpty()) {
				VerifyOtpResponse response = new VerifyOtpResponse(false, "Mã OTP không được để trống !");
				return ResponseDto.success(response);
			}
			
			// Check if OTP is valid
			Optional<OtpEntity> otpOptional;

			// Nếu có số điện thoại, kiểm tra OTP cho số điện thoại
			if (request.getPhoneNumber() != null && !request.getPhoneNumber().trim().isEmpty()) {
				otpOptional = otpRepository.findByPhoneNumberAndOtpCodeAndUsedFalseAndExpiryDateAfter(
						request.getPhoneNumber(),
						request.getOtpCode(),
						LocalDateTime.now()
				);
			}

			else {
				otpOptional = otpRepository.findByEmailAndOtpCodeAndUsedFalseAndExpiryDateAfter(
						request.getEmail(),
						request.getOtpCode(),
						LocalDateTime.now()
				);
			}

			// Nếu OTP không hợp lệ hoặc đã hết hạn
			if (otpOptional.isEmpty()) {
				VerifyOtpResponse response = new VerifyOtpResponse(false, "Mã OTP không hợp lệ hoặc đã hết hạn !");
				return ResponseDto.success(response);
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
}
