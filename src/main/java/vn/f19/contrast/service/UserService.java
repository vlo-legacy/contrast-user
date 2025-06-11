package vn.f19.contrast.service;

import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import vn.f19.contrast.constant.Constant;
import vn.f19.contrast.constant.Gender;
import vn.f19.contrast.dto.*;
import vn.f19.contrast.entity.*;
import vn.f19.contrast.enums.Role;
import vn.f19.contrast.repository.*;
import vn.f19.contrast.util.FileUrlUtils;
import vn.f19.contrast.util.MinioUtils;
import vn.f19.contrast.util.PassCodeUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Slf4j
public class UserService {

    @Autowired
    private Keycloak keycloak;
    @Value("${keycloak.realm}")
    private String realm;
    @Value("${keycloak.clientId}")
    private String clientId;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserAttributeRepository userAttributeRepository;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Autowired
    private OtpRepository otpRepository;

    @Autowired
    private IAuthenticationFacade authenticationFacade;

    @Autowired
    private UserDeviceRepository userDeviceRepository;

    @Autowired
    private UserPassCodeRepository userPassCodeRepository;

    @Autowired
    private MinioUtils minioUtils;

    @Autowired
    private FileUrlUtils fileUrlUtils;

    @Value("${minio.bucketName}")
    private String bucketName;

    private String getFirstName(String fullName) {
        String[] nameParts = fullName.split(" ");
        String firstName = nameParts[0];
        return firstName.trim();
    }

    private String getLastName(String fullName) {
        String lastName = fullName.replace(getFirstName(fullName), "");
        return lastName.trim();
    }

