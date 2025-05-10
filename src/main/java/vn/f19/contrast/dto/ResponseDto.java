package vn.f19.contrast.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResponseDto {
	private int code;
	private String msg;
	private Object data;

	public ResponseDto(Object data) {
		this.code = 200;
		this.msg = "OK";
		this.data = data;
	}

	public static ResponseDto success(Object data) {
		return new ResponseDto(200, "OK", data);
	}

	public static ResponseDto error(String message) {
		return new ResponseDto(400, message, null);
	}
	
	public static ResponseDto error(int code, String message) {
		return new ResponseDto(code, message, null);
	}
	
	public static ResponseDto warning(String message) {
		return new ResponseDto(200, message, null);
	}
	
	public static ResponseDto warning(String message, Object data) {
		return new ResponseDto(200, message, data);
	}
}

