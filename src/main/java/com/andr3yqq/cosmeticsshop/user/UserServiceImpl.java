package com.andr3yqq.cosmeticsshop.user;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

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

        List<String> jwtRoles = getRolesFromJwt(jwt);
        System.out.println("[JIT Provisioning] JWT Claims: " + jwt.getClaims());
        System.out.println("[JIT Provisioning] Extracted Roles: " + jwtRoles);
        String roleName = "ROLE_USER";
        for (String jwtRole : jwtRoles) {
            String upper = jwtRole.toUpperCase();
            if (upper.contains("ADMIN")) {
                roleName = "ROLE_ADMIN";
                break;
            }
        }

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
                throw new IllegalStateException("Email is already used by another account.");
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

        User user = new User(email, "EXTERNAL_AUTH0_MANAGED", firstName, lastName != null ? lastName : "User");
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
        User user = userRepository.findById(userDTO.getId()).orElse(null);
        if (user != null) {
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
        return null;
    }

    @Override
    public User getUserById(Long userId) {
        return userRepository.findById(userId).orElse(null);
    }

    @Override
    public User getUserByEmail(String email) {
        return userRepository.getUserByEmail(email).orElse(null);
    }

    @Override
    public Page<User> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    @Override
    public Role getUserRole(Long userId) {
        User user = getUserById(userId);
        if (user != null)
            return user.getRole();
        return null;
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

    @SuppressWarnings("unchecked")
    private List<String> getRolesFromJwt(Jwt jwt) {
        Object rolesClaim = jwt.getClaim("roles");
        if (rolesClaim instanceof List) {
            return (List<String>) rolesClaim;
        } else if (rolesClaim instanceof String) {
            return List.of((String) rolesClaim);
        }

        if (jwt.getClaims() != null) {
            for (String claimName : jwt.getClaims().keySet()) {
                if (claimName.startsWith("http://") || claimName.startsWith("https://")) {
                    if (claimName.endsWith("/roles") || claimName.endsWith("roles")) {
                        Object customRoles = jwt.getClaim(claimName);
                        if (customRoles instanceof List) {
                            return (List<String>) customRoles;
                        } else if (customRoles instanceof String) {
                            return List.of((String) customRoles);
                        }
                    }
                }
            }
        }

        Object permissionsClaim = jwt.getClaim("permissions");
        if (permissionsClaim instanceof List) {
            return (List<String>) permissionsClaim;
        }

        return java.util.Collections.emptyList();
    }
}
