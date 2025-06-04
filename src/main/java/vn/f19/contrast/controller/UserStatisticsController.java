package vn.f19.contrast.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.service.UserStatisticsService;

@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
@Tag(name = "Thống kê người dùng", description = "API thống kê người dùng")
public class UserStatisticsController {
    private final UserStatisticsService userStatisticsService;

    @GetMapping("/statistics")
    @Operation(summary = "Lấy thống kê người dùng", description = "Lấy thống kê tổng số người dùng, người dùng hoạt động và người dùng mới")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lấy thống kê thành công",
                    content = {@Content(mediaType = "application/json", schema = @Schema(implementation = ResponseDto.class))}),
            @ApiResponse(responseCode = "500", description = "Lỗi server")
    })
    public ResponseEntity<ResponseDto> getStatistics() {
        return ResponseEntity.ok(userStatisticsService.getStatistics());
    }
} 