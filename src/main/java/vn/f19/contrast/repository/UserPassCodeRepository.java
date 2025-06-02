package vn.f19.contrast.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.f19.contrast.entity.UserPassCodeEntity;

import java.util.Optional;

@Repository
public interface UserPassCodeRepository extends JpaRepository<UserPassCodeEntity, Long> {
    Optional<UserPassCodeEntity> findByUserId(String userId);
}
