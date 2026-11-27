package cl.panalbit.panalsuite.auth_service.controller;

import cl.panalbit.panalsuite.auth_service.dto.LoginRequest;
import cl.panalbit.panalsuite.auth_service.dto.LoginResponse;
import cl.panalbit.panalsuite.auth_service.dto.UserDto;
import cl.panalbit.panalsuite.auth_service.exception.ApiException;
import cl.panalbit.panalsuite.auth_service.model.UserAccount;
import cl.panalbit.panalsuite.auth_service.repository.UserAccountRepository;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserAccountRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        UserAccount account = users.findByEmail(request.email())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(401, "Credenciales inválidas"));
        account.setToken(UUID.randomUUID().toString());
        users.save(account);
        return new LoginResponse(account.getToken(), UserDto.from(account));
    }

    /** Used by the other microservices to validate a token and know who is calling. */
    @GetMapping("/auth/me")
    public UserDto me(@RequestHeader(value = "Authorization", required = false) String header) {
        if (header == null) {
            throw new ApiException(401, "Sesión inválida");
        }
        String token = header.replaceFirst("(?i)^Bearer\\s+", "").trim();
        if (token.isEmpty()) {
            throw new ApiException(401, "Sesión inválida");
        }
        return users.findByToken(token)
                .map(UserDto::from)
                .orElseThrow(() -> new ApiException(401, "Sesión inválida"));
    }
}
