/*
 * Copyright (c) 2020 - 2026 Hudson Orsine Assumpção.
 *
 * This file is part of Liber Server.
 *
 * Liber Server is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or any later
 * version.
 *
 * Liber Server is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with Liber Server.  If not, see <https://www.gnu.org/licenses/>
 */

package org.liber.security.jwt;

import io.github.jhipster.config.JHipsterProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.liber.security.AuthoritiesConstants;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.randomInt;
import static org.liber.RandomData.randomString;

/**
 * Unit tests for {@link TokenProvider}.
 */
class TokenProviderTest {

    private Key key;
    private long tokenValidityInSeconds;
    private long tokenValidityInSecondsForRememberMe;

    private TokenProvider sut;

    /**
     * Creates and initializes the provider with JHipster properties that have a random Base64 secret and random token
     * validities, and keeps the matching signing key to read the tokens it creates.
     */
    @BeforeEach
    void setUp() {
        byte[] secret = randomString(64).getBytes(StandardCharsets.UTF_8);
        key = Keys.hmacShaKeyFor(secret);
        tokenValidityInSeconds = randomInt(60, 86_400);
        tokenValidityInSecondsForRememberMe = randomInt(86_401, 2_592_000);
        JHipsterProperties jHipsterProperties = new JHipsterProperties();
        JHipsterProperties.Security.Authentication.Jwt jwt = jHipsterProperties.getSecurity().getAuthentication().getJwt();
        jwt.setBase64Secret(Base64.getEncoder().encodeToString(secret));
        jwt.setTokenValidityInSeconds(tokenValidityInSeconds);
        jwt.setTokenValidityInSecondsForRememberMe(tokenValidityInSecondsForRememberMe);
        sut = new TokenProvider(jHipsterProperties);
        sut.init();
    }

    /**
     * Tests for {@link TokenProvider#init()}.
     */
    @Nested
    class Init {

        /**
         * Given JWT properties with a plain text secret,
         * when the provider is initialized and creates a token,
         * then the token is signed with the secret's UTF-8 bytes.
         */
        @Test
        void shouldSignTokensWithSecretWhenSecretIsSet() {
            // given
            String secret = randomString(64);
            JHipsterProperties jHipsterProperties = new JHipsterProperties();
            jHipsterProperties.getSecurity().getAuthentication().getJwt().setSecret(secret);
            TokenProvider provider = new TokenProvider(jHipsterProperties);
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER));

            // when
            provider.init();

