package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UpdatePasscodeRequestDTO {
    @Schema(
            description = "Mã xác thực gồm 6 chữ số",
            example = "123456"
    )
    @Pattern(regexp = "^\\d{6}$", message = "Passcode phải gồm đúng 6 chữ số")
    private String oldPasscode;

    @Schema(
            description = "Mã xác thực gồm 6 chữ số, không được để trống",
            example = "123456"
    )
    @NotBlank(message = "PassCode không được để trống")
    @Pattern(regexp = "^\\d{6}$", message = "Passcode phải gồm đúng 6 chữ số")
    private String newPasscode;
}
