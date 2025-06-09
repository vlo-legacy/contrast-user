package vn.f19.contrast.dto;

import java.time.LocalDate;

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
@Schema(description = "Đối tượng yêu cầu tạo người dùng mới")
public class CreateUserRequest {
    @Schema(description = "Số điện thoại của người dùng (bắt buộc)", example = "0912345678")
    private String phoneNumber;
    
    @Schema(description = "Mật khẩu (bắt buộc)", example = "Matkhau@123")
    private String password;
    
    @Schema(description = "Xác nhận mật khẩu", example = "Matkhau@123")
    private String confirmPassword;
    
    @Schema(description = "Họ và tên đầy đủ (bắt buộc)", example = "Nguyễn Văn A")
    private String fullName;
    
    @Schema(description = "Nghề nghiệp", example = "Kỹ sư phần mềm")
    private String occupation;
    
    @Schema(description = "Địa chỉ email", example = "example@gmail.com")
    @Email(message = "Sai định dạng email")
    private String email;
    
    @Schema(description = "Ngày sinh", example = "1990-01-01")
    private LocalDate dateOfBirth;
    
    @Schema(description = "Giới tính", example = "Nam")
    private Gender gender;
    
    @Schema(description = "Mã cửa hàng (bắt buộc cho nhân viên)", example = "STORE001")
    private String storeID;
    
    @Schema(description = "Mã OTP xác thực (nếu có)", example = "123456")
    private String otpCode;
} 