package vn.f19.contrast.controller.cms;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.f19.contrast.dto.AssignRoleRequest;
import vn.f19.contrast.dto.CreateUserRequest;
import vn.f19.contrast.dto.QueryUserDTO;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.dto.UpdateUserRequest;
import vn.f19.contrast.enums.Role;
import vn.f19.contrast.service.UserService;

@RestController
@RequestMapping("/v1/cms/user")
@Tag(name = "Quản trị", description = "APIs quản trị hệ thống")
public class UserCmsController {
    private static final Logger log = LoggerFactory.getLogger(UserCmsController.class);
    @Autowired
    private UserService userService;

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

    @PostMapping("/query")
    @Operation(summary = "Truy vấn danh sách người dùng với bộ lọc",
            description = "Tìm kiếm người dùng với các bộ lọc khác nhau từ các thuộc tính trong bảng user_attribute của Keycloak")
    @ApiResponse(responseCode = "200", description = "Truy vấn thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Lỗi khi truy vấn")
    public ResponseEntity<ResponseDto> queryUsers(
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

        ResponseDto response = userService.queryUsersWithResponse(queryDTO);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @PostMapping
    @Operation(summary = "Tạo tài khoản nhân viên",
            description = "Tạo tài khoản người dùng mới với vai trò EMPLOYEE")
    @ApiResponse(responseCode = "200", description = "Tạo nhân viên thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "400", description = "Lỗi khi tạo nhân viên")
    public ResponseEntity<ResponseDto> createEmployee(
            @RequestBody CreateUserRequest request) {
        
        log.info("Create employee request received for phoneNumber: {}, fullName: {}, email: {}",
                request.getPhoneNumber(), request.getFullName(), request.getEmail());

        ResponseDto response = userService.createEmployee(request);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Lấy thông tin chi tiết nhân viên",
            description = "Lấy thông tin chi tiết của một nhân viên theo ID")
    @ApiResponse(responseCode = "200", description = "Lấy thông tin nhân viên thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Không tìm thấy nhân viên")
    @ApiResponse(responseCode = "400", description = "Người dùng không phải là nhân viên")
    public ResponseEntity<ResponseDto> getEmployeeDetail(
            @PathVariable String userId) {
        
        log.info("Get employee detail request received for userId: {}", userId);

        ResponseDto response = userService.getEmployeeDetail(userId);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @PutMapping("/{userId}")
    @Operation(summary = "Cập nhật thông tin nhân viên",
            description = "Cập nhật thông tin của một nhân viên theo ID")
    @ApiResponse(responseCode = "200", description = "Cập nhật nhân viên thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Không tìm thấy nhân viên")
    @ApiResponse(responseCode = "400", description = "Lỗi khi cập nhật nhân viên")
    public ResponseEntity<ResponseDto> updateEmployee(
            @PathVariable String userId,
            @RequestBody UpdateUserRequest request) {
        
        log.info("Update employee request received for userId: {}, phoneNumber: {}, fullName: {}",
                userId, request.getPhoneNumber(), request.getFullName());

        ResponseDto response = userService.updateEmployee(userId, request);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }
}
