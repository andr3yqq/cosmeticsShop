package com.andr3yqq.cosmeticsshop.user;

import com.andr3yqq.cosmeticsshop.exception.ConflictException;
import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final Auth0UserInfoClient userInfoClient;

    @Override
    public User getOrCreateUserFromJwt(Jwt jwt) {
        String sub = jwt.getSubject();
        if (sub == null) {
            throw new IllegalArgumentException("JWT does not contain a subject claim.");
        }

        List<String> jwtRoles = JwtRoles.from(jwt);
        log.debug("Extracted roles from JWT: {}", jwtRoles);
        String roleName = jwtRoles.contains("ROLE_ADMIN") ? "ROLE_ADMIN" : "ROLE_USER";

        User user = userRepository.findByAuth0Sub(sub).orElse(null);
        if (user == null) {
            user = linkOrBuildUser(jwt, sub);
        } else if (user.getRole() != null && user.getRole().getName().equalsIgnoreCase(roleName)) {
            return user;
        }

        user.setRole(getOrCreateRole(roleName));
        return userRepository.save(user);
    }

    /**
     * First login of this Auth0 identity: links it to an account created before auth0_sub
     * existed, or builds a new one. This is the only place that may call Auth0 /userinfo.
     */
    private User linkOrBuildUser(Jwt jwt, String sub) {
        String email = getClaimBySuffix(jwt, "email");
        String emailVerified = getClaimBySuffix(jwt, "email_verified");
        String firstName = getClaimBySuffix(jwt, "given_name");
        String lastName = getClaimBySuffix(jwt, "family_name");

        if (email == null || emailVerified == null) {
            Map<String, Object> profile = userInfoClient.fetchProfile(jwt);
            if (profile.get("email") != null) {
                email = profile.get("email").toString();
                emailVerified = String.valueOf(profile.get("email_verified"));
            }
            if (firstName == null) {
                firstName = firstNonNull(profile, "given_name", "nickname", "name");
            }
            if (lastName == null) {
                lastName = firstNonNull(profile, "family_name");
            }
        }

        boolean trustedEmail = email == null || Boolean.parseBoolean(emailVerified);
        if (email == null) {
            email = sub;
        }

        User existingUser = userRepository.getUserByEmail(email).orElse(null);
        if (existingUser != null) {
            if (existingUser.getAuth0Sub() != null || !trustedEmail) {
                throw new ConflictException("Email is already used by another account.");
            }
            existingUser.setAuth0Sub(sub);
            return existingUser;
        }

        if (firstName == null) {
            String fullName = getClaimBySuffix(jwt, "name");
            if (fullName != null && fullName.contains(" ")) {
                String[] parts = fullName.split(" ", 2);
                firstName = parts[0];
                lastName = parts[1];
            } else {
                firstName = fullName != null ? fullName : "Auth0";
                lastName = "User";
            }
        }

        User user = new User(email, firstName, lastName != null ? lastName : "User");
        user.setAuth0Sub(sub);
        user.setActive(true);
        return user;
    }

    private Role getOrCreateRole(String roleName) {
        Role role = roleRepository.getRoleByName(roleName);
        if (role == null) {
            role = new Role();
            role.setName(roleName);
            role = roleRepository.save(role);
        }
        return role;
    }

    private String firstNonNull(Map<String, Object> profile, String... keys) {
        for (String key : keys) {
            if (profile.get(key) != null) {
                return profile.get(key).toString();
            }
        }
        return null;
    }

    @Override
    public User updateUser(UserDTO userDTO) {
        User user = getUserById(userDTO.getId());
        user.setFirstName(userDTO.getFirstName());
        user.setLastName(userDTO.getLastName());
        user.setPhoneNumber(userDTO.getPhoneNumber());

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            user.setEmail(userDTO.getEmail());
            user.setActive(userDTO.isActive());
        }

        if (userDTO.getRole() != null && isAdmin) {
            user.setRole(getOrCreateRole(userDTO.getRole()));
        }

        return userRepository.save(user);
    }

    @Override
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));
    }

    @Override
    public User getUserByEmail(String email) {
        return userRepository.getUserByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found with email: " + email));
    }

    @Override
    public Page<User> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    @Override
    public Role getUserRole(Long userId) {
        Role role = getUserById(userId).getRole();
        if (role == null) {
            throw new NotFoundException("Role not found for user id: " + userId);
        }
        return role;
    }

    @Override
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    private String getClaimBySuffix(Jwt jwt, String suffix) {
        Object rawClaim = jwt.getClaim(suffix);
        if (rawClaim != null) {
            return rawClaim.toString();
        }

        if (jwt.getClaims() != null) {
            for (String claimName : jwt.getClaims().keySet()) {
                if (claimName.startsWith("http://") || claimName.startsWith("https://")) {
                    if (claimName.endsWith("/" + suffix) || claimName.endsWith(suffix)) {
                        Object customClaim = jwt.getClaim(claimName);
                        if (customClaim != null) {
                            return customClaim.toString();
                        }
                    }
                }
            }
        }
        return null;
    }
}
