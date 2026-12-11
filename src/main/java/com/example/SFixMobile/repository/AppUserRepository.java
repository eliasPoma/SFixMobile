package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);
    boolean existsByUsernameAndIdNot(String username, Long id);
}
