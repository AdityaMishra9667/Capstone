package com.calderbridge.banking.auth.service;

import com.calderbridge.banking.auth.domain.AppUser;
import com.calderbridge.banking.auth.domain.UserRole;
import com.calderbridge.banking.auth.repository.AppUserRepository;
import com.calderbridge.banking.onboarding.audit.BankAuditLogger;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final BankAuditLogger auditLogger;
    private final Clock clock;

    /** Compared against when the user does not exist, so that case takes as long as a wrong password. */
    private final String dummyHash;

    public AuthService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, BankAuditLogger auditLogger, Clock clock) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogger = auditLogger;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("not-a-real-password");
    }

    @Transactional(readOnly = true)
    public LoginResult login(String email, String password) {
        Optional<AppUser> found = appUserRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT));

        String hash = found.map(AppUser::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(password, hash);

        if (found.isEmpty() || !passwordMatches || !found.get().isEnabled()) {
            auditLogger.loginFailed();
            throw new InvalidCredentialsException();
        }

        AppUser user = found.get();
        JwtService.IssuedToken issued = jwtService.issue(user);
        auditLogger.loggedIn(user.getUsername());
        return new LoginResult(issued, Actor.of(user));
    }

    /**
     * Opens an account for a customer. It is always a CUSTOMER: self-registration can never create staff,
     * whatever the request says. The new user is logged in straight away. If a branch has already registered a
     * customer under this email address, that customer's applications become visible to them.
     */
    @Transactional
    public LoginResult register(String username, String email, String password, String displayName) {
        String name = username.trim().toLowerCase(Locale.ROOT);
        String address = email.trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByUsername(name)) {
            throw new UsernameTakenException();
        }
        if (appUserRepository.existsByEmail(address)) {
            throw new EmailTakenException();
        }
        AppUser user = new AppUser(name, address, passwordEncoder.encode(password), displayName.trim(),
                UserRole.CUSTOMER, null, false, true, clock.instant());
        try {
            appUserRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Two sign-ups for one name or email at once both pass the checks above; the unique keys settle it.
            String detail = String.valueOf(ex.getMostSpecificCause().getMessage());
            throw detail.contains("uq_app_user_email") ? new EmailTakenException() : new UsernameTakenException();
        }
        JwtService.IssuedToken issued = jwtService.issue(user);
        auditLogger.registered(user.getUsername());
        return new LoginResult(issued, Actor.of(user));
    }

    public record LoginResult(JwtService.IssuedToken token, Actor user) {
    }
}
