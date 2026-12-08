package com.calderbridge.banking.onboarding.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Every read and write of customer and lending data goes through here.
 *
 * <p>Service classes must not call SLF4J directly: Compliance asked for one place where the audit trail is
 * defined, and this is it. Never log a password, a token, a National Insurance number, a credit score or a
 * sanctions screening note.
 */
@Component
public class BankAuditLogger {

    private static final Logger LOG = LoggerFactory.getLogger("BANK_AUDIT");

    public void listed(String entity, int count) {
        LOG.info("LIST entity={} returned={}", entity, count);
    }

    public void viewed(String entity, String ref) {
        LOG.info("VIEW entity={} ref={}", entity, ref);
    }

    public void created(String entity, String ref) {
        LOG.info("CREATE entity={} ref={}", entity, ref);
    }

    public void updated(String entity, String ref) {
        LOG.info("UPDATE entity={} ref={}", entity, ref);
    }

    public void stageChanged(String applicationRef, String from, String to, String by) {
        LOG.info("STAGE application={} from={} to={} by={}", applicationRef, from, to, by);
    }

    public void creditChecked(String applicationRef, String outcome, String by) {
        LOG.info("CREDIT_CHECK application={} outcome={} by={}", applicationRef, outcome, by);
    }

    public void refused(String what, String ref, String reason, String by) {
        LOG.info("REFUSED action={} ref={} reason={} by={}", what, ref, reason, by);
    }

    public void loggedIn(String username) {
        LOG.info("LOGIN user={}", username);
    }

    public void loginFailed() {
        LOG.info("LOGIN_FAILED");
    }

    public void registered(String username) {
        LOG.info("REGISTER user={}", username);
    }
}
