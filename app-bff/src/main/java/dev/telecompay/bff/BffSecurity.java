package dev.telecompay.bff;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class BffSecurity {
 @Bean JwtDecoder decoder(@Value("${app.jwt-secret}") String s){
   SecretKey k=new SecretKeySpec(s.getBytes(StandardCharsets.UTF_8),"HmacSHA256");
   return NimbusJwtDecoder.withSecretKey(k).macAlgorithm(MacAlgorithm.HS256).build();
 }
 @Bean SecurityFilterChain chain(HttpSecurity http) throws Exception {
   return http.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
    .authorizeHttpRequests(a->a.requestMatchers("/api/v1/auth/**","/api/v1/payments/return","/api/v1/payments/cancel","/actuator/health").permitAll().anyRequest().authenticated())
    .oauth2ResourceServer(o->o.jwt(j->{})).build();
 }
}
