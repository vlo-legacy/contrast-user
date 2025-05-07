package vn.f19.contrast.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Đối tượng yêu cầu thay đổi mật khẩu")
public class ChangePasswordRequest {
    @Schema(description = "Mật khẩu hiện tại", example = "Matkhaucu@123", required = true)
    private String currentPassword;
    
    @Schema(description = "Mật khẩu mới", example = "Matkhaumoi@123", required = true)
    private String newPassword;
    
    @Schema(description = "Xác nhận mật khẩu mới", example = "Matkhaumoi@123", required = true)
    private String confirmPassword;

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
} 