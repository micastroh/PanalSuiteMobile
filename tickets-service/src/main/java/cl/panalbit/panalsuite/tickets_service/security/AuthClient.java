package cl.panalbit.panalsuite.tickets_service.security;

import cl.panalbit.panalsuite.tickets_service.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Validates tokens by calling GET /auth/me on the auth-service. */
@Component
public class AuthClient {

    private final RestClient restClient;

    public AuthClient(@Value("${auth.service.url}") String authServiceUrl) {
        this.restClient = RestClient.builder().baseUrl(authServiceUrl).build();
    }

    public CurrentUser fetchUser(String authorizationHeader) {
        CurrentUser user = restClient.get()
                .uri("/auth/me")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    throw new ApiException(401, "Sesión inválida");
                })
                .body(CurrentUser.class);
        if (user == null) {
            throw new ApiException(401, "Sesión inválida");
        }
        return user;
    }
}
