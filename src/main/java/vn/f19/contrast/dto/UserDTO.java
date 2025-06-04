package vn.f19.contrast.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.f19.contrast.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Đối tượng chứa thông tin người dùng")
public class UserDTO {
	@Schema(description = "ID người dùng trong hệ thống Keycloak")
	private String id;
	
	@Schema(description = "Tên đăng nhập", example = "nguyenvana")
	private String userName;
	
	@Schema(description = "Số điện thoại", example = "0912345678")
	private String phoneNumber;
	
	@Schema(description = "Họ và tên đầy đủ", example = "Nguyễn Văn A")
	private String fullName;
	
	@Schema(description = "Nghề nghiệp", example = "Kỹ sư phần mềm")
	private String occupation;
	
	@Schema(description = "Địa chỉ email", example = "example@gmail.com")
	private String email;
	
	@Schema(description = "Ngày sinh", example = "1990-01-01")
	private LocalDate dateOfBirth;
	
	@Schema(description = "Giới tính", example = "Nam")
	private String gender;
	
	@Schema(description = "Mã cửa hàng (dành cho nhân viên)", example = "STORE001")
	private String storeID;
	
	@Schema(description = "Tên cửa hàng (dành cho nhân viên)", example = "Cửa hàng ABC")
	private String storeName;
	
	@Schema(description = "Vai trò của người dùng")
	private Role role;

	@Schema(description = "Ảnh đại diện")
	private String avatarUrl;

	public Role getRole() {
		return role;
	}

	public void setRole(Role role) {
		this.role = role;
	}
}
