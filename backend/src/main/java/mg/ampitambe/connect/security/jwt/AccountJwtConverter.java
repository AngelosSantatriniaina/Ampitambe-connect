package mg.ampitambe.connect.security.jwt;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import mg.ampitambe.connect.user.AccountStatus;
import mg.ampitambe.connect.user.Role;
import mg.ampitambe.connect.user.User;
import mg.ampitambe.connect.user.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.AbstractOAuth2TokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Construit les autorités à partir de la base, pas du jeton : un compte suspendu ou rétrogradé perd ses droits
 * immédiatement. ROLE_* et PERM_* ne sont accordés qu'à un compte APPROVED (règle : jamais contourner la validation).
 */
@Component
public class AccountJwtConverter implements Converter<Jwt, JwtAuthenticationToken> {

    private final UserRepository users;
    private final GrantedAuthoritiesMapper hierarchyMapper;

    public AccountJwtConverter(UserRepository users, GrantedAuthoritiesMapper hierarchyMapper) {
        this.users = users;
        this.hierarchyMapper = hierarchyMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public JwtAuthenticationToken convert(Jwt jwt) {
        UUID id;
        try {
            id = UUID.fromString(jwt.getSubject());
        } catch (RuntimeException e) {
            throw new BadCredentialsException("Jeton invalide");
        }
        User user = users.findDetailedById(id).orElseThrow(() -> new BadCredentialsException("Compte introuvable"));

        Set<GrantedAuthority> authorities = new HashSet<>();
        authorities.add(new SimpleGrantedAuthority("STATUS_" + user.getStatus().name()));
        if (user.getStatus() == AccountStatus.APPROVED) {
            Set<GrantedAuthority> roleAuthorities = new HashSet<>();
            for (Role role : user.getRoles()) {
                roleAuthorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
                role.getPermissions()
                        .forEach(p -> authorities.add(new SimpleGrantedAuthority("PERM_" + p.getCode())));
            }
            authorities.addAll(hierarchyMapper.mapAuthorities(roleAuthorities));
        }
        return new JwtAuthenticationToken(jwt, authorities, user.getId().toString());
    }
}
