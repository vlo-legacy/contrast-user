package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.f19.contrast.enums.Role;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Tham số truy vấn để lọc danh sách người dùng")
public class QueryUserDTO {
	@Schema(description = "Số trang (bắt đầu từ 0)", defaultValue = "0", example = "0")
	private Integer page = 0;

	@Schema(description = "Kích thước trang", defaultValue = "10", example = "10")
	private Integer size = 10;

	@Schema(description = "Lọc theo số điện thoại", example = "0912345678")
	private String phoneNumber;

	@Schema(description = "Lọc theo họ và tên", example = "Nguyễn Văn A")
	private String fullName;

	@Schema(description = "Lọc theo nghề nghiệp", example = "Kỹ sư phần mềm")
	private String occupation;

	@Schema(description = "Lọc theo email", example = "example@gmail.com")
	private String email;

	@Schema(description = "Lọc theo ngày sinh", example = "1990-01-01")
	private LocalDate dateOfBirth;

	@Schema(description = "Lọc theo giới tính", example = "Nam")
	private String gender;
	
	// Giữ lại userName để tương thích ngược
	@Schema(description = "Lọc theo tên đăng nhập", example = "nguyenvana")
	private String userName;

	@Schema(description = "Lọc theo cửa hàng", example = "1")
	private String storeID;

	@Schema(description = "Vai trò của người dùng", example = "EMPLOYEE/CUSTOMER")
	private String role;
}