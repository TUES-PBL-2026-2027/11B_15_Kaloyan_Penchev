package com.scout.auth.internal.repository;

import java.util.Optional;
import java.util.UUID;

import com.scout.auth.internal.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, UUID> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<User> findByEmail(String email);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<User> findById(UUID id);

	User save(User user);

	void delete(User user);

}
