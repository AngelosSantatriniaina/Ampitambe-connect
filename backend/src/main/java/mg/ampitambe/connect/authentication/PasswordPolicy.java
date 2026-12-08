package mg.ampitambe.connect.authentication;

import java.util.Set;
import org.springframework.stereotype.Component;

/** Politique de mot de passe : 10 caractères minimum, au moins une lettre et un chiffre, pas de mot de passe banal. */
@Component
public class PasswordPolicy {

    private static final Set<String> COMMON =
            Set.of("password123", "motdepasse1", "azerty12345", "1234567890", "ampitambe123", "qwerty12345");

    public boolean isValid(String password, String email) {
        if (password == null || password.length() < 10 || password.length() > 128) {
            return false;
        }
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) {
            return false;
        }
        String lower = password.toLowerCase();
        if (COMMON.contains(lower)) {
            return false;
        }
        if (email != null) {
            String local = email.toLowerCase().split("@")[0];
            if (local.length() >= 4 && lower.contains(local)) {
                return false;
            }
        }
        return true;
    }
}
