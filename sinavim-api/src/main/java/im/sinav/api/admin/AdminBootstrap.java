package im.sinav.api.admin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import im.sinav.api.config.AppProperties;
import im.sinav.api.user.User;
import im.sinav.api.user.UserRepository;

/** ADMIN_USERS listesindeki mevcut hesapları açılışta yönetici yapar. */
@Component
public class AdminBootstrap {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final AppProperties props;

    public AdminBootstrap(UserRepository users, AppProperties props) {
        this.users = users;
        this.props = props;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void promoteConfiguredAdmins() {
        for (String login : props.admin().users()) {
            users.findByLogin(login).ifPresentOrElse(u -> {
                if (!u.isAdmin()) {
                    u.setRole(User.ROLE_ADMIN);
                    users.save(u);
                    log.info("Yönetici yetkisi verildi: {}", u.getUsername());
                }
            }, () -> log.info("ADMIN_USERS içindeki '{}' henüz kayıtlı değil; kayıt olunca yönetici olacak.", login));
        }
    }
}
