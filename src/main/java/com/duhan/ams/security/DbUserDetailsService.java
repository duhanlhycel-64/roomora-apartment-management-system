package com.duhan.ams.security;

import com.duhan.ams.repository.UserRepository;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class DbUserDetailsService implements UserDetailsService {
    private static final Set<String> SEEDED_EMAILS = Set.of(
        "admin@ams.local", "tenant1@ams.local", "tenant2@ams.local"
    );

    private final UserRepository userRepository;

    public DbUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var u = userRepository.findByEmailIgnoreCase(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        String status = u.getAccountStatus();
        boolean isSeeded = SEEDED_EMAILS.contains(u.getEmail().toLowerCase());

        if (!isSeeded && !"APPROVED".equalsIgnoreCase(status)) {
            throw new DisabledException("Your account is still pending admin approval.");
        }

        String normalizedRole = (u.getRole() == null ? "TENANT" : u.getRole().replaceFirst("^ROLE_", ""));
        return User.withUsername(u.getEmail())
            .password(u.getPasswordHash())
            .roles(normalizedRole)
            .build();
    }
}
