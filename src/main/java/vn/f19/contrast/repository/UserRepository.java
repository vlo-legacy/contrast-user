package vn.f19.contrast.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.f19.contrast.entity.UserEntity;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, String> {

    @Query(value = "SELECT DISTINCT u.* FROM user_entity u " +
           "LEFT JOIN user_attribute phone ON phone.user_id = u.id AND phone.name = 'phone' " +
           "LEFT JOIN user_attribute gender ON gender.user_id = u.id AND gender.name = 'gender' " +
           "LEFT JOIN user_attribute occupation ON occupation.user_id = u.id AND occupation.name = 'occupation' " +
           "LEFT JOIN user_attribute dob ON dob.user_id = u.id AND dob.name = 'dateOfBirth' " +
           "WHERE (:userName IS NULL OR u.username LIKE CONCAT('%', :userName, '%')) " +
           "AND (:fullName IS NULL OR " +
           "    CONCAT(COALESCE(u.first_name, ''), ' ', COALESCE(u.last_name, '')) LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.first_name, '') LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.last_name, '') LIKE CONCAT('%', :fullName, '%')) " +
           "AND (:email IS NULL OR u.email LIKE CONCAT('%', :email, '%')) " +
           "AND (:phoneNumber IS NULL OR phone.value LIKE CONCAT('%', :phoneNumber, '%')) " +
           "AND (:gender IS NULL OR gender.value = :gender) " +
           "AND (:occupation IS NULL OR occupation.value LIKE CONCAT('%', :occupation, '%')) " +
           "AND (:dateOfBirth IS NULL OR dob.value = :dateOfBirth)",
           countQuery = "SELECT COUNT(DISTINCT u.id) FROM user_entity u " +
           "LEFT JOIN user_attribute phone ON phone.user_id = u.id AND phone.name = 'phone' " +
           "LEFT JOIN user_attribute gender ON gender.user_id = u.id AND gender.name = 'gender' " +
           "LEFT JOIN user_attribute occupation ON occupation.user_id = u.id AND occupation.name = 'occupation' " +
           "LEFT JOIN user_attribute dob ON dob.user_id = u.id AND dob.name = 'dateOfBirth' " +
           "WHERE (:userName IS NULL OR u.username LIKE CONCAT('%', :userName, '%')) " +
           "AND (:fullName IS NULL OR " +
           "    CONCAT(COALESCE(u.first_name, ''), ' ', COALESCE(u.last_name, '')) LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.first_name, '') LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.last_name, '') LIKE CONCAT('%', :fullName, '%')) " +
           "AND (:email IS NULL OR u.email LIKE CONCAT('%', :email, '%')) " +
           "AND (:phoneNumber IS NULL OR phone.value LIKE CONCAT('%', :phoneNumber, '%')) " +
           "AND (:gender IS NULL OR gender.value = :gender) " +
           "AND (:occupation IS NULL OR occupation.value LIKE CONCAT('%', :occupation, '%')) " +
           "AND (:dateOfBirth IS NULL OR dob.value = :dateOfBirth)",
           nativeQuery = true)
    Page<UserEntity> findByAllCriteria(
            @Param("userName") String userName,
            @Param("fullName") String fullName,
            @Param("email") String email,
            @Param("phoneNumber") String phoneNumber,
            @Param("gender") String gender,
            @Param("occupation") String occupation,
            @Param("dateOfBirth") String dateOfBirth,
            Pageable pageable);

}