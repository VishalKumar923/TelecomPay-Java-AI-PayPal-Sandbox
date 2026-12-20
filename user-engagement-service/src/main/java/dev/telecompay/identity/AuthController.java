package dev.telecompay.identity;
import dev.telecompay.identity.AuthDtos.*;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
@RestController @RequestMapping("/internal/auth")
public class AuthController {
 private static final Logger log=LoggerFactory.getLogger(AuthController.class);
 private final CustomerRepository customers; private final PasswordEncoder passwords; private final JwtEncoder jwt;
 AuthController(CustomerRepository customers,PasswordEncoder passwords,JwtEncoder jwt){this.customers=customers;this.passwords=passwords;this.jwt=jwt;}
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
 public AuthResponse register(@Valid @RequestBody RegisterRequest r){
   if(!"JM".equalsIgnoreCase(r.tenantId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Demo supports only JM tenant");
   String email=r.email().trim().toLowerCase();
   if(customers.findByEmail(email).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
   Customer c=customers.save(new Customer(email,passwords.encode(r.password()),r.msisdn(),"JM"));
   log.info("event=CUSTOMER_REGISTERED customerId={}",c.id); return result(c);
 }
 @PostMapping("/login")
 public AuthResponse login(@Valid @RequestBody LoginRequest r){
   Customer c=customers.findByEmail(r.email().trim().toLowerCase()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials"));
   if(!passwords.matches(r.password(),c.passwordHash))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials");
   log.info("event=CUSTOMER_LOGIN customerId={}",c.id);return result(c);
 }
 private AuthResponse result(Customer c){
    Instant now=Instant.now();
    JwtClaimsSet claims=JwtClaimsSet.builder().issuer("telecompay-local").issuedAt(now).expiresAt(now.plusSeconds(3600))
       .subject(c.id.toString()).claim("tenantId",c.tenantId).claim("msisdn",c.msisdn).claim("email",c.email).build();
    String token=jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
    return new AuthResponse(token,"Bearer",c.id,c.msisdn,c.tenantId);
 }
}
