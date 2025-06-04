package vn.f19.contrast.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.f19.contrast.entity.UserEntity;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, String> {

    @Query(value = "SELECT DISTINCT u.id, u.username, u.first_name, u.last_name, u.email, u.enabled, u.email_verified, u.created_timestamp, " +
           "store_attr.value as store_id, stores.name as store_name " +
           "FROM user_entity u " +
           "LEFT JOIN user_attribute phone ON phone.user_id = u.id AND phone.name = 'phone' " +
           "LEFT JOIN user_attribute gender ON gender.user_id = u.id AND gender.name = 'gender' " +
           "LEFT JOIN user_attribute occupation ON occupation.user_id = u.id AND occupation.name = 'occupation' " +
           "LEFT JOIN user_attribute dob ON dob.user_id = u.id AND dob.name = 'dateOfBirth' " +
           "LEFT JOIN user_attribute store_attr ON store_attr.user_id = u.id AND store_attr.name = 'storeID' " +
           "LEFT JOIN stores_fdw stores ON stores.id::text = store_attr.value " +
           "LEFT JOIN user_group_membership ugm on ugm.user_id = u.id " +
           "LEFT JOIN keycloak_group groups on groups.id = ugm.group_id " +
           "WHERE (:userName IS NULL OR u.username LIKE CONCAT('%', :userName, '%')) " +
           "AND (:fullName IS NULL OR " +
           "    CONCAT(COALESCE(u.first_name, ''), ' ', COALESCE(u.last_name, '')) LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.first_name, '') LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.last_name, '') LIKE CONCAT('%', :fullName, '%')) " +
           "AND (:email IS NULL OR u.email LIKE CONCAT('%', :email, '%')) " +
           "AND (:phoneNumber IS NULL OR phone.value LIKE CONCAT('%', :phoneNumber, '%')) " +
           "AND (:gender IS NULL OR gender.value = :gender) " +
           "AND (:occupation IS NULL OR occupation.value LIKE CONCAT('%', :occupation, '%')) " +
           "AND (:dateOfBirth IS NULL OR dob.value = :dateOfBirth) " +
           "AND (:groupRole IS NULL OR groups.name = :groupRole) " +
           "AND (:storeId IS NULL OR store_attr.value = :storeId)",
           countQuery = "SELECT COUNT(DISTINCT u.id) FROM user_entity u " +
           "LEFT JOIN user_attribute phone ON phone.user_id = u.id AND phone.name = 'phone' " +
           "LEFT JOIN user_attribute gender ON gender.user_id = u.id AND gender.name = 'gender' " +
           "LEFT JOIN user_attribute occupation ON occupation.user_id = u.id AND occupation.name = 'occupation' " +
           "LEFT JOIN user_attribute dob ON dob.user_id = u.id AND dob.name = 'dateOfBirth' " +
           "LEFT JOIN user_attribute store_attr ON store_attr.user_id = u.id AND store_attr.name = 'storeID' " +
           "LEFT JOIN stores_fdw stores ON stores.id::text = store_attr.value " +
           "LEFT JOIN user_group_membership ugm on ugm.user_id = u.id " +
           "LEFT JOIN keycloak_group groups on groups.id = ugm.group_id " +
           "WHERE (:userName IS NULL OR u.username LIKE CONCAT('%', :userName, '%')) " +
           "AND (:fullName IS NULL OR " +
           "    CONCAT(COALESCE(u.first_name, ''), ' ', COALESCE(u.last_name, '')) LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.first_name, '') LIKE CONCAT('%', :fullName, '%') OR " +
           "    COALESCE(u.last_name, '') LIKE CONCAT('%', :fullName, '%')) " +
           "AND (:email IS NULL OR u.email LIKE CONCAT('%', :email, '%')) " +
           "AND (:phoneNumber IS NULL OR phone.value LIKE CONCAT('%', :phoneNumber, '%')) " +
           "AND (:gender IS NULL OR gender.value = :gender) " +
           "AND (:occupation IS NULL OR occupation.value LIKE CONCAT('%', :occupation, '%')) " +
           "AND (:dateOfBirth IS NULL OR dob.value = :dateOfBirth) " +
           "AND (:groupRole IS NULL OR groups.name = :groupRole) " +
           "AND (:storeId IS NULL OR store_attr.value = :storeId)",
           nativeQuery = true)
    Page<Object[]> findByAllCriteria(
            @Param("userName") String userName,
            @Param("fullName") String fullName,
            @Param("email") String email,
            @Param("phoneNumber") String phoneNumber,
            @Param("gender") String gender,
            @Param("occupation") String occupation,
            @Param("dateOfBirth") String dateOfBirth,
            @Param("groupRole") String groupRole,
            @Param("storeId") String storeId,
            Pageable pageable);

    @Query(value = "SELECT COUNT(DISTINCT u.id) FROM user_entity u " +
           "LEFT JOIN user_group_membership ugm on ugm.user_id = u.id " +
           "LEFT JOIN keycloak_group groups on groups.id = ugm.group_id " +
           "WHERE groups.name = :role",
           nativeQuery = true)
    Long countByRole(@Param("role") String role);

    @Query(value = "SELECT COUNT(DISTINCT u.id) FROM user_entity u " +
           "LEFT JOIN user_group_membership ugm on ugm.user_id = u.id " +
           "LEFT JOIN keycloak_group groups on groups.id = ugm.group_id " +
           "WHERE groups.name = :role " +
           "AND u.created_timestamp > :date",
           nativeQuery = true)
    Long countByRoleAndLastLoginDateAfter(@Param("role") String role, @Param("date") Long date);

    @Query(value = "SELECT COUNT(DISTINCT u.id) FROM user_entity u " +
           "LEFT JOIN user_group_membership ugm on ugm.user_id = u.id " +
           "LEFT JOIN keycloak_group groups on groups.id = ugm.group_id " +
           "WHERE groups.name = :role " +
           "AND u.created_timestamp > :date",
           nativeQuery = true)
    Long countByRoleAndCreatedDateAfter(@Param("role") String role, @Param("date") Long date);
}