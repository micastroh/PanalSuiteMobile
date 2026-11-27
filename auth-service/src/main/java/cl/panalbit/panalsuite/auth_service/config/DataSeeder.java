package cl.panalbit.panalsuite.auth_service.config;

import cl.panalbit.panalsuite.auth_service.model.Role;
import cl.panalbit.panalsuite.auth_service.model.UserAccount;
import cl.panalbit.panalsuite.auth_service.repository.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the demo users the first time the service starts. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;

    public DataSeeder(UserAccountRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        String hash = encoder.encode("Demo1234");
        users.save(new UserAccount("u1", "millarai@demo.cl", hash, "Millarai Castro", Role.MANAGEMENT, "Gerencia"));
        users.save(new UserAccount("u2", "isidora@demo.cl", hash, "Isidora Carreno", Role.SUPERVISOR, "Soporte TI"));
        users.save(new UserAccount("u3", "marta@demo.cl", hash, "Marta Vega", Role.RESOLVER, "Soporte TI"));
        users.save(new UserAccount("u4", "gerencia@demo.cl", hash, "Pedro Díaz", Role.REQUESTER, "Tiendas"));
        users.save(new UserAccount("u5", "admin@demo.cl", hash, "Admin Demo", Role.ADMIN, "TI"));
    }
}
