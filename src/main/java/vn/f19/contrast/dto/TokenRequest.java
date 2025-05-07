package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Đối tượng yêu cầu xử lý token")
public class TokenRequest {

	@Schema(description = "Refresh token", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...", required = true)
	private String refreshToken;
	
	@Schema(description = "ID thiết bị", example = "device_id_example")
	private String deviceId;

	public String getRefreshToken() {
		return refreshToken;
	}

	public void setRefreshToken(String refreshToken) {
		this.refreshToken = refreshToken;
	}
	
	public String getDeviceId() {
		return deviceId;
	}

	public void setDeviceId(String deviceId) {
		this.deviceId = deviceId;
	}

	public TokenRequest() {
		super();
	}

}
