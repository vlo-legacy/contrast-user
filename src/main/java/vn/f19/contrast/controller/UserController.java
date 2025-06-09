package vn.f19.contrast.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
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
    public ResponseEntity<ResponseDto> registerUser(@Valid @RequestBody CreateUserRequest request) {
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
            @Valid @RequestBody UpdateUserRequest request) {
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

    @DeleteMapping("/current")
    @Operation(summary = "Xóa người dùng hiện tại",
            description = "Xóa tài khoản của người dùng đang đăng nhập khỏi hệ thống Keycloak")
    @ApiResponse(responseCode = "200", description = "Xóa thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    @ApiResponse(responseCode = "404", description = "Không tìm thấy người dùng")
    @ApiResponse(responseCode = "400", description = "Lỗi khi xóa tài khoản")
    public ResponseEntity<ResponseDto> deleteCurrentUser() {
        log.info("Delete current user request received");
        ResponseDto response = userService.deleteCurrentUser();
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

    @PatchMapping("/passcode")
    @Operation(summary = "Cập nhật pass-code",
            description = "Cập nhật pass-code")
    @ApiResponse(responseCode = "200", description = "Lấy thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    public ResponseEntity<ResponseDto> updatePassCode(@Valid @RequestBody UpdatePasscodeRequestDTO updatePasscodeRequestDTO) {
        log.info("update pass code request !");
        ResponseDto response = userService.updatePassCode(updatePasscodeRequestDTO);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @PostMapping("/verify-passcode")
    @Operation(summary = "Cập nhật pass-code",
            description = "Cập nhật pass-code")
    @ApiResponse(responseCode = "200", description = "Lấy thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    public ResponseEntity<ResponseDto> verifyPassCode(@Valid @RequestBody PassCodeRequestDTO passCodeRequestDTO) {
        log.info("verify pass code request !");
        ResponseDto response = userService.verifyPassCode(passCodeRequestDTO);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @PostMapping("/update-info")
    @Operation(summary = "Cập nhật user info",
            description = "Cập nhật user info")
    @ApiResponse(responseCode = "200", description = "Lấy thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    public ResponseEntity<ResponseDto> updateUserInfo(@Valid @RequestBody UpdateUserInfoRequest updateUserInfoRequest) {
        log.info("update user info request !");
        ResponseDto response = userService.updateUserInfo(updateUserInfoRequest);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @PostMapping(value = "/avatar-image", consumes = { MediaType.MULTIPART_FORM_DATA_VALUE })
    @Operation(summary = "Cập nhật ảnh đại diện", description = "Cập nhật ảnh đại diện zalo")
    public ResponseEntity<ResponseDto> updateAvatar(
            @RequestParam(value = "image", required = false) MultipartFile image) {
        log.info("update avatar request !");
        ResponseDto response = userService.updateAvatarUrl(image);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }

    @GetMapping("/avatar-url")
    @Operation(summary = "Lấy thông tin avatar url",
            description = "Lấy thông tin avatar url")
    @ApiResponse(responseCode = "200", description = "Lấy thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    public ResponseEntity<ResponseDto> getAvatarUrl() {
        log.info("get avatar url request !");
        ResponseDto response = userService.getAvatarUrl();
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }
}