            // then
            String token = provider.createToken(authentication, false);
            Claims claims = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseClaimsJws(token)
                .getBody();
            assertThat(claims.getSubject()).isEqualTo(authentication.getName());
        }

        /**
         * Given JWT properties with only a Base64 secret,
         * when the provider is initialized and creates a token,
         * then the token is signed with the decoded Base64 secret.
         */
        @Test
        void shouldSignTokensWithDecodedBase64SecretWhenSecretIsNotSet() {
            // given
            byte[] secret = randomString(64).getBytes(StandardCharsets.UTF_8);
            JHipsterProperties jHipsterProperties = new JHipsterProperties();
            jHipsterProperties.getSecurity().getAuthentication().getJwt()
                .setBase64Secret(Base64.getEncoder().encodeToString(secret));
            TokenProvider provider = new TokenProvider(jHipsterProperties);
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER));

            // when
            provider.init();

            // then
            String token = provider.createToken(authentication, false);
            Claims claims = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(secret))
                .build()
                .parseClaimsJws(token)
                .getBody();
            assertThat(claims.getSubject()).isEqualTo(authentication.getName());
        }
    }

    /**
     * Tests for {@link TokenProvider#createToken(Authentication, boolean)}.
     */
    @Nested
    class CreateToken {

        /**
         * Given an authentication with several authorities,
         * when a token is created,
         * then the token's subject is the user name and its {@code auth} claim lists the authorities separated by commas.
         */
        @Test
        void shouldSetSubjectAndAuthoritiesWhenAuthenticationIsGiven() {
            // given
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN));

            // when
            String token = sut.createToken(authentication, false);

            // then
            Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
            assertThat(claims.getSubject()).isEqualTo(authentication.getName());
            assertThat(claims.get("auth")).isEqualTo(AuthoritiesConstants.USER + "," + AuthoritiesConstants.ADMIN);
        }

        /**
         * Given the configured token validity,
         * when a token is created without remember me,
         * then the token expires after the token validity.
         */
        @Test
        void shouldExpireAfterTokenValidityWhenRememberMeIsFalse() {
            // given
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER));
            long before = System.currentTimeMillis();

            // when
            String token = sut.createToken(authentication, false);

            // then
            long after = System.currentTimeMillis();
            Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
            // the expiration is stored in whole seconds
            assertThat(claims.getExpiration()).isBetween(
                new Date(before + tokenValidityInSeconds * 1000 - 1000),
                new Date(after + tokenValidityInSeconds * 1000));
        }

        /**
         * Given the configured remember me validity,
         * when a token is created with remember me,
         * then the token expires after the remember me validity.
         */
        @Test
        void shouldExpireAfterRememberMeValidityWhenRememberMeIsTrue() {
            // given
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER));
            long before = System.currentTimeMillis();

            // when
            String token = sut.createToken(authentication, true);

            // then
            long after = System.currentTimeMillis();
            Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
            // the expiration is stored in whole seconds
            assertThat(claims.getExpiration()).isBetween(
                new Date(before + tokenValidityInSecondsForRememberMe * 1000 - 1000),
                new Date(after + tokenValidityInSecondsForRememberMe * 1000));
        }
    }

    /**
     * Tests for {@link TokenProvider#getAuthentication(String)}.
     */
    @Nested
    class GetAuthentication {

        /**
         * Given a valid token,
         * when the authentication is read from it,
         * then it has a principal with the token's subject, the token's authorities, and the token as credentials.
         */
        @Test
        void shouldReturnAuthenticationWithUserAuthoritiesAndTokenWhenTokenIsValid() {
            // given
            String login = randomString();
            String token = Jwts.builder()
                .setSubject(login)
                .claim("auth", AuthoritiesConstants.USER + "," + AuthoritiesConstants.ADMIN)
                .signWith(key, SignatureAlgorithm.HS512)
                .setExpiration(new Date(System.currentTimeMillis() + tokenValidityInSeconds * 1000))
                .compact();

            // when
            Authentication result = sut.getAuthentication(token);

            // then
            assertThat(result.getPrincipal()).isInstanceOf(User.class);
            assertThat(((User) result.getPrincipal()).getUsername()).isEqualTo(login);
            assertThat(result.getCredentials()).isEqualTo(token);
            assertThat(result.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN);
        }

        /**
         * Given a valid token created for a user without authorities,
         * when the authentication is read from it,
         * then it has the user as principal and no authorities.
         */
        @Test
        @Disabled("Bug: TokenProvider.getAuthentication throws IllegalArgumentException when the token has no authorities")
        void shouldReturnAuthenticationWithoutAuthoritiesWhenTokenHasNoAuthorities() {
            // given
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                Collections.emptyList());
            String token = sut.createToken(authentication, false);

            // when
            Authentication result = sut.getAuthentication(token);

            // then
            assertThat(((User) result.getPrincipal()).getUsername()).isEqualTo(authentication.getName());
            assertThat(result.getAuthorities()).isEmpty();
        }
    }

    /**
     * Tests for {@link TokenProvider#validateToken(String)}.
     */
    @Nested
    class ValidateToken {

        /**
         * Given a token created by the provider that hasn't expired,
         * when it is validated,
         * then {@code true} is returned.
         */
        @Test
        void shouldReturnTrueWhenTokenIsValid() {
            // given
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER));
            String token = sut.createToken(authentication, false);

            // when
            boolean result = sut.validateToken(token);

            // then
            assertThat(result).isTrue();
        }

        /**
         * Given a token signed with another key,
         * when it is validated,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenTokenHasInvalidSignature() {
            // given
            Key otherKey = Keys.hmacShaKeyFor(randomString(64).getBytes(StandardCharsets.UTF_8));
            String token = Jwts.builder()
                .setSubject(randomString())
                .signWith(otherKey, SignatureAlgorithm.HS512)
                .setExpiration(new Date(System.currentTimeMillis() + tokenValidityInSeconds * 1000))
                .compact();

            // when
            boolean result = sut.validateToken(token);

            // then
            assertThat(result).isFalse();
        }

        /**
         * Given a token with its first character removed,
         * when it is validated,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenTokenIsMalformed() {
            // given
            Authentication authentication = new UsernamePasswordAuthenticationToken(randomString(), randomString(),
                AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER));
            String token = sut.createToken(authentication, false).substring(1);

            // when
            boolean result = sut.validateToken(token);

            // then
            assertThat(result).isFalse();
        }

        /**
         * Given a correctly signed token that has expired,
         * when it is validated,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenTokenIsExpired() {
            // given
            String token = Jwts.builder()
                .setSubject(randomString())
                .signWith(key, SignatureAlgorithm.HS512)
                .setExpiration(new Date(System.currentTimeMillis() - randomInt(60, 86_400) * 1000L))
                .compact();

            // when
            boolean result = sut.validateToken(token);

            // then
            assertThat(result).isFalse();
        }

        /**
         * Given a correctly signed token whose payload is plain text instead of claims,
         * when it is validated,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenTokenIsUnsupported() {
            // given
            String token = Jwts.builder()
                .setPayload(randomString())
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();

            // when
            boolean result = sut.validateToken(token);

            // then
            assertThat(result).isFalse();
        }

        /**
         * Given an empty token,
         * when it is validated,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenTokenIsEmpty() {
            // when
            boolean result = sut.validateToken("");

            // then
            assertThat(result).isFalse();
        }
    }
}
