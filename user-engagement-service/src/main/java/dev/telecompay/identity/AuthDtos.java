package dev.telecompay.identity;
import jakarta.validation.constraints.*;
public final class AuthDtos {
  private AuthDtos() {}
  public record RegisterRequest(@Email @NotBlank String email, @NotBlank @Size(min=8) String password,
      @Pattern(regexp="[0-9]{10,15}") String msisdn, @NotBlank String tenantId) {}
  public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
  public record AuthResponse(String accessToken, String tokenType, Long customerId, String msisdn, String tenantId) {}
}
