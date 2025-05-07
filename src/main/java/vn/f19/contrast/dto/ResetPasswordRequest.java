package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Đối tượng yêu cầu đặt lại mật khẩu")
public class ResetPasswordRequest {
    @Schema(description = "Số điện thoại người dùng", example = "0912345678", required = true)
    private String phoneNumber;
    
    @Schema(description = "Mã OTP xác thực", example = "123456", required = true)
    private String otpCode;
    
    @Schema(description = "Mật khẩu mới", example = "Matkhaumoi@123", required = true)
    private String newPassword;
    
    @Schema(description = "Xác nhận mật khẩu mới", example = "Matkhaumoi@123", required = true)
    private String confirmPassword;
} 