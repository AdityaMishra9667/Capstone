package com.calderbridge.banking.auth.repository;

import com.calderbridge.banking.auth.domain.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    Optional<AppUser> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    /** For turning the usernames recorded on applications into names people recognise. */
    List<AppUser> findByUsernameIn(Collection<String> usernames);
}
