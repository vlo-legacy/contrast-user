package vn.f19.contrast.service;

import org.springframework.http.ResponseEntity;

import org.springframework.transaction.annotation.Transactional;
import vn.f19.contrast.dto.*;


public interface AuthService {

	ResponseDto login(LoginRequest request);

	ResponseDto logout(String refreshToken, String authHeader, String deviceId);

	ResponseDto refreshToken(String refreshToken, String deviceId);
	
	ResponseDto changePassword(ChangePasswordRequest request, String authHeader);

	ResponseDto forgotPassword(ForgotPasswordRequest request);
	
	ResponseDto resetPassword(ResetPasswordRequest request);
	
	ResponseDto sendOtp(SendOtpRequest request);

	ResponseDto verifyOtp(VerifyOtpRequest request);

	ResponseDto sendOtpToEmail(SendOtpEmailRequest request);

}
