package vn.f19.contrast.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import vn.f19.contrast.constant.OTPType;
import vn.f19.contrast.dto.ChangePasswordRequest;
import vn.f19.contrast.dto.ForgotPasswordRequest;
import vn.f19.contrast.dto.LoginRequest;
import vn.f19.contrast.dto.LoginResponse;
import vn.f19.contrast.dto.ResetPasswordRequest;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.dto.SendOtpRequest;
import vn.f19.contrast.dto.SendOtpResponse;
import vn.f19.contrast.dto.TokenRequest;
import vn.f19.contrast.dto.VerifyOtpRequest;
import vn.f19.contrast.dto.VerifyOtpResponse;
import vn.f19.contrast.service.AuthService;

@RestController
@RequestMapping("/v1/auth")
@Tag(name = "Xác thực", description = "APIs xác thực và quản lý phiên đăng nhập")
public class AuthController {

	private static final Logger log = LoggerFactory.getLogger(AuthController.class);

	@Autowired
	private AuthService authService;

	@PostMapping("/login")
	@Operation(summary = "Đăng nhập", 
		description = "Đăng nhập vào hệ thống với tên đăng nhập và mật khẩu")
	@ApiResponse(responseCode = "200", description = "Đăng nhập thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi đăng nhập")
	public ResponseEntity<ResponseDto> login(@RequestBody LoginRequest request) {
		log.info("Login request received for username: {}", request.getUsername());
		ResponseDto response = authService.login(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/refresh")
	@Operation(summary = "Làm mới token", 
		description = "Làm mới access token bằng refresh token")
	@ApiResponse(responseCode = "200", description = "Làm mới token thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi làm mới token")
	public ResponseEntity<ResponseDto> refreshToken(@RequestBody TokenRequest request) {
		log.info("Token refresh request received");
		ResponseDto response = authService.refreshToken(request.getRefreshToken(), request.getDeviceId());
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/logout")
	@Operation(summary = "Đăng xuất", 
		description = "Đăng xuất khỏi hệ thống và hủy token")
	@ApiResponse(responseCode = "200", description = "Đăng xuất thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi đăng xuất")
	public ResponseEntity<ResponseDto> logout(@RequestBody TokenRequest request) {
		log.info("Logout request received");
		ResponseDto response = authService.logout(request.getRefreshToken(), request.getDeviceId());
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/change-password")
	@Operation(summary = "Đổi mật khẩu", 
		description = "Đổi mật khẩu của người dùng hiện tại")
	@ApiResponse(responseCode = "200", description = "Đổi mật khẩu thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi đổi mật khẩu")
	public ResponseEntity<ResponseDto> changePassword(@RequestBody ChangePasswordRequest request) {
		log.info("Change password request received");
		ResponseDto response = authService.changePassword(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
	
	@PostMapping("/forgot-password")
	@Operation(summary = "Quên mật khẩu", 
		description = "Bắt đầu quá trình khôi phục mật khẩu cho người dùng")
	@ApiResponse(responseCode = "200", description = "Yêu cầu khôi phục mật khẩu thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi yêu cầu khôi phục mật khẩu")
	public ResponseEntity<ResponseDto> forgotPassword(@RequestBody ForgotPasswordRequest request) {
		log.info("Forgot password request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = authService.forgotPassword(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
	
	@PostMapping("/reset-password")
	@Operation(summary = "Đặt lại mật khẩu", 
		description = "Đặt lại mật khẩu mới sau khi xác nhận OTP")
	@ApiResponse(responseCode = "200", description = "Đặt lại mật khẩu thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi đặt lại mật khẩu")
	public ResponseEntity<ResponseDto> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
		log.info("Reset password request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = authService.resetPassword(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
	
	@PostMapping("/send-otp")
	@Operation(summary = "Gửi mã OTP", 
		description = "Gửi mã OTP đến số điện thoại người dùng để xác thực")
	@ApiResponse(responseCode = "200", description = "Gửi mã OTP thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi gửi mã OTP")
	public ResponseEntity<ResponseDto> sendOtp(@Valid @RequestBody SendOtpRequest request) {
		log.info("Send OTP request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = authService.sendOtp(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@PostMapping("/verify-otp")
	@Operation(summary = "Xác thực mã OTP", 
		description = "Xác thực mã OTP mà người dùng đã nhận")
	@ApiResponse(responseCode = "200", description = "Xác thực mã OTP thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi xác thực mã OTP")
	public ResponseEntity<ResponseDto> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
		log.info("Verify OTP request received for phone number: {}", request.getPhoneNumber());
		ResponseDto response = authService.verifyOtp(request);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}

	@GetMapping("/fcm-token/{userId}")
	@Operation(summary = "Lấy FCM token", 
		description = "Lấy FCM token của người dùng theo userId")
	@ApiResponse(responseCode = "200", description = "Lấy FCM token thành công",
		content = @Content(schema = @Schema(implementation = ResponseDto.class)))
	@ApiResponse(responseCode = "400", description = "Lỗi lấy FCM token")
	public ResponseEntity<ResponseDto> getFcmToken(@PathVariable String userId) {
		log.info("Get FCM token request received for userId: {}", userId);
		ResponseDto response = authService.getFcmToken(userId);
		return response.getCode() == 200 
			? ResponseEntity.ok(response)
			: ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
	}
}
