package adm.config;

import adm.reestr.services.userService.UserDetailsServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.annotation.web.configurers.SessionManagementConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.switchuser.SwitchUserFilter;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;



@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    private final SuccessUserHandler successUserHandler;
    private final UserDetailsServiceImpl userDetailsServiceImpl;

    public WebSecurityConfig(SuccessUserHandler successUserHandler,
                             UserDetailsServiceImpl userDetailsServiceImpl) {
        this.successUserHandler = successUserHandler;
        this.userDetailsServiceImpl = userDetailsServiceImpl;


    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        HttpSessionCsrfTokenRepository tokenRepository = new HttpSessionCsrfTokenRepository();

        http
                .sessionManagement(session -> session
                        .sessionFixation(SessionManagementConfigurer.SessionFixationConfigurer::migrateSession)
                        .maximumSessions(1)  // Разрешаем только одну активную сессию на пользователя
                        .expiredUrl("/session-expired")  // URL для перенаправления при истечении сессии
                        .maxSessionsPreventsLogin(false)
                )
//                .requiresChannel(channel -> channel
//                        .anyRequest().requiresSecure()
//                )
                .headers(headers -> {
                    headers.permissionsPolicy(permissions ->
                            permissions.policy("camera=(), microphone=(), geolocation=()")
                    );
                    headers.httpStrictTransportSecurity(hsts -> hsts
                            .includeSubDomains(true)
                            .maxAgeInSeconds(31536000)
                    );
                    headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin);
                    headers.contentTypeOptions(Customizer.withDefaults());
                    headers.referrerPolicy(policy -> policy
                            .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.ORIGIN)
                    );
                })
                .csrf(csrf -> csrf
                                .csrfTokenRequestHandler(new XorCsrfTokenRequestAttributeHandler())
                                .csrfTokenRepository(tokenRepository)
                                .sessionAuthenticationStrategy(new CsrfAuthenticationStrategy(tokenRepository))

                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login","/session-expired").permitAll()
                        .requestMatchers("/reestr/**").hasRole("METHODIST")
                        .requestMatchers("/profile/**").hasRole("STUDENT")
                        .anyRequest().authenticated() // Все остальные запросы требуют аутентификации
                )
                .formLogin(formLogin -> formLogin
                                .loginPage("/login")
                                .successHandler(successUserHandler)
                                .failureUrl("/login?error")
                                .permitAll()
                )
                .logout(logout ->
                        logout.logoutUrl("/logout").logoutSuccessUrl("/login").permitAll()
                )
        ;

        return http.build();
    }

    @Bean
    public SwitchUserFilter switchUserFilter() {
        SwitchUserFilter filter = new SwitchUserFilter();
        filter.setUserDetailsService(this.userDetailsServiceImpl);
        filter.setSwitchUserUrl("/admin/impersonate");
        filter.setExitUserUrl("/admin/impersonate/exit");
        filter.setUsernameParameter("username");
        filter.setSuccessHandler((request, response, authentication) -> {
            String uri = request.getRequestURI();
            String referer = request.getHeader("Referer");
            String context = request.getContextPath();
            if (uri.endsWith("/admin/impersonate")) {
                response.sendRedirect(context + "/profile");
            } else if (uri.endsWith("/admin/impersonate/exit")) {
                response.sendRedirect(context + "/reestr");
            } else {
                response.sendRedirect(context + "/reestr");
            }
        });
        return filter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider() {
        DaoAuthenticationProvider daoAuthenticationProvider = new DaoAuthenticationProvider();
        daoAuthenticationProvider.setPasswordEncoder(passwordEncoder());
        daoAuthenticationProvider.setUserDetailsService(userDetailsServiceImpl);
        return daoAuthenticationProvider;
    }
    
}
