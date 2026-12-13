package com.incubyte.eventbooking.security;

import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountJwtConverter implements Converter<Jwt, JwtAuthenticationToken> {
    private final UserDetailsService users;

    @Override
    public JwtAuthenticationToken convert(Jwt token) {
        try {
            var user = users.loadUserByUsername(token.getSubject());
            return new JwtAuthenticationToken(token, user.getAuthorities(), user.getUsername());
        } catch (UsernameNotFoundException missing) {
            throw new InvalidBearerTokenException("Account unavailable");
        }
    }
}
