package vn.f19.contrast.controller.internal;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.service.UserService;

@RestController
@RequestMapping("/v1/internal/user")
public class UserInternalController {

    private static final Logger log = LoggerFactory.getLogger(UserInternalController.class);

    @Autowired
    private UserService userService;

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

    @GetMapping("/devices/{userId}")
    @Operation(summary = "Thông tin devices của user",
            description = "Lấy Thông tin devices của user")
    @ApiResponse(responseCode = "200", description = "Lấy thành công",
            content = @Content(schema = @Schema(implementation = ResponseDto.class)))
    public ResponseEntity<ResponseDto> getDevices(@PathVariable String userId) {
        log.info("Get devices of user!");
        ResponseDto response = userService.getDevices(userId);
        return response.getCode() == 200
                ? ResponseEntity.ok(response)
                : ResponseEntity.status(HttpStatus.valueOf(response.getCode())).body(response);
    }
}