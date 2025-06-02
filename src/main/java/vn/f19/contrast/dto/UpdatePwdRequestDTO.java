package vn.f19.contrast.dto;

import lombok.Data;

@Data
public class UpdatePwdRequestDTO {
    private String oldPassword;
    private String newPassword;
    private String passcode;
}
