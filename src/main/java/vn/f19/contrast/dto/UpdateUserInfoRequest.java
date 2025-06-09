package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.f19.contrast.constant.Gender;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Cập nhật thông tin người dùng")
public class UpdateUserInfoRequest {
    @Schema(description = "Số điện thoại của người dùng", example = "0912345678")
    private String phoneNumber;

    @Schema(description = "Họ và tên đầy đủ của người dùng", example = "Nguyễn Văn A")
    private String fullName;

    @Schema(description = "Nghề nghiệp của người dùng", example = "Kỹ sư phần mềm")
    private String occupation;

    @Schema(description = "Email của người dùng", example = "example@gmail.com")
    @Email(message = "Sai định dạng email")
    private String email;

    @Schema(description = "Giới tính của người dùng", example = "Nam")
    private Gender gender;
}
