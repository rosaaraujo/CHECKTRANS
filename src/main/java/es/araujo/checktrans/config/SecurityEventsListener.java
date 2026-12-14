package es.araujo.checktrans.config;

import es.araujo.checktrans.service.LoginAttemptService;
import es.araujo.checktrans.service.UserAccessChangedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SecurityEventsListener {

    private final LoginAttemptService attemptService;
    private final SessionRegistry sessionRegistry;

    public SecurityEventsListener(LoginAttemptService attemptService, SessionRegistry sessionRegistry) {
        this.attemptService = attemptService;
        this.sessionRegistry = sessionRegistry;
    }

    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        attemptService.failed(event.getAuthentication().getName());
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        attemptService.reset(event.getAuthentication().getName());
    }

    @TransactionalEventListener(fallbackExecution = true)
    public void onAccessChanged(UserAccessChangedEvent event) {
        attemptService.reset(event.username());
        sessionRegistry.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails user
                        && user.getUsername().equals(event.username()))
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }
}
