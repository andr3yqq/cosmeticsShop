package com.andr3yqq.cosmeticsshop.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByAuth0Sub(String auth0Sub);
    Optional<User> getUserByEmail(String email);
}