    public ResponseDto registerUser(CreateUserRequest request) {
        try {
            // Validate request
            if (request.getPhoneNumber() == null || request.getPhoneNumber().isEmpty()) {
                return ResponseDto.error("Số điện thoại không được để trống");
            }

            if (request.getPassword() == null || request.getPassword().isEmpty()) {
                return ResponseDto.error("Mật khẩu không được để trống");
            }

            if (request.getFullName() == null || request.getFullName().isEmpty()) {
                return ResponseDto.error("Họ tên không được để trống");
            }

            // Verify OTP if provided
            if (request.getOtpCode() != null && !request.getOtpCode().isEmpty()) {
                    Optional<OtpEntity> otpOptional = otpRepository.findByPhoneNumberAndOtpCodeAndUsedTrueAndExpiryDateAfter(
                            request.getPhoneNumber(),
                            request.getOtpCode(),
                            LocalDateTime.now().minusMinutes(5)
                    );

                    if (otpOptional.isEmpty()) {
                        return ResponseDto.error("Mã OTP không hợp lệ hoặc đã hết hạn");
                    }

                    OtpEntity otp = otpOptional.get();
                    otp.setUsed(true);
                    otpRepository.save(otp);
            }

            // Check if user exists with this phone number
            List<UserRepresentation> existingUsers = keycloak.realm(realm).users().searchByAttributes("phone:" + request.getPhoneNumber());
            if (!existingUsers.isEmpty()) {
                return ResponseDto.error("Số điện thoại đã được đăng ký");
            }

            // Create user
            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(request.getPassword());
            credential.setTemporary(false);

            UserRepresentation user = new UserRepresentation();
            // Use phone number as username for simplicity
            user.setUsername(request.getPhoneNumber());
            user.setFirstName(getFirstName(request.getFullName()));
            user.setLastName(getLastName(request.getFullName()));
            user.setEmail(request.getEmail());
            user.setEnabled(true);
            user.setCredentials(List.of(credential));

            // Set attributes
            Map<String, List<String>> attributes = new HashMap<>();
            attributes.put("phone", List.of(request.getPhoneNumber()));
            attributes.put("dateOfBirth", request.getDateOfBirth() != null ?
                    List.of(request.getDateOfBirth().toString()) : List.of(""));
            attributes.put("gender", request.getGender() != null ? List.of(request.getGender().name()) : List.of(""));
            attributes.put("occupation", request.getOccupation() != null ? List.of(request.getOccupation()) : List.of(""));
            attributes.put("verifyPasscode", List.of("false"));
            user.setAttributes(attributes);

            // Create user in Keycloak
            Response response = keycloak.realm(realm).users().create(user);
            if (response.getStatus() >= 200 && response.getStatus() < 300) {
                String userId = CreatedResponseUtil.getCreatedId(response);

                // Initial default avatar
                UserPassCodeEntity userPassCodeEntity = new UserPassCodeEntity();
                userPassCodeEntity.setUserId(userId);
                userPassCodeEntity.setAvatarUrl(getDefaultAvatarByGender(request.getGender()));

                userPassCodeRepository.save(userPassCodeEntity);

                // Add user to default group if needed
                GroupRepresentation defaultGroup = keycloak.realm(realm).groups().groups("CUSTOMER", 0, 1).get(0);
                keycloak.realm(realm).users().get(userId).joinGroup(defaultGroup.getId());

                return ResponseDto.success("Đăng ký thành công!");
            } else {
                return ResponseDto.error("Lỗi đăng ký: " + response.getStatusInfo().getReasonPhrase());
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Lỗi: " + e.getMessage());
        }
    }

    public ResponseDto createEmployee(CreateUserRequest request) {
        try {
            // Validate request
            if (request.getPhoneNumber() == null || request.getPhoneNumber().isEmpty()) {
                return ResponseDto.error("Số điện thoại không được để trống");
            }

            if (request.getPassword() == null || request.getPassword().isEmpty()) {
                return ResponseDto.error("Mật khẩu không được để trống");
            }

            if (request.getFullName() == null || request.getFullName().isEmpty()) {
                return ResponseDto.error("Họ tên không được để trống");
            }

            // Validate storeID for employee (required)
            if (request.getStoreID() == null || request.getStoreID().isEmpty()) {
                return ResponseDto.error("Mã cửa hàng không được để trống");
            }

            // Check if user exists with this phone number
            List<UserRepresentation> existingUsers = keycloak.realm(realm).users().searchByAttributes("phone:" + request.getPhoneNumber());
            if (!existingUsers.isEmpty()) {
                return ResponseDto.error("Số điện thoại đã được đăng ký");
            }

            // Create user
            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(request.getPassword());
            credential.setTemporary(false);

            UserRepresentation user = new UserRepresentation();
            // Use phone number as username for simplicity
            user.setUsername(request.getPhoneNumber());
            user.setFirstName(getFirstName(request.getFullName()));
            user.setLastName(getLastName(request.getFullName()));
            user.setEmail(request.getEmail());
            user.setEnabled(true);
            user.setCredentials(List.of(credential));

            // Set email if provided
            if (request.getEmail() != null && !request.getEmail().isEmpty()) {
                user.setEmail(request.getEmail());
                user.setEmailVerified(false);
            }

            // Set attributes
            Map<String, List<String>> attributes = new HashMap<>();
            attributes.put("phone", List.of(request.getPhoneNumber()));
            attributes.put("storeID", List.of(request.getStoreID()));
            attributes.put("dateOfBirth", request.getDateOfBirth() != null ?
                    List.of(request.getDateOfBirth().toString()) : List.of(""));
            attributes.put("gender", request.getGender() != null ? List.of(request.getGender().name()) : List.of(""));
            attributes.put("occupation", request.getOccupation() != null ? List.of(request.getOccupation()) : List.of(""));
            user.setAttributes(attributes);

            // Create user in Keycloak
            Response response = keycloak.realm(realm).users().create(user);
            if (response.getStatus() >= 200 && response.getStatus() < 300) {
                String userId = CreatedResponseUtil.getCreatedId(response);

                // Add user to EMPLOYEE group instead of CUSTOMER
                try {
                    GroupRepresentation employeeGroup = keycloak.realm(realm).groups().groups("EMPLOYEE", 0, 1).get(0);
                    keycloak.realm(realm).users().get(userId).joinGroup(employeeGroup.getId());
                    log.info("User {} successfully added to EMPLOYEE group", userId);
                } catch (Exception e) {
                    log.error("Failed to add user to EMPLOYEE group: {}", e.getMessage());
                    // Don't fail the entire operation, just log the error
                }

                return ResponseDto.success("Tạo nhân viên thành công!");
            } else {
                return ResponseDto.error("Lỗi tạo nhân viên: " + response.getStatusInfo().getReasonPhrase());
            }
        } catch (Exception e) {
            log.error("Error creating employee: {}", e.getMessage(), e);
            return ResponseDto.error("Lỗi: " + e.getMessage());
        }
    }

    /**
     * Get employee detail by user ID
     * Validates that the user is actually an employee
     *
     * @param userId The ID of the employee to retrieve
     * @return ResponseDto containing employee information or error message
     */
    public ResponseDto getEmployeeDetail(String userId) {
        try {
            // Check if user exists
            UserRepresentation userRep;
            try {
                userRep = keycloak.realm(realm).users().get(userId).toRepresentation();
            } catch (NotFoundException e) {
                return ResponseDto.error(404, "Không tìm thấy người dùng");
            }

            // Check if user is in EMPLOYEE group
            List<GroupRepresentation> userGroups = keycloak.realm(realm).users().get(userId).groups();
            boolean isEmployee = userGroups.stream()
                    .anyMatch(group -> "EMPLOYEE".equals(group.getName()));

            if (!isEmployee) {
                return ResponseDto.error(400, "Người dùng không phải là nhân viên");
            }

            // Convert to UserDTO
            UserDTO userDTO = convertToUserDTO(userRep);

            // Get user role
            Role role = getUserRole(userId);
            userDTO.setRole(role);

            return ResponseDto.success(userDTO);
        } catch (Exception e) {
            log.error("Error getting employee detail for userId: {}", userId, e);
            return ResponseDto.error("Lỗi khi lấy thông tin nhân viên: " + e.getMessage());
        }
    }

    /**
     * Update employee information
     * Validates that the user is actually an employee and updates their information
     *
     * @param userId  The ID of the employee to update
     * @param request The update request containing the new employee information
     * @return ResponseDto indicating success or failure
     */
    public ResponseDto updateEmployee(String userId, UpdateUserRequest request) {
        try {
            // Check if user exists
            UserRepresentation userRep;
            try {
                userRep = keycloak.realm(realm).users().get(userId).toRepresentation();
            } catch (NotFoundException e) {
                return ResponseDto.error(404, "Không tìm thấy người dùng");
            }

            // Check if user is in EMPLOYEE group
            List<GroupRepresentation> userGroups = keycloak.realm(realm).users().get(userId).groups();
            boolean isEmployee = userGroups.stream()
                    .anyMatch(group -> "EMPLOYEE".equals(group.getName()));

            if (!isEmployee) {
                return ResponseDto.error(400, "Người dùng không phải là nhân viên");
            }

            // Validate storeID if provided (should not be empty for employees)
            if (request.getStoreID() != null && request.getStoreID().trim().isEmpty()) {
                return ResponseDto.error(400, "Mã cửa hàng không được để trống cho nhân viên");
            }

            // Use the existing updateUser method which now handles storeID
            ResponseDto updateResult = updateUser(userId, request);

            if (updateResult.getCode() == 200) {
                return ResponseDto.success("Cập nhật thông tin nhân viên thành công");
            } else {
                return updateResult;
            }

        } catch (Exception e) {
            log.error("Error updating employee for userId: {}", userId, e);
            return ResponseDto.error("Lỗi khi cập nhật thông tin nhân viên: " + e.getMessage());
        }
    }

    private Role getUserRole(String userId) {
        try {
            // Get current user's authentication
            Authentication authentication = authenticationFacade.getAuthentication();
            if (authentication == null) {
                return null;
            }

            // Get the JWT token
            Jwt jwt = (Jwt) authentication.getPrincipal();
            if (jwt == null) {
                return null;
            }

            // Get resource access claims which contain client roles
            Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
            if (resourceAccess == null || !resourceAccess.containsKey(clientId)) {
                return null;
            }

            // Get roles for our client
            Map<String, Object> clientAccess = (Map<String, Object>) resourceAccess.get(clientId);
            if (clientAccess == null || !clientAccess.containsKey("roles")) {
                return null;
            }

            // Get the roles array
            List<String> roles = (List<String>) clientAccess.get("roles");
            if (roles == null || roles.isEmpty()) {
                return null;
            }

            // Find a matching role name in our Role enum
            for (String roleName : roles) {
                try {
                    return Role.valueOf(roleName);
                } catch (IllegalArgumentException e) {
                    // Role name doesn't match any in our enum, continue checking others
                }
            }

            // No matching role found
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Get role for a specific user by their ID from Keycloak
     * This method queries Keycloak directly to get the user's assigned roles
     * 
     * @param userId The ID of the user to get roles for
     * @return Role enum value or null if no role found
     */
    private Role getUserRoleById(String userId) {
        try {
            // Get user's groups from Keycloak
            List<GroupRepresentation> userGroups = keycloak.realm(realm).users().get(userId).groups();

            if (userGroups == null || userGroups.isEmpty()) {
                return null;
            }

            // Check for group membership and map to Role enum
            for (GroupRepresentation group : userGroups) {
                String groupName = group.getName();
                try {
                    // Try to match group name with Role enum
                    return Role.valueOf(groupName);
                } catch (IllegalArgumentException e) {
                    // Group name doesn't match any in our enum, continue checking others
                }
            }

            // No matching role found
            return null;
        } catch (Exception e) {
            log.error("Error getting role for user {}: {}", userId, e.getMessage());
            return null;
        }
    }

    public ResponseDto getCurrentUserInfo() {
        try {
            // Get current user from the authentication facade
            CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
            String userId = currentUser.getId();

            // Get user from Keycloak
            UserRepresentation userRep = keycloak.realm(realm).users().get(userId).toRepresentation();

            // Get user from our database
            Optional<UserEntity> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                // Create user entity if it doesn't exist yet
                UserEntity user = new UserEntity();
                user.setId(userId);
                user.setUserName(userRep.getUsername());
                user.setFirstName(userRep.getFirstName());
                user.setLastName(userRep.getLastName());
                user.setEmail(userRep.getEmail());
                user.setEnabled(userRep.isEnabled());
                user.setEmailVerified(userRep.isEmailVerified());
                user.setCreatedTimestamp(userRep.getCreatedTimestamp());

                // Get attributes
                Map<String, List<String>> attributes = userRep.getAttributes();
                if (attributes != null) {
                    if (attributes.containsKey("phone")) {
                        user.setPhoneNumber(attributes.get("phone").get(0));
                    }
                    if (attributes.containsKey("occupation")) {
                        user.setOccupation(attributes.get("occupation").get(0));
                    }
                    if (attributes.containsKey("gender")) {
                        user.setGender(attributes.get("gender").get(0));
                    }
                    if (attributes.containsKey("dateOfBirth") && attributes.get("dateOfBirth").get(0) != null && !attributes.get("dateOfBirth").get(0).isEmpty()) {
                        user.setDateOfBirth(LocalDate.parse(attributes.get("dateOfBirth").get(0)));
                    }
                }

                userRepository.save(user);
                userOpt = Optional.of(user);
            }

            // Get url avatar
            Optional<UserPassCodeEntity> userPassCodeEntity = userPassCodeRepository.findByUserId(userId);

            UserEntity user = userOpt.get();
            UserDTO userDTO = new UserDTO();
            userDTO.setId(user.getId());
            userDTO.setUserName(user.getUserName());
            userDTO.setFullName(user.getFullName());
            userDTO.setEmail(user.getEmail());
            userDTO.setPhoneNumber(user.getPhoneNumber());
            userDTO.setOccupation(user.getOccupation());
            userDTO.setGender(user.getGender());
            userDTO.setDateOfBirth(user.getDateOfBirth());

            userDTO.setAvatarUrl(userPassCodeEntity.map(UserPassCodeEntity::getAvatarUrl).orElse(null));

            // Get storeID from Keycloak attributes if available
            Map<String, List<String>> keycloakAttributes = userRep.getAttributes();
            if (keycloakAttributes != null && keycloakAttributes.containsKey("storeID")) {
                String storeId = keycloakAttributes.get("storeID").get(0);
                userDTO.setStoreID(storeId);
                // Get store name by store ID
                userDTO.setStoreName(getStoreNameById(storeId));
            }

            // Get user role
            Role role = getUserRole(userId);
            userDTO.setRole(role);

            return ResponseDto.success(userDTO);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Lỗi: " + e.getMessage());
        }
    }

    public PaginatedResponse<UserDTO> queryUsers(QueryUserDTO queryDTO) {
        try {
            // Set default values for pagination if not provided
            int page = queryDTO.getPage();
            int size = queryDTO.getSize();

            Pageable pageable = PageRequest.of(page, size);

            // Convert dateOfBirth to string format if present
            String dateOfBirthStr = null;
            if (queryDTO.getDateOfBirth() != null) {
                dateOfBirthStr = queryDTO.getDateOfBirth().toString();
            }

            // Use the join-based query that includes store name from stores_fdw
            Page<Object[]> userPage = userRepository.findByAllCriteria(
                    queryDTO.getUserName(),
                    queryDTO.getFullName(),
                    queryDTO.getEmail(),
                    queryDTO.getPhoneNumber(),
                    queryDTO.getGender(),
                    queryDTO.getOccupation(),
                    dateOfBirthStr,
                    queryDTO.getRole(),
                    queryDTO.getStoreID(),
                    pageable);

            // Convert Object[] results to DTOs
            List<UserDTO> userDTOs = new ArrayList<>();
            for (Object[] result : userPage.getContent()) {
                // Extract user entity data from Object[] with explicit column mapping
                // Column order: id, username, first_name, last_name, email, enabled, email_verified, created_timestamp, store_id, store_name
                UserEntity user = new UserEntity();
                
                // Map the user entity fields based on the explicit database column order
                user.setId(result[0] != null ? result[0].toString() : null);
                user.setUserName(result[1] != null ? result[1].toString() : null);
                user.setFirstName(result[2] != null ? result[2].toString() : null);
                user.setLastName(result[3] != null ? result[3].toString() : null);
                user.setEmail(result[4] != null ? result[4].toString() : null);
                user.setEnabled(result[5] != null ? (Boolean) result[5] : null);
                // Skip email_verified (result[6]) as it's not used in the DTO
                
                // Handle createdTimestamp more defensively  
                if (result[7] != null) {
                    try {
                        if (result[7] instanceof Number) {
                            user.setCreatedTimestamp(((Number) result[7]).longValue());
                        } else if (result[7] instanceof String) {
                            user.setCreatedTimestamp(Long.parseLong(result[7].toString()));
                        }
                    } catch (Exception e) {
                        log.warn("Could not parse createdTimestamp for user {}: {}", result[0], e.getMessage());
                        // Set to null or default value if parsing fails
                        user.setCreatedTimestamp(null);
                    }
                }

                UserDTO dto = convertEntityToDTO(user);

                // Get store information from the query result
                // store_id is at index 8, store_name is at index 9
                if (result[8] != null) {
                    dto.setStoreID(result[8].toString());
                }
                if (result[9] != null) {
                    dto.setStoreName(result[9].toString());
                }

                // Fetch additional attributes for other fields
                List<UserAttribute> attributes = userAttributeRepository.findByUserId(user.getId());
                Map<String, String> attributeMap = new HashMap<>();

                // Put all attributes in a map for easier access
                for (UserAttribute attr : attributes) {
                    attributeMap.put(attr.getName(), attr.getValue());
                }

                // Set values from attributes if they exist
                if (attributeMap.containsKey("phone")) {
                    dto.setPhoneNumber(attributeMap.get("phone"));
                }

                if (attributeMap.containsKey("occupation")) {
                    dto.setOccupation(attributeMap.get("occupation"));
                }

                if (attributeMap.containsKey("gender")) {
                    dto.setGender(attributeMap.get("gender"));
                }

                // Only set storeID from attributes if not already set from query result
                if (dto.getStoreID() == null && attributeMap.containsKey("storeID")) {
                    dto.setStoreID(attributeMap.get("storeID"));
                }

                if (attributeMap.containsKey("dateOfBirth") && !attributeMap.get("dateOfBirth").isEmpty()) {
                    try {
                        dto.setDateOfBirth(LocalDate.parse(attributeMap.get("dateOfBirth")));
                    } catch (Exception e) {
                        // Skip if date is invalid
                    }
                }

                // Get user role
                Role role = getUserRoleById(user.getId());
                dto.setRole(role);

                userDTOs.add(dto);
            }

            return new PaginatedResponse<>(userDTOs, (int) userPage.getTotalElements(), page, size);
        } catch (Exception e) {
            e.printStackTrace();
            return PaginatedResponse.error("Error querying users: " + e.getMessage());
        }
    }

    /**
     * Query users and return the result as a ResponseDto
     * 
     * @param queryDTO The query parameters
     * @return ResponseDto containing the paginated result
     */
    public ResponseDto queryUsersWithResponse(QueryUserDTO queryDTO) {
        try {
            PaginatedResponse<UserDTO> paginatedResponse = queryUsers(queryDTO);
            if (paginatedResponse.getStatus() == 1) {
                return ResponseDto.success(paginatedResponse);
            } else {
                return ResponseDto.error(paginatedResponse.getError());
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Error querying users: " + e.getMessage());
        }
    }

    private UserDTO convertEntityToDTO(UserEntity user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUserName(user.getUserName());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setPhoneNumber(user.getPhoneNumber());
        dto.setOccupation(user.getOccupation());
        dto.setGender(user.getGender());
        dto.setDateOfBirth(user.getDateOfBirth());
        dto.setRole(null);
        return dto;
    }

    private UserDTO convertToUserDTO(UserRepresentation user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUserName(user.getUsername());
        dto.setFullName((user.getFirstName() != null ? user.getFirstName() : "") + " " +
                (user.getLastName() != null ? user.getLastName() : ""));
        dto.setEmail(user.getEmail());
        dto.setRole(null);

        Map<String, List<String>> attributes = user.getAttributes();
        if (attributes != null) {
            if (attributes.containsKey("phone")) {
                dto.setPhoneNumber(attributes.get("phone").get(0));
            }
            if (attributes.containsKey("occupation")) {
                dto.setOccupation(attributes.get("occupation").get(0));
            }
            if (attributes.containsKey("gender")) {
                dto.setGender(attributes.get("gender").get(0));
            }
            if (attributes.containsKey("storeID")) {
                String storeId = attributes.get("storeID").get(0);
                dto.setStoreID(storeId);
                // Get store name by store ID
                dto.setStoreName(getStoreNameById(storeId));
            }
            if (attributes.containsKey("dateOfBirth") && !attributes.get("dateOfBirth").get(0).isEmpty()) {
                try {
                    dto.setDateOfBirth(LocalDate.parse(attributes.get("dateOfBirth").get(0)));
                } catch (Exception e) {
                    // Skip if date is invalid
                }
            }
        }

        return dto;
    }

    /**
     * Helper method to get store name by store ID from stores_fdw table
     * @param storeId The store ID to lookup
     * @return Store name or null if not found
     */
    private String getStoreNameById(String storeId) {
        try {
            if (storeId == null || storeId.trim().isEmpty()) {
                return null;
            }
            
            String query = "SELECT name FROM stores_fdw WHERE id::text = ?1";
            jakarta.persistence.Query nativeQuery = entityManager.createNativeQuery(query);
            nativeQuery.setParameter(1, storeId);
            
            Object result = nativeQuery.getSingleResult();
            return result != null ? result.toString() : null;
        } catch (Exception e) {
            log.debug("Could not find store name for storeId: {}, error: {}", storeId, e.getMessage());
            return null;
        }
    }

    /**
     * Retrieves a user by their ID from Keycloak
     *
     * @param userId The ID of the user to retrieve
     * @return ResponseDto containing user information or error message
     */
    public ResponseDto getUserById(String userId) {
        try {
            // Get user from Keycloak
            UserRepresentation userRep = keycloak.realm(realm).users().get(userId).toRepresentation();
            if (userRep == null) {
                return ResponseDto.error(404, "User not found");
            }

            // Convert to UserDTO
            UserDTO userDTO = convertToUserDTO(userRep);

            // Get user role
            Role role = getUserRole(userId);
            userDTO.setRole(role);

            // Return success response with user data
            return ResponseDto.success(userDTO);
        } catch (NotFoundException e) {
            return ResponseDto.error(404, "User not found");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Error retrieving user: " + e.getMessage());
        }
    }

    /**
     * Updates a user's information in Keycloak
     *
     * @param userId  The ID of the user to update
     * @param request The update request containing the new user information
     * @return ResponseDto indicating success or failure
     */
    public ResponseDto updateUser(String userId, UpdateUserRequest request) {
        try {
            // Check if user exists
            try {
                keycloak.realm(realm).users().get(userId).toRepresentation();
            } catch (NotFoundException e) {
                return ResponseDto.error(404, "User not found");
            }

            // Create UserRepresentation for update
            UserRepresentation userRep = new UserRepresentation();

            // Set basic user information if provided
            if (request.getEmail() != null) {
                userRep.setEmail(request.getEmail());
            }

            if (request.getFullName() != null) {
                userRep.setFirstName(getFirstName(request.getFullName()));
                userRep.setLastName(getLastName(request.getFullName()));
            }

            // Update attributes
            Map<String, List<String>> attributes = new HashMap<>();

            if (request.getPhoneNumber() != null) {
                attributes.put("phone", Collections.singletonList(request.getPhoneNumber()));
            }

            if (request.getGender() != null) {
                attributes.put("gender", Collections.singletonList(request.getGender()));
            }

            if (request.getOccupation() != null) {
                attributes.put("occupation", Collections.singletonList(request.getOccupation()));
            }

            if (request.getDateOfBirth() != null) {
                attributes.put("dateOfBirth", Collections.singletonList(request.getDateOfBirth().toString()));
            }

            if (request.getStoreID() != null) {
                attributes.put("storeID", Collections.singletonList(request.getStoreID()));
            }

            // Only set attributes if there are updates
            if (!attributes.isEmpty()) {
                // Get existing attributes to preserve those not being updated
                UserRepresentation existingUser = keycloak.realm(realm).users().get(userId).toRepresentation();
                Map<String, List<String>> existingAttributes = existingUser.getAttributes();

                // If existing attributes exist, preserve those not being updated
                if (existingAttributes != null) {
                    for (Map.Entry<String, List<String>> entry : existingAttributes.entrySet()) {
                        if (!attributes.containsKey(entry.getKey())) {
                            attributes.put(entry.getKey(), entry.getValue());
                        }
                    }
                }

                userRep.setAttributes(attributes);
            }

            // Update user in Keycloak
            keycloak.realm(realm).users().get(userId).update(userRep);

            // If password is provided, update it
            if (request.getPassword() != null && !request.getPassword().isEmpty()) {
                CredentialRepresentation credential = new CredentialRepresentation();
                credential.setType(CredentialRepresentation.PASSWORD);
                credential.setValue(request.getPassword());
                credential.setTemporary(false);

                keycloak.realm(realm).users().get(userId).resetPassword(credential);
            }

            // If role is provided, update it
            if (request.getRole() != null) {
                AssignRoleRequest roleRequest = new AssignRoleRequest(request.getRole());
                ResponseDto roleResponse = assignRoleToUser(userId, roleRequest);

                if (roleResponse.getCode() != 200) {
                    // If role assignment fails, still continue with user update but return warning
                    return ResponseDto.warning(
                            "User updated successfully but role assignment failed: " + roleResponse.getMsg());
                }
            }

            return ResponseDto.success("User updated successfully");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Error updating user: " + e.getMessage());
        }
    }

    /**
     * Deletes a user from Keycloak
     *
     * @param userId The ID of the user to delete
     * @return ResponseDto indicating success or failure
     */
    public ResponseDto deleteUser(String userId) {
        try {
            // Check if user exists
            try {
                keycloak.realm(realm).users().get(userId).toRepresentation();
            } catch (NotFoundException e) {
                return ResponseDto.error(404, "User not found");
            }

            // Delete user from Keycloak
            Response response = keycloak.realm(realm).users().delete(userId);

            if (response.getStatus() >= 200 && response.getStatus() < 300) {
                return ResponseDto.success("User deleted successfully");
            } else {
                return ResponseDto.error("Failed to delete user: " + response.getStatusInfo().getReasonPhrase());
            }
        } catch (NotFoundException e) {
            return ResponseDto.error(404, "User not found");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Error deleting user: " + e.getMessage());
        }
    }

    public ResponseDto deleteCurrentUser() {
        try {
            // Get current user from the authentication facade
            CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
            String userId = currentUser.getId();

            // Check if user exists
            try {
                keycloak.realm(realm).users().get(userId).toRepresentation();
            } catch (NotFoundException e) {
                return ResponseDto.error(404, "Không tìm thấy người dùng hiện tại");
            }

            // Delete related data from our database first
            try {
                // Delete user passcode if exists
                userPassCodeRepository.findByUserId(userId).ifPresent(userPassCodeRepository::delete);

                // Delete user devices if exist
                userDeviceRepository.deleteByUserId(userId);

                log.info("Deleted related user data for userId: {}", userId);
            } catch (Exception e) {
                log.warn("Warning: Could not delete some related user data for userId: {}, error: {}", userId, e.getMessage());
            }

            // Delete user from Keycloak
            Response response = keycloak.realm(realm).users().delete(userId);

            if (response.getStatus() >= 200 && response.getStatus() < 300) {
                log.info("Successfully deleted current user with userId: {}", userId);
                return ResponseDto.success("Xóa tài khoản thành công");
            } else {
                return ResponseDto.error("Không thể xóa tài khoản: " + response.getStatusInfo().getReasonPhrase());
            }
        } catch (NotFoundException e) {
            return ResponseDto.error(404, "Không tìm thấy người dùng hiện tại");
        } catch (Exception e) {
            log.error("Error deleting current user", e);
            return ResponseDto.error("Lỗi khi xóa tài khoản: " + e.getMessage());
        }
    }

    public ResponseDto updateUserInfo(UpdateUserInfoRequest request) {
        CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
        String userId = currentUser.getId();

        try {
            // Check if user exists
            try {
                keycloak.realm(realm).users().get(userId).toRepresentation();
            } catch (NotFoundException e) {
                return ResponseDto.error(404, "User not found");
            }

            // Create UserRepresentation for update
            UserRepresentation userRep = new UserRepresentation();

            // Set basic user information if provided
            if (request.getEmail() != null) {
                userRep.setEmail(request.getEmail());
            }

            if (request.getFullName() != null) {
                userRep.setFirstName(getFirstName(request.getFullName()));
                userRep.setLastName(getLastName(request.getFullName()));
            }

            // Update attributes
            Map<String, List<String>> attributes = new HashMap<>();

            if (request.getPhoneNumber() != null) {
                attributes.put("phone", Collections.singletonList(request.getPhoneNumber()));
            }

            if (request.getGender() != null) {
                attributes.put("gender", Collections.singletonList(request.getGender().name()));
            }

            if (request.getOccupation() != null) {
                attributes.put("occupation", Collections.singletonList(request.getOccupation()));
            }

            // Only set attributes if there are updates
            if (!attributes.isEmpty()) {
                // Get existing attributes to preserve those not being updated
                UserRepresentation existingUser = keycloak.realm(realm).users().get(userId).toRepresentation();
                Map<String, List<String>> existingAttributes = existingUser.getAttributes();

                // If existing attributes exist, preserve those not being updated
                if (existingAttributes != null) {
                    for (Map.Entry<String, List<String>> entry : existingAttributes.entrySet()) {
                        if (!attributes.containsKey(entry.getKey())) {
                            attributes.put(entry.getKey(), entry.getValue());
                        }
                    }
                }

                userRep.setAttributes(attributes);
            }

            try {
                // Update user in Keycloak
                keycloak.realm(realm).users().get(userId).update(userRep);
            } catch (ClientErrorException e) {
                if (e.getResponse().getStatus() == 409) {
                    // Xử lý lỗi trùng email hoặc số điện thoại
                    return ResponseDto.error(409, "Email hoặc số điện thoại đã tồn tại.");
                } else {
                    // Xử lý lỗi khác
                    return ResponseDto.error("Lỗi cập nhật user: " + e.getMessage());
                }
            }

            return ResponseDto.success("Cập nhật user thành công");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Error updating user: " + e.getMessage());
        }
    }

    public ResponseDto updatePassCode(UpdatePasscodeRequestDTO updatePasscodeRequestDTO) {
        // Check if user exists
        try {
            CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
            String userId = currentUser.getId();

            Optional<UserPassCodeEntity> userPassCodeEntityOptional = userPassCodeRepository.findByUserId(userId);
            UserPassCodeEntity userPassCodeEntity;
            if (userPassCodeEntityOptional.isPresent()) {
                userPassCodeEntity = userPassCodeEntityOptional.get();

                if (ObjectUtils.isNotEmpty(userPassCodeEntity.getPasscode())) {
                    if (!PassCodeUtil.matchPassword(updatePasscodeRequestDTO.getOldPasscode(), userPassCodeEntity.getPasscode())) {
                        return ResponseDto.error(400, "Passcode cũ không đúng");
                    }

                    if (PassCodeUtil.isSamePasscode(updatePasscodeRequestDTO.getNewPasscode(), userPassCodeEntity.getPasscode())) {
                        return ResponseDto.error(400, "Passcode mới không được trùng lặp");
                    }
                }
            } else {
                userPassCodeEntity = new UserPassCodeEntity();
                userPassCodeEntity.setUserId(userId);
            }

            userPassCodeEntity.setPasscode(PassCodeUtil.hashPassword(updatePasscodeRequestDTO.getNewPasscode()));
            userPassCodeRepository.save(userPassCodeEntity);

            if (ObjectUtils.isNotEmpty(currentUser.getVerifiedPassword()) && !currentUser.getVerifiedPassword()) {
                UserRepresentation existingUser;
                try {
                    existingUser = keycloak.realm(realm).users().get(userId).toRepresentation();
                } catch (NotFoundException e) {
                    return ResponseDto.error(404, "User not found");
                }

                UserRepresentation userRep = new UserRepresentation();

                // Update attributes
                Map<String, List<String>> updatedAttributes = new HashMap<>();
                updatedAttributes.put("verifyPasscode", Collections.singletonList("true"));

                Map<String, List<String>> existingAttributes = existingUser.getAttributes();

                if (existingAttributes != null) {
                    existingAttributes.forEach(updatedAttributes::putIfAbsent);
                }

                userRep.setAttributes(updatedAttributes);

                try {
                    // Update user in Keycloak
                    keycloak.realm(realm).users().get(userId).update(userRep);
                } catch (ClientErrorException e) {
                    return ResponseDto.error("Lỗi cập nhật user: " + e.getMessage());
                }
            }

            return ResponseDto.success("Cập nhật passcode thành công");
        } catch (NotFoundException e) {
            return ResponseDto.error(404, "Không tìm thấy user");
        }
    }

    public ResponseDto updateAvatarUrl(MultipartFile avatarFile) {
        try {
            CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
            String userId = currentUser.getId();

            Optional<UserPassCodeEntity> userPassCodeEntityOptional = userPassCodeRepository.findByUserId(userId);
            UserPassCodeEntity userPassCodeEntity;

            if (userPassCodeEntityOptional.isPresent()) {
                userPassCodeEntity = userPassCodeEntityOptional.get();

                if (ObjectUtils.isNotEmpty(userPassCodeEntity.getAvatarUrl())) {
                    try {
                        minioUtils.removeFile(bucketName, userPassCodeEntity.getAvatarUrl());
                    } catch (Exception e) {
                        log.error("Lỗi khi xóa ảnh cũ: {}", e.getMessage());
                    }
                }
            } else {
                userPassCodeEntity = new UserPassCodeEntity();
                userPassCodeEntity.setUserId(userId);
            }

            if (avatarFile != null && !avatarFile.isEmpty()) {
                String imageUrl = uploadAvatarImage(avatarFile);
                userPassCodeEntity.setAvatarUrl(imageUrl);
            }

            userPassCodeEntity = userPassCodeRepository.save(userPassCodeEntity);

            return ResponseDto.success(new UpdateAvatarResDTO(userPassCodeEntity.getAvatarUrl()));
        } catch (Exception e) {
            throw new RuntimeException("Không thể tạo sản phẩm: " + e.getMessage());
        }
    }

    public ResponseDto getAvatarUrl() {
        CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
        String userId = currentUser.getId();

        // Get user from our database
        Optional<UserPassCodeEntity> userPassCodeEntity = userPassCodeRepository.findByUserId(userId);
        String urlAvatar = null;
        if (userPassCodeEntity.isPresent()) {
            urlAvatar = userPassCodeEntity.get().getAvatarUrl();
        }
        return ResponseDto.success(fileUrlUtils.buildFileUrl(urlAvatar));
    }

    public ResponseDto verifyPassCode(PassCodeRequestDTO passCodeRequestDTO) {
        try {
            CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
            String userId = currentUser.getId();

            UserPassCodeEntity userPassCodeEntity = userPassCodeRepository.findByUserId(userId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy user"));

            String hashedPasscode = userPassCodeEntity.getPasscode();
            boolean matchPassword = PassCodeUtil.matchPassword(passCodeRequestDTO.getPasscode(), hashedPasscode);

            if (!matchPassword) {
                return ResponseDto.error(400, "Passcode không hợp lệ");
            }

            return ResponseDto.success(true);
        } catch (NotFoundException e) {
            return ResponseDto.error(404, "Không tìm thấy user");
        }
    }

    public ResponseDto assignRoleToUser(String userId, AssignRoleRequest request) {
        try {
            // Check if user exists
            try {
                UserRepresentation userRep = keycloak.realm(realm).users().get(userId).toRepresentation();
            } catch (NotFoundException e) {
                return ResponseDto.error(404, "Không tìm thấy người dùng");
            }

            // Convert Role enum to role name
            String roleName = request.getRole().name();

            // Find client ID first
            String clientUUID = null;
            List<ClientRepresentation> clients = keycloak.realm(realm).clients().findByClientId(clientId);
            if (clients.isEmpty()) {
                return ResponseDto.error("Không tìm thấy client: " + clientId);
            }
            clientUUID = clients.get(0).getId();

            // Get all current client roles for the user
            List<RoleRepresentation> currentRoles = keycloak.realm(realm).users().get(userId)
                    .roles().clientLevel(clientUUID).listAll();

            // Remove all current roles if any exist
            if (!currentRoles.isEmpty()) {
                keycloak.realm(realm).users().get(userId)
                        .roles().clientLevel(clientUUID).remove(currentRoles);
            }

            // Get role from client roles
            RoleRepresentation role = null;
            try {
                role = keycloak.realm(realm).clients().get(clientUUID).roles().get(roleName).toRepresentation();
            } catch (NotFoundException e) {
                // Create role if not exists
                RoleRepresentation newRole = new RoleRepresentation();
                newRole.setName(roleName);
                newRole.setDescription("Auto-generated role: " + roleName);
                keycloak.realm(realm).clients().get(clientUUID).roles().create(newRole);
                role = keycloak.realm(realm).clients().get(clientUUID).roles().get(roleName).toRepresentation();
            }

            // Assign new role to user
            keycloak.realm(realm).users().get(userId)
                    .roles().clientLevel(clientUUID).add(List.of(role));

            return ResponseDto.success("Gán vai trò " + roleName + " cho người dùng thành công");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseDto.error("Lỗi khi gán vai trò: " + e.getMessage());
        }
    }

    public ResponseDto getAll(Pageable pageable) {
        int offset = (int) pageable.getOffset();
        int limit = pageable.getPageSize();
        List<UserDTO> userRepresentations = keycloak.realm(realm).users().list(offset, limit)
                .stream().map(this::convertToUserDTO).toList();

        int totalUsers = keycloak.realm(realm).users().count();
        PaginatedResponse<UserDTO> pageResponse = new PaginatedResponse<>(userRepresentations, totalUsers, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseDto.success(pageResponse);
    }

    public ResponseDto getDevices(String userId) {
        List<UserDevice> userDevices = userDeviceRepository.findByUserId(userId);
        return ResponseDto.success(userDevices.stream().filter(UserDevice::isActive).toList());
    }

    private String uploadAvatarImage(MultipartFile image) {
        try {
            CurrentUserDto currentUser = authenticationFacade.getCurrentUser();
            String userId = currentUser.getId();

            Optional<UserPassCodeEntity> userPassCodeOptional = userPassCodeRepository.findByUserId(userId);
            UserPassCodeEntity userPassCodeEntity;

            if (userPassCodeOptional.isPresent()) {
                userPassCodeEntity = userPassCodeOptional.get();

                if (ObjectUtils.isNotEmpty(userPassCodeEntity.getAvatarUrl())
                        && !StringUtils.startsWith(userPassCodeEntity.getAvatarUrl(), Constant.MINIO_PATH_CONFIG.AVATAR_DEFAULT_PATH)) {
                    try {
                        minioUtils.removeFile(bucketName, userPassCodeEntity.getAvatarUrl());
                    } catch (Exception e) {
                        log.error("Lỗi khi xóa ảnh cũ: {}", e.getMessage());
                    }
                }
            } else {
                userPassCodeEntity = new UserPassCodeEntity();
                userPassCodeEntity.setUserId(userId);
            }

            // Generate unique filename
            String originalFilename = image.getOriginalFilename();
            String extension = originalFilename != null ? originalFilename.substring(originalFilename.lastIndexOf(".")) : ".jpg";
            String filename = Constant.MINIO_PATH_CONFIG.AVATAR_USER + UUID.randomUUID() + extension;

            // Upload file to Minio
            minioUtils.uploadFile(bucketName, image, filename, image.getContentType());

            return filename;
        } catch (Exception e) {
            log.error("Error uploading avatar image: ", e);
            throw new RuntimeException("Không thể tải lên hình ảnh: " + e.getMessage());
        }
    }

    private String getDefaultAvatarByGender (Gender gender) {
        if (gender.equals(Gender.MALE)) {
            return Constant.MINIO_PATH_CONFIG.DEFAULT_MALE_AVATAR;
        }

        if (gender.equals(Gender.FEMALE)) {
            return Constant.MINIO_PATH_CONFIG.DEFAULT_FEMALE_AVATAR;
        }

        return Constant.MINIO_PATH_CONFIG.DEFAULT_OTHER_AVATAR;
    }
}