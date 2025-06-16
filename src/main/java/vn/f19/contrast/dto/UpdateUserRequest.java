package vn.f19.contrast.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.f19.contrast.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Đối tượng yêu cầu cập nhật thông tin người dùng")
public class UpdateUserRequest {

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^(0(3|5|7|8|9)\\d{8}|\\+84(3|5|7|8|9)\\d{8})$", message = "Sai định dạng số điện thoại")
    @Schema(description = "Số điện thoại của người dùng", example = "0912345678")
    private String phoneNumber;
    
    @Schema(description = "Họ và tên đầy đủ của người dùng", example = "Nguyễn Văn A")
    private String fullName;
    
    @Schema(description = "Nghề nghiệp của người dùng", example = "Kỹ sư phần mềm")
    private String occupation;
    
    @Schema(description = "Email của người dùng", example = "example@gmail.com")
    @Email(message = "Sai định dạng email")
    private String email;
    
    @Schema(description = "Ngày sinh của người dùng", example = "1990-01-01")
    private LocalDate dateOfBirth;
    
    @Schema(description = "Giới tính của người dùng", example = "Nam")
    private String gender;
    
    @Schema(description = "Mã cửa hàng (dành cho nhân viên)", example = "STORE001")
    private String storeID;
    
    @Schema(description = "Mật khẩu mới (không bắt buộc)", example = "matkhaumoi123")
    private String password;
    
    @Schema(description = "Vai trò của người dùng (CUSTOMER hoặc EMPLOYEE)", example = "CUSTOMER")
    private Role role;
} 