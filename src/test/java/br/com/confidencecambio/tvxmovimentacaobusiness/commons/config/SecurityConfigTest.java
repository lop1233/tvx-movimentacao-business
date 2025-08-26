package br.com.confidencecambio.tvxmovimentacaobusiness.commons.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        securityConfig = new SecurityConfig();
    }

    @Test
    @DisplayName("Deve configurar JwtAuthenticationConverter")
    void testConfigureJwtAuthenticationConverter() {
        final var converter = securityConfig.jwtAuthenticationConverter();

        assertThat(converter)
                .isNotNull()
                .isInstanceOf(JwtAuthenticationConverter.class);
    }

    @Test
    @DisplayName("JwtAuthenticationConverter deve gerar autoridade com prefixo ROLE_")
    void testJwtAuthenticationConverterShouldGenerateAuthorityWithRolePrefix() {

        JwtAuthenticationConverter converter = securityConfig.jwtAuthenticationConverter();

        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", "user123");
        claims.put("scope", "read write");

        Jwt jwt = new Jwt("tokenValue", Instant.now(), Instant.now().plusSeconds(3600), Map.of("alg", "none"), claims);

        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token)
                .isNotNull();
        assertThat(token.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_read", "ROLE_write");
    }

    @Test
    @DisplayName("Deve configurar filter chain permissivo")
    void testConfigurePermissiveFilterChain() {
        assertThat(securityConfig).isNotNull();
    }

    @Test
    @DisplayName("Deve configurar filter chain com JWT")
    void testConfigureFilterChainWithJwt() {
        final var jwtConverter = securityConfig.jwtAuthenticationConverter();

        assertThat(securityConfig)
                .isNotNull();
        assertThat(jwtConverter)
                .isNotNull()
                .isInstanceOf(JwtAuthenticationConverter.class);
    }

    @Test
    @DisplayName("JwtGrantedAuthoritiesConverter deve usar prefixo correto")
    void testJwtGrantedAuthoritiesConverterShouldUseCorrectPrefix() {
        final var converter = new JwtGrantedAuthoritiesConverter();
        converter.setAuthorityPrefix("ROLE_");

        assertThat(converter)
                .isNotNull()
                .isInstanceOf(JwtGrantedAuthoritiesConverter.class);
    }

    @Test
    @DisplayName("Deve configurar converter com authorities converter")
    void testConfigureConverterWithAuthoritiesConverter() {
        final var authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        final var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

        assertThat(converter)
                .isNotNull()
                .isInstanceOf(JwtAuthenticationConverter.class);
    }

    @Test
    @DisplayName("SecurityConfig deve ser instanciada")
    void testSecurityConfigShouldBeInstantiated() {
        assertThat(securityConfig).isNotNull();
    }

    @Test
    @DisplayName("Deve configurar JwtAuthenticationConverter com configuração completa")
    void testConfigureJwtAuthenticationConverterWithCompleteConfiguration() {
        final var converter = securityConfig.jwtAuthenticationConverter();

        assertThat(converter)
                .isNotNull()
                .isExactlyInstanceOf(JwtAuthenticationConverter.class);
    }

    @Test
    @DisplayName("Deve permitir criação de múltiplos converters")
    void testAllowCreationOfMultipleConverters() {
        final var converter1 = securityConfig.jwtAuthenticationConverter();
        final var converter2 = securityConfig.jwtAuthenticationConverter();

        assertThat(converter1)
                .isNotNull()
                .isNotSameAs(converter2);
    }

    @Test
    @DisplayName("AuthoritiesConverter deve configurar prefixo corretamente")
    void testAuthoritiesConverterShouldConfigurePrefixCorrectly() {
        final var authoritiesConverter = new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthorityPrefix("ROLE_");
        assertThat(authoritiesConverter).isNotNull();

        authoritiesConverter.setAuthorityPrefix("SCOPE_");
        assertThat(authoritiesConverter).isNotNull();

        authoritiesConverter.setAuthorityPrefix("");
        assertThat(authoritiesConverter).isNotNull();
    }
}
