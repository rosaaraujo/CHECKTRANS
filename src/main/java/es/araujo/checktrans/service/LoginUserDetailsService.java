package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.User;
import es.araujo.checktrans.repository.UserRepository;
import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final LoginAttemptService attemptService;

    public LoginUserDetailsService(UserRepository userRepository, LoginAttemptService attemptService) {
        this.userRepository = userRepository;
        this.attemptService = attemptService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        User user = userRepository.findByUsername(username.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .disabled(!user.isActive())
                .accountLocked(attemptService.isLocked(user.getUsername()))
                .build();
    }
}
