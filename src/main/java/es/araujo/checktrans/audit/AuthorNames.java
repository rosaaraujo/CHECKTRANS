package es.araujo.checktrans.audit;

import es.araujo.checktrans.domain.User;
import es.araujo.checktrans.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class AuthorNames {

    private static final String API = "api";

    private final UserRepository userRepository;

    public AuthorNames(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String of(String username) {
        if (username == null || API.equals(username)) {
            return username;
        }
        return userRepository.findByUsername(username).map(User::getFullName).orElse(username);
    }
}
