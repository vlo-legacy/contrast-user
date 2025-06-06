package vn.f19.contrast.service.impl;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import vn.f19.contrast.dto.CurrentUserDto;
import vn.f19.contrast.service.IAuthenticationFacade;

@Component
public class AuthenticationFacadeImpl implements IAuthenticationFacade {

	@Override
	public Authentication getAuthentication() {
		return SecurityContextHolder.getContext().getAuthentication();
	}

	@Override
	public CurrentUserDto getCurrentUser() {
		Jwt principal = (Jwt) this.getAuthentication().getPrincipal();
		return CurrentUserDto.builder()
				.id(principal.getClaimAsString("sub"))
				.username(principal.getClaimAsString("preferred_username"))
				.verifiedPassword(Boolean.parseBoolean(principal.getClaimAsString("verifyPasscode")))
				.build();
	}
}
