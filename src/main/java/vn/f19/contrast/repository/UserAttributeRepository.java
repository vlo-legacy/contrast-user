package vn.f19.contrast.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.f19.contrast.entity.UserAttribute;

import java.util.List;

@Repository
public interface UserAttributeRepository extends JpaRepository<UserAttribute, String> {
    
    @Query(value = "SELECT * FROM user_attribute WHERE user_id = :userId", nativeQuery = true)
    List<UserAttribute> findByUserId(@Param("userId") String userId);

} 