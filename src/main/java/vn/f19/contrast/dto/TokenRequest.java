package vn.f19.contrast.dto;

public class TokenRequest {

	private String refreshToken;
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
