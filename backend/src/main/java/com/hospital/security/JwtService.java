package com.hospital.security;

import com.hospital.model.User;
import com.hospital.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/** Creates tokens at login and turns them back into the current {@link User}. */
@Service
public class JwtService implements Converter<Jwt, AbstractAuthenticationToken> {

    private final JwtEncoder encoder;
    private final UserRepository users;
    private final Duration expiry;

    public JwtService(JwtEncoder encoder, UserRepository users,
                      @Value("${app.jwt.expiry-hours}") long expiryHours) {
        this.encoder = encoder;
        this.users = users;
        this.expiry = Duration.ofHours(expiryHours);
    }

    public String createToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(expiry))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /** Loads the user on each request, so role changes and deactivation apply immediately. */
    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        User user = users.findById(Long.valueOf(jwt.getSubject()))
                .filter(User::isActive)
                .orElseThrow(() -> new InvalidBearerTokenException("Account is not active"));
        return new UsernamePasswordAuthenticationToken(
                user, null, AuthorityUtils.createAuthorityList("ROLE_" + user.getRole()));
    }
}
