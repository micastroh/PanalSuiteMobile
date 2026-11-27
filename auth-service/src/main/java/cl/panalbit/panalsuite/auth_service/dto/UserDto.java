package cl.panalbit.panalsuite.auth_service.dto;

import cl.panalbit.panalsuite.auth_service.model.Role;
import cl.panalbit.panalsuite.auth_service.model.UserAccount;

public record UserDto(String id, String name, Role role, String team) {
    public static UserDto from(UserAccount account) {
        return new UserDto(account.getId(), account.getName(), account.getRole(), account.getTeam());
    }
}
