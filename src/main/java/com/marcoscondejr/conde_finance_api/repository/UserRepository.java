package com.marcoscondejr.conde_finance_api.repository;

import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    UserDetails findByLogin(String login);

    boolean existsByLogin(String login);

    boolean existsByEmailIgnoreCase(String email);

    Page<User> findAllByStatus(UserStatus status, Pageable pageable);

    long countByStatus(UserStatus status);

    List<User> findAllByAdminTrueAndStatus(UserStatus status);
}
