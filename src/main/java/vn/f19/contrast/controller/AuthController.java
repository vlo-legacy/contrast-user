package vn.f19.contrast.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.f19.contrast.dto.*;
import vn.f19.contrast.service.AuthService;

@RestController
@RequestMapping("/v1/auth")
public class AuthController {

	private static final Logger log = LoggerFactory.getLogger(AuthController.class);

	@Autowired
	private AuthService authService;

	@PostMapping("/login")
	public ResponseEntity<ResponseDto> login(@RequestBody LoginRequest request) {
		log.info("Login request received for username: {}", request.getUsername());
		ResponseDto response = authService.login(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/refresh")
	public ResponseEntity<ResponseDto> refreshToken(@RequestBody TokenRequest request) {
		log.info("Token refresh request received");
		ResponseDto response = authService.refreshToken(request.getRefreshToken(), request.getDeviceId());
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/logout")
	public ResponseEntity<ResponseDto> logout(
			@RequestBody TokenRequest request,
			@RequestHeader(value = "Authorization", required = false) String authHeader) {
		log.info("Logout request received");
		ResponseDto response = authService.logout(request.getRefreshToken(), authHeader, request.getDeviceId());
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/change-password")
	public ResponseEntity<ResponseDto> changePassword(
			@RequestBody ChangePasswordRequest request,
			@RequestHeader(value = "Authorization", required = true) String authHeader) {
		log.info("Change password request received");
		ResponseDto response = authService.changePassword(request, authHeader);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
	@PostMapping("/send-email-otp")
	public ResponseEntity<ResponseDto> sendOtpEmail(@RequestBody SendOtpEmailRequest request) {
		log.info("Send Email OTP request received for email: {}", request.getEmail());
		ResponseDto response = authService.sendOtpToEmail(request);
		return response.getCode() == 200
				? ResponseEntity.ok(response)
				: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/forgot-password")
	public ResponseEntity<ResponseDto> forgotPassword(@RequestBody ForgotPasswordRequest request) {
		log.info("Forgot password request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = authService.forgotPassword(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
	
	@PostMapping("/reset-password")
	public ResponseEntity<ResponseDto> resetPassword(@RequestBody ResetPasswordRequest request) {
		log.info("Reset password request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = authService.resetPassword(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
	
	@PostMapping("/send-otp")
	public ResponseEntity<ResponseDto> sendOtp(@RequestBody SendOtpRequest request) {
		log.info("Send OTP request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = authService.sendOtp(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/verify-otp")
	public ResponseEntity<ResponseDto> verifyOtp(@RequestBody VerifyOtpRequest request) {
		log.info("Verify OTP request received for phone number: {}, or email: {}", request.getPhoneNumber(), request.getEmail());

		// Kiểm tra xem có ít nhất một trường có giá trị không null
		if (!request.isValid()) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ResponseDto("Phone number or email must be provided."));
		}

		// Kiểm tra nếu OTP là valid với email hoặc phone number
		ResponseDto response = authService.verifyOtp(request);

		return response.getCode() == 200
				? ResponseEntity.ok(response)
				: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

}
