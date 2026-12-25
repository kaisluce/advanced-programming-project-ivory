package supplychain.server.auth.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.Map;

/** Security rules applied to every request (ADR 0001). */
@Configuration
public class SecurityConfig {

    /** The first matching rule applies; what no rule opens needs a signed-in user (RG-ACC-01). */
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CookieCsrfTokenRepository csrfTokenRepository,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
        http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/auth/login", "/api/v1/auth/mfa", "/api/v1/auth/mfa/resend",
                                "/api/v1/auth/activate", "/api/v1/auth/reset-password").permitAll()
                        // UC2: only the administrators manage the users.
                        .requestMatchers("/api/users/**", "/api/v1/users/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // The frontend sends back the raw value of the cookie: the default handler expects a masked one.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                // 401 and 403 go through AuthExceptionHandler, like the errors of the controllers.
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) ->
                                exceptionResolver.resolveException(request, response, null, exception))
                        .accessDeniedHandler((request, response, exception) ->
                                exceptionResolver.resolveException(request, response, null, exception)))
                .addFilterBefore(new AbsoluteTimeoutFilter(), SecurityContextHolderFilter.class);
        return http.build();
    }

    /** Readable by the frontend, unlike the session cookie: it must copy the value into a header (SEC-03). */
    @Bean
    CookieCsrfTokenRepository csrfTokenRepository(
            @Value("${server.servlet.session.cookie.secure:true}") boolean secure) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie.secure(secure).sameSite("Strict"));
        return repository;
    }

    /**
     * bcrypt, cost 12 (SEC-01). The prefix of each hash tells how to check it: {bcrypt-sha256} for the
     * new passwords, {bcrypt} for the older ones and the development accounts.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);
        return new DelegatingPasswordEncoder("bcrypt-sha256", Map.of(
                "bcrypt-sha256", new Sha256BcryptPasswordEncoder(bcrypt),
                "bcrypt", bcrypt));
    }
}
