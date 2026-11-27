package cl.panalbit.panalsuite.auth_service.repository;

import cl.panalbit.panalsuite.auth_service.model.UserAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, String> {
    Optional<UserAccount> findByEmail(String email);

    Optional<UserAccount> findByToken(String token);
}
