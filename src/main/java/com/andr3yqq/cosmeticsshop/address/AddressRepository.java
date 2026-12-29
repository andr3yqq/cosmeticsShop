package com.andr3yqq.cosmeticsshop.address;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    @Query("SELECT a FROM User u JOIN u.address a WHERE u.id = :userId")
    Optional<Address> findByUserId(@Param("userId") Long userId);
}
