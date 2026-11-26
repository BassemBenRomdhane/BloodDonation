package tn.blooddonation.auth.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.blooddonation.auth.entity.User;
import tn.blooddonation.common.enums.UserStatus;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByStatus(UserStatus status);

    @Query("""
        select u from User u
        where lower(u.fullName) like lower(concat('%', :q, '%'))
           or lower(u.email) like lower(concat('%', :q, '%'))
        """)
    Page<User> search(@Param("q") String q, Pageable pageable);
}
