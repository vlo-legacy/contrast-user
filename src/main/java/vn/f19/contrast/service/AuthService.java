package vn.f19.contrast.service;

import org.springframework.http.ResponseEntity;

import vn.f19.contrast.dto.ChangePasswordRequest;
import vn.f19.contrast.dto.ForgotPasswordRequest;
import vn.f19.contrast.dto.LoginRequest;
import vn.f19.contrast.dto.LoginResponse;
import vn.f19.contrast.dto.ResetPasswordRequest;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.dto.SendOtpRequest;
import vn.f19.contrast.dto.SendOtpResponse;
import vn.f19.contrast.dto.VerifyOtpRequest;
import vn.f19.contrast.dto.VerifyOtpResponse;


public interface AuthService {

	ResponseDto login(LoginRequest request);

	ResponseDto logout(String refreshToken, String deviceId);

	ResponseDto refreshToken(String refreshToken, String deviceId);
	
	ResponseDto changePassword(ChangePasswordRequest request);
	
	ResponseDto forgotPassword(ForgotPasswordRequest request);
	
	ResponseDto resetPassword(ResetPasswordRequest request);
	
	ResponseDto sendOtp(SendOtpRequest request);
	
	ResponseDto verifyOtp(VerifyOtpRequest request);
	
	ResponseDto getFcmToken(String userId);

}
