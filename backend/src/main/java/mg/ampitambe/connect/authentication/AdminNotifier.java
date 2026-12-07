package mg.ampitambe.connect.authentication;

import java.util.List;
import mg.ampitambe.connect.config.AppProperties;
import mg.ampitambe.connect.mail.MailService;
import mg.ampitambe.connect.user.AccountStatus;
import mg.ampitambe.connect.user.Role;
import mg.ampitambe.connect.user.User;
import mg.ampitambe.connect.user.UserRepository;
import org.springframework.stereotype.Component;

/** Prévient par e-mail les administrateurs actifs qu'une nouvelle demande attend leur validation. */
@Component
public class AdminNotifier {

    private final UserRepository users;
    private final MailService mail;
    private final AppProperties props;

    public AdminNotifier(UserRepository users, MailService mail, AppProperties props) {
        this.users = users;
        this.mail = mail;
        this.props = props;
    }

    public void newRegistration(String fullName) {
        List<User> admins = users.findByRoleNamesAndStatus(List.of(Role.ADMIN, Role.SUPER_ADMIN), AccountStatus.APPROVED);
        for (User admin : admins) {
            mail.send(admin.getEmail(), "Nouvelle demande d'inscription — AMPITAMBE CONNECT",
                    "Une nouvelle demande d'inscription de " + fullName + " attend votre validation :\n"
                            + props.frontendUrl() + "/admin/registrations");
        }
    }
}
