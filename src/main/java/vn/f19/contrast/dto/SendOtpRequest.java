package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.f19.contrast.constant.OTPType;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Đối tượng yêu cầu gửi mã OTP")
public class SendOtpRequest {
    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^(0(3|5|7|8|9)\\d{8}|\\+84(3|5|7|8|9)\\d{8})$", message = "Sai định dạng số điện thoại")
    @Schema(description = "Số điện thoại người dùng", example = "0912345678", required = true)
    private String phoneNumber;

    private OTPType type;
} 