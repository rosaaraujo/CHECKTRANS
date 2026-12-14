package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.User;
import es.araujo.checktrans.domain.enums.UserRole;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByUsername(String username);

    boolean existsByRoleAndActiveTrue(UserRole role);

    Optional<User> findByUsername(String username);

    List<User> findAllByOrderByUsernameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<User> findByRoleAndActiveTrue(UserRole role);
}
