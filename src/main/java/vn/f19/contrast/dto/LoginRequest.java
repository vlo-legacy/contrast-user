package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Đối tượng yêu cầu đăng nhập")
public class LoginRequest {

	@Schema(description = "Tên đăng nhập (số điện thoại)", example = "0912345678", required = true)
	private String username;
	
	@Schema(description = "Mật khẩu", example = "Matkhau@123", required = true)
	private String password;
	
	@Schema(description = "Ghi nhớ đăng nhập", example = "false")
	private boolean rememberMe;
	
	@Schema(description = "Token FCM cho thông báo đẩy", example = "fcm_token_example")
	private String fcmToken;
	
	@Schema(description = "ID thiết bị", example = "device_id_example")
	private String deviceId;
	
	@Schema(description = "Nền tảng thiết bị (Android/iOS/Web)", example = "Android")
	private String platform;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public boolean isRememberMe() {
		return rememberMe;
	}

	public void setRememberMe(boolean rememberMe) {
		this.rememberMe = rememberMe;
	}

	public String getFcmToken() {
		return fcmToken;
	}

	public void setFcmToken(String fcmToken) {
		this.fcmToken = fcmToken;
	}

	public String getDeviceId() {
		return deviceId;
	}

	public void setDeviceId(String deviceId) {
		this.deviceId = deviceId;
	}

	public String getPlatform() {
		return platform;
	}

	public void setPlatform(String platform) {
		this.platform = platform;
	}

	public LoginRequest() {
		super();
	}

}
