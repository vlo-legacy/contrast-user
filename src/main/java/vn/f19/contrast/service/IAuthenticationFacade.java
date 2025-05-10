package vn.f19.contrast.service;

import org.springframework.security.core.Authentication;
import vn.f19.contrast.dto.CurrentUserDto;

public interface IAuthenticationFacade {
	Authentication getAuthentication();
	CurrentUserDto getCurrentUser();
}
