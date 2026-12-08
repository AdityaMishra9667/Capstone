package com.calderbridge.banking.auth.config;

import com.calderbridge.banking.auth.repository.AppUserRepository;
import com.calderbridge.banking.auth.service.Actor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Who may call what. Every {@code /api} endpoint needs a bearer token except login, registration and
 * the public status lookup, and the rule set ends in {@code denyAll()}: an endpoint nobody listed is
 * unreachable rather than open.
 *
 * <p>These rules decide by role only. Which branch's customers a BRANCH user may see, and which applications a
 * CUSTOMER may see, is decided in the services, because it depends on the data.
 *
 * <p>A token is not trusted on its own. The user is loaded on every request, so a disabled account or a
 * changed role takes effect immediately instead of when the token expires.
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    private static final Set<String> NO_TOKEN_PATHS = Set.of("/api/auth/login", "/api/auth/register");

    @Bean
    public SecretKey jwtSigningKey(JwtProperties properties) {
        return properties.signingKey();
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSigningKey, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // No clock skew allowance: a token is valid until exactly its exp, by the injected clock.
        JwtTimestampValidator timestamps = new JwtTimestampValidator(Duration.ZERO);
        timestamps.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timestamps));
        return decoder;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtDecoder jwtDecoder,
                                           AppUserRepository appUserRepository,
                                           ObjectMapper objectMapper) throws Exception {

        AuthenticationEntryPoint unauthenticated = (request, response, exception) -> {
            response.setHeader("WWW-Authenticate", "Bearer");
            writeError(objectMapper, response, HttpServletResponse.SC_UNAUTHORIZED,
                    "UNAUTHENTICATED", "Authentication is required.");
        };
        AccessDeniedHandler forbidden = (request, response, exception) ->
                writeError(objectMapper, response, HttpServletResponse.SC_FORBIDDEN,
                        "FORBIDDEN", "Your role may not perform this action.");

        // A stale token sent along with a login or sign-up must not turn it into a 401.
        DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();
        BearerTokenResolver resolver = request ->
                NO_TOKEN_PATHS.contains(request.getRequestURI()) ? null : defaultResolver.resolve(request);

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(unauthenticated)
                        .accessDeniedHandler(forbidden))
                .oauth2ResourceServer(resource -> resource
                        .bearerTokenResolver(resolver)
                        .authenticationEntryPoint(unauthenticated)
                        .accessDeniedHandler(forbidden)
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(userFromDatabase(appUserRepository))))
                .authorizeHttpRequests(auth -> auth
                        // Errors are re-dispatched to /error. Without this the denyAll() below would
                        // turn every 404 and 500 into a 401 or 403 and hide what really happened.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register").permitAll()
                        // Anyone with an application reference and the applicant's date of birth can see its status.
                        .requestMatchers(HttpMethod.GET, "/api/status").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()

                        // A customer's own record and applications, in the customer view. Customers only: staff
                        // use the other endpoints, which show more.
                        .requestMatchers(HttpMethod.GET, "/api/my/profile", "/api/my/applications",
                                "/api/my/applications/*")
                        .hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.POST, "/api/my/applications", "/api/my/applications/*/withdraw")
                        .hasRole("CUSTOMER")

                        // The Lending team only: the branch network and its deposits, the in-flight figures, the
                        // credit check, and correcting an application.
                        .requestMatchers(HttpMethod.GET, "/api/branches", "/api/branches/*", "/api/lending/**")
                        .hasRole("LENDING")
                        .requestMatchers(HttpMethod.POST, "/api/applications/*/credit-check").hasRole("LENDING")
                        .requestMatchers(HttpMethod.PUT, "/api/applications/*").hasRole("LENDING")

                        // Lending and branch staff. Which customers and applications a BRANCH user may see is
                        // checked in the services (NOT_YOUR_BRANCH), and so is which moves they may make.
                        .requestMatchers(HttpMethod.GET, "/api/customers", "/api/customers/*",
                                "/api/customers/*/notes", "/api/customers/*/applications",
                                "/api/applications", "/api/applications/*")
                        .hasAnyRole("LENDING", "BRANCH")
                        .requestMatchers(HttpMethod.PUT, "/api/customers/*").hasAnyRole("LENDING", "BRANCH")
                        .requestMatchers(HttpMethod.POST, "/api/customers/*/notes", "/api/applications",
                                "/api/applications/*/stage")
                        .hasAnyRole("LENDING", "BRANCH")

                        .anyRequest().denyAll());
        return http.build();
    }

    /**
     * The authority comes from the user's row, not from the token's role claim, and an unknown or
     * disabled user is refused. The {@link Actor} is kept on the authentication for the controllers.
     */
    private Converter<Jwt, AbstractAuthenticationToken> userFromDatabase(AppUserRepository repository) {
        return jwt -> {
            var user = repository.findByUsername(jwt.getSubject())
                    .filter(found -> found.isEnabled())
                    .orElseThrow(() -> new InvalidBearerTokenException("The user is unknown or disabled"));
            JwtAuthenticationToken token = new JwtAuthenticationToken(jwt,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())),
                    user.getUsername());
            token.setDetails(Actor.of(user));
            return token;
        };
    }

    private static void writeError(ObjectMapper objectMapper, HttpServletResponse response, int status,
                                   String error, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", error);
        body.put("message", message);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
