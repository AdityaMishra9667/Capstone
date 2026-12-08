package com.calderbridge.banking.auth.service;

import com.calderbridge.banking.auth.domain.AppUser;
import com.calderbridge.banking.auth.repository.AppUserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Turns the usernames recorded on applications and their history into the names people know
 * each other by. A recorded name that is not a user is simply absent from the map.
 */
@Component
public class UserNames {

    private final AppUserRepository appUserRepository;

    public UserNames(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, String> of(Collection<String> usernames) {
        Map<String, String> names = new HashMap<>();
        List<String> wanted = usernames.stream().filter(Objects::nonNull).distinct().toList();
        if (wanted.isEmpty()) {
            return names;
        }
        for (AppUser user : appUserRepository.findByUsernameIn(wanted)) {
            names.put(user.getUsername(), user.getDisplayName());
        }
        return names;
    }
}
