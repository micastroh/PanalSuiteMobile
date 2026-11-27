package cl.panalbit.panalsuite.auth_service.dto;

public record LoginResponse(String token, UserDto user) {
}
