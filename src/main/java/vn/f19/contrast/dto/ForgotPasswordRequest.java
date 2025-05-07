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
@Schema(description = "Đối tượng yêu cầu quên mật khẩu")
public class ForgotPasswordRequest {
    @Schema(description = "Số điện thoại người dùng", example = "0912345678", required = true)
    private String phoneNumber;
} 