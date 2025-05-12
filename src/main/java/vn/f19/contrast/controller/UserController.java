package vn.f19.contrast.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.f19.contrast.dto.*;
import vn.f19.contrast.enums.Role;
import vn.f19.contrast.service.UserService;

@RestController
@RequestMapping("/v1/user")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    @Operation(summary = "Đăng ký người dùng mới",
            description = "API để đăng ký người dùng mới vào hệ thống Keycloak")
    @ApiResponse(responseCode = "200", description = "Đăng ký thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Lỗi khi đăng ký")
    public ResponseEntity<ResponseDto> registerUser(@RequestBody CreateUserRequest request) {
        log.info("Register user request received for phone number: {}", request.getPhoneNumber());
        ResponseDto response = userService.registerUser(request);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @GetMapping("/currentUser")
    @Operation(summary = "Lấy thông tin người dùng hiện tại",
            description = "Lấy thông tin của người dùng đang đăng nhập dựa trên token")
    @ApiResponse(responseCode = "200", description = "Lấy thông tin thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Lỗi khi lấy thông tin")
    public ResponseEntity<ResponseDto> getCurrentUserInfo() {
        log.info("Get current user info request received");
        ResponseDto response = userService.getCurrentUserInfo();
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @PostMapping("/query")
    @Operation(summary = "Truy vấn danh sách người dùng với bộ lọc",
            description = "Tìm kiếm người dùng với các bộ lọc khác nhau từ các thuộc tính trong bảng user_attribute của Keycloak")
    @ApiResponse(responseCode = "200", description = "Truy vấn thành công",
            content = @Content(schema = @Schema(implementation = PaginatedResponse.class)))
    @ApiResponse(responseCode = "400", description = "Lỗi khi truy vấn")
    public ResponseEntity<PaginatedResponse<UserDTO>> queryUsers(
            @RequestBody QueryUserDTO queryDTO) {

        log.info("Query users request received with criteria: userName={}, phoneNumber={}, email={}, fullName={}, gender={}, occupation={}, dateOfBirth={}",
                queryDTO.getUserName(), queryDTO.getPhoneNumber(), queryDTO.getEmail(),
                queryDTO.getFullName(), queryDTO.getGender(), queryDTO.getOccupation(),
                queryDTO.getDateOfBirth());

        // Ensure pagination defaults are set
        if (queryDTO.getPage() == null) {
            queryDTO.setPage(0);
        }
        if (queryDTO.getSize() == null) {
            queryDTO.setSize(10);
        }

        PaginatedResponse<UserDTO> response = userService.queryUsers(queryDTO);
        return response.getStatus() == 1
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Lấy thông tin người dùng theo ID",
            description = "Truy xuất thông tin người dùng từ Keycloak dựa trên ID")
    @ApiResponse(responseCode = "200", description = "Lấy thông tin thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Không tìm thấy người dùng")
    public ResponseEntity<ResponseDto> getUserById(
            @PathVariable String userId) {
        log.info("Get user by ID request received for userId: {}", userId);
        ResponseDto response = userService.getUserById(userId);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @PutMapping("/{userId}")
    @Operation(summary = "Cập nhật thông tin người dùng",
            description = "Cập nhật thông tin của người dùng đã tồn tại trong Keycloak, bao gồm thông tin cá nhân và vai trò (CUSTOMER hoặc EMPLOYEE)")
    @ApiResponse(responseCode = "200", description = "Cập nhật thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Không tìm thấy người dùng")
    @ApiResponse(responseCode = "400", description = "Lỗi khi cập nhật thông tin")
    public ResponseEntity<ResponseDto> updateUser(
            @PathVariable String userId,
            @RequestBody UpdateUserRequest request) {
        log.info("Update user request received for userId: {}, role: {}", userId, request.getRole());
        ResponseDto response = userService.updateUser(userId, request);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "Xóa người dùng",
            description = "Xóa người dùng khỏi hệ thống Keycloak")
    @ApiResponse(responseCode = "200", description = "Xóa thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Không tìm thấy người dùng")
    public ResponseEntity<ResponseDto> deleteUser(
            @PathVariable String userId) {
        log.info("Delete user request received for userId: {}", userId);
        ResponseDto response = userService.deleteUser(userId);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @PutMapping("/{userId}/role")
    @Operation(summary = "Gán vai trò cho người dùng",
            description = "Gán vai trò CUSTOMER hoặc EMPLOYEE cho người dùng")
    @ApiResponse(responseCode = "200", description = "Gán vai trò thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Không tìm thấy người dùng")
    @ApiResponse(responseCode = "400", description = "Lỗi khi gán vai trò")
    public ResponseEntity<ResponseDto> assignRoleToUser(
            @PathVariable String userId,
            @RequestParam Role role) {
        log.info("Assign role request received for userId: {}, role: {}", userId, role);

        AssignRoleRequest request = new AssignRoleRequest(role);
        ResponseDto response = userService.assignRoleToUser(userId, request);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @GetMapping("/all")
    @Operation(summary = "Tất cả người dùng",
            description = "Lấy tất cả người dùng")
    @ApiResponse(responseCode = "200", description = "Lấy thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    public ResponseEntity<ResponseDto> getAll(@PageableDefault Pageable pageable) {
        log.info("Get all user!");
        ResponseDto response = userService.getAll(pageable);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }
}