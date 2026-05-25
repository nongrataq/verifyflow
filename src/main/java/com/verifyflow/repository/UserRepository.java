package com.verifyflow.repository;

import com.verifyflow.entity.User;
import com.verifyflow.repository.custom.UserRepositoryCustom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, UserRepositoryCustom {

    Optional<User> findByUsername(String username);

    Optional<User> findByAuthProviderAndProviderId(String authProvider, String providerId);

    Optional<User> findByUsernameOrEmail(String username, String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    @Query("""
           SELECT DISTINCT u FROM User u
             JOIN u.roles r
            WHERE r.name = :roleName
           """)
    List<User> findAllByRoleName(@Param("roleName") String roleName);

    @Query("""
           SELECT DISTINCT u FROM User u
             LEFT JOIN FETCH u.roles
             LEFT JOIN FETCH u.group
            WHERE u.id = :id
           """)
    Optional<User> findByIdWithDetails(@Param("id") Long id);
}
