package cl.panalbit.panalsuite

import cl.panalbit.panalsuite.domain.Permissions
import cl.panalbit.panalsuite.domain.Role
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionsTest {

    @Test fun onlyRequesterAndAdminCanCreate() {
        assertTrue(Permissions.canCreate(Role.REQUESTER))
        assertTrue(Permissions.canCreate(Role.ADMIN))
        assertFalse(Permissions.canCreate(Role.RESOLVER))
    }

    @Test fun onlyResolverAndSupervisorCanChangeStatus() {
        assertTrue(Permissions.canResolve(Role.RESOLVER))
        assertTrue(Permissions.canResolve(Role.SUPERVISOR))
        assertFalse(Permissions.canResolve(Role.REQUESTER))
        assertFalse(Permissions.canResolve(Role.MANAGEMENT))
    }

    @Test fun onlySupervisorCanAssign() {
        assertTrue(Permissions.canAssign(Role.SUPERVISOR))
        assertFalse(Permissions.canAssign(Role.RESOLVER))
    }

    @Test fun managementCannotComment() {
        assertFalse(Permissions.canComment(Role.MANAGEMENT))
        assertTrue(Permissions.canComment(Role.REQUESTER))
    }

    @Test fun onlyAdminCanDelete() {
        assertTrue(Permissions.canDelete(Role.ADMIN))
        assertFalse(Permissions.canDelete(Role.SUPERVISOR))
    }

    @Test fun summaryIsForSupervisorManagementAndAdmin() {
        assertTrue(Permissions.canSeeSummary(Role.SUPERVISOR))
        assertTrue(Permissions.canSeeSummary(Role.MANAGEMENT))
        assertFalse(Permissions.canSeeSummary(Role.REQUESTER))
    }

    @Test fun onlyAdminCanManageUsers() {
        assertTrue(Permissions.canManageUsers(Role.ADMIN))
        assertFalse(Permissions.canManageUsers(Role.MANAGEMENT))
    }
}
