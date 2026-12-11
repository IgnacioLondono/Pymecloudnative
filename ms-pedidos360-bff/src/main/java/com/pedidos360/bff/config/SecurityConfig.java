package com.pedidos360.bff.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.List;
@Configuration
public class SecurityConfig {
  @Value("${security.jwt.enabled:false}") private boolean jwtEnabled;
  @Bean @ConditionalOnProperty(name="security.jwt.enabled", havingValue="true")
  JwtDecoder jwtDecoder(@Value("${cognito.issuer-uri}") String issuer){ return JwtDecoders.fromIssuerLocation(issuer); }
  @Bean SecurityFilterChain chain(HttpSecurity http) throws Exception {
    http.csrf(c->c.disable()).cors(Customizer.withDefaults())
      .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    if(jwtEnabled){
      http.authorizeHttpRequests(a->a.anyRequest().authenticated()).oauth2ResourceServer(o->o.jwt(Customizer.withDefaults()));
    } else {
      http.authorizeHttpRequests(a->a.anyRequest().permitAll());
    }
    return http.build();
  }
  @Bean CorsConfigurationSource corsConfigurationSource(){
    CorsConfiguration c = new CorsConfiguration();
    c.setAllowedOriginPatterns(List.of("*"));
    c.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
    c.setAllowedHeaders(List.of("*"));
    UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
    s.registerCorsConfiguration("/**", c);
    return s;
  }
}
