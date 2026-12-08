package com.calderbridge.banking.auth.service;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * The {@link Actor} behind the current request. {@code SecurityConfig} puts it on the authentication
 * when it loads the user; controllers read it here and hand it to the services, which never look at the
 * security context themselves.
 */
@Component
public class CurrentActor {

    public Actor get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getDetails() instanceof Actor actor) {
            return actor;
        }
        throw new AuthenticationCredentialsNotFoundException("No signed-in user");
    }
}
