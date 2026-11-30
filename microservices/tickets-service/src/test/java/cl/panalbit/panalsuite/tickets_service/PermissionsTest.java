package cl.panalbit.panalsuite.tickets_service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.panalbit.panalsuite.tickets_service.domain.Permissions;
import cl.panalbit.panalsuite.tickets_service.domain.Role;
import org.junit.jupiter.api.Test;

class PermissionsTest {

    @Test
    void onlyRequesterAndAdminCanCreate() {
        assertTrue(Permissions.canCreate(Role.REQUESTER));
        assertTrue(Permissions.canCreate(Role.ADMIN));
        assertFalse(Permissions.canCreate(Role.RESOLVER));
    }

    @Test
    void onlyResolverAndSupervisorCanResolve() {
        assertTrue(Permissions.canResolve(Role.RESOLVER));
        assertTrue(Permissions.canResolve(Role.SUPERVISOR));
        assertFalse(Permissions.canResolve(Role.REQUESTER));
        assertFalse(Permissions.canResolve(Role.MANAGEMENT));
    }

    @Test
    void onlySupervisorCanAssign() {
        assertTrue(Permissions.canAssign(Role.SUPERVISOR));
        assertFalse(Permissions.canAssign(Role.RESOLVER));
    }

    @Test
    void managementCannotComment() {
        assertFalse(Permissions.canComment(Role.MANAGEMENT));
        assertTrue(Permissions.canComment(Role.REQUESTER));
    }

    @Test
    void onlyAdminCanDelete() {
        assertTrue(Permissions.canDelete(Role.ADMIN));
        assertFalse(Permissions.canDelete(Role.SUPERVISOR));
    }
}
