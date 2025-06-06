package vn.f19.contrast.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CurrentUserDto {
    private String id;
    private String username;
    private Boolean verifiedPassword;
}
