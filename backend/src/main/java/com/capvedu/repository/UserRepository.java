package com.capvedu.repository;

import com.capvedu.model.AuthUser;
import com.capvedu.model.Role;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    Optional<AuthUser> findByNormalizedEmail(String email);

    Optional<AuthUser> findById(long id);

    AuthUser createStudent(String name, String email, String passwordHash);

    AuthUser updateProfileName(long id, String name);

    List<AuthUser> listByRole(Role role, String nombre, String correo, String estado, int page, int pageSize);

    int countByRole(Role role, String nombre, String correo, String estado);

    AuthUser createUser(String name, String email, String passwordHash, Role role);

    AuthUser updateStatus(long id, String newEstado);

    boolean softDelete(long id);
}
