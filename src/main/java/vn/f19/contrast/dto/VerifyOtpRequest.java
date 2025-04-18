package vn.f19.contrast.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VerifyOtpRequest {

    private String phoneNumber;

    private String email;

    private String otpCode;

    // Kiểm tra xem ít nhất một trong các trường email hoặc phoneNumber có giá trị không null
    public boolean isValid() {
        return (phoneNumber != null && !phoneNumber.trim().isEmpty()) ||
                (email != null && !email.trim().isEmpty());
    }
}
