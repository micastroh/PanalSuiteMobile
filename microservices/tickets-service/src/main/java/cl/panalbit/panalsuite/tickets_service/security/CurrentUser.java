package cl.panalbit.panalsuite.tickets_service.security;

import cl.panalbit.panalsuite.tickets_service.domain.Role;

public record CurrentUser(String id, String name, Role role, String team) {
}
