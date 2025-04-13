package vn.f19.contrast.service;

import jakarta.persistence.Query;
import jakarta.ws.rs.core.Response;
import org.keycloak.TokenVerifier;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.AccessToken;
import org.keycloak.representations.idm.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import vn.f19.contrast.dto.PaginatedResponse;
import vn.f19.contrast.dto.QueryUserDTO;
import vn.f19.contrast.dto.ResponseDto;
import vn.f19.contrast.dto.UserDTO;
import vn.f19.contrast.entity.UserEntity;
import vn.f19.contrast.repository.UserRepository;
import vn.f19.contrast.dto.CreateUserRequest;
import vn.f19.contrast.repository.OtpRepository;
import vn.f19.contrast.entity.OtpEntity;
import java.time.LocalDateTime;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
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
	private jakarta.persistence.EntityManager entityManager;

	@Autowired
	private OtpRepository otpRepository;

	public ResponseDto createUser(UserDTO userDTO) {
		try {
			List<UserRepresentation> existingUsers = keycloak.realm(realm).users().search(userDTO.getUserName());
			if (!existingUsers.isEmpty()) {
				return ResponseDto.error("Tài khoản đã tồn tại !");
			}

			if (userDTO.getEmail() != null && !userDTO.getEmail().isEmpty()) {
				List<UserRepresentation> existingEmails = keycloak.realm(realm).users()
						.searchByEmail(userDTO.getEmail(), true);
				if (!existingEmails.isEmpty()) {
					return ResponseDto.error("Email đã tồn tại !");
				}
			}

			String password = generateRandomPassword();

			CredentialRepresentation credential = new CredentialRepresentation();
			credential.setType(CredentialRepresentation.PASSWORD);
			credential.setValue(password);
			credential.setTemporary(false);

			UserRepresentation user = new UserRepresentation();
			user.setUsername(userDTO.getUserName());
			user.setFirstName(getFirstName(userDTO.getFullName()));
			user.setLastName(getLastName(userDTO.getFullName()));
			user.setEmail(userDTO.getEmail());
			user.setEnabled(true);
			user.setCredentials(List.of(credential));

			Map<String, List<String>> attributes = new HashMap<>();
			attributes.put("unitManagement",
					userDTO.getUnitManagement() != null && !userDTO.getUnitManagement().isEmpty()
							? List.of(userDTO.getUnitManagement())
							: List.of(""));
			attributes.put("phone",
					userDTO.getPhone() != null && !userDTO.getPhone().isEmpty() ? List.of(userDTO.getPhone())
							: List.of(""));
			attributes.put("position",
					userDTO.getPosition() != null && !userDTO.getPosition().isEmpty() ? List.of(userDTO.getPosition())
							: List.of(""));
			attributes.put("des",
					userDTO.getDes() != null && !userDTO.getDes().isEmpty() ? List.of(userDTO.getDes()) : List.of(""));

			attributes.put("passwordChanged", List.of("false"));

			user.setAttributes(attributes);

			Response response = keycloak.realm(realm).users().create(user);
			String userId = CreatedResponseUtil.getCreatedId(response);

			if (userDTO.getGroup() != null && !userDTO.getGroup().isEmpty()) {
				for (String groupId : userDTO.getGroup()) {
					keycloak.realm(realm).users().get(userId).joinGroup(groupId);
				}
			}

			if (userDTO.getEmail() != null && !userDTO.getEmail().isEmpty()) {
				try {
					//emailService.sendAccountCredentials(userDTO.getEmail(), userDTO.getUserName(), password);
				} catch (Exception e) {
					System.out.println(" Lỗi: " + e.getMessage());
				}
			}

			return ResponseDto.success("Tạo tài khoản thành công, Mật khẩu: " + password);
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	/**
	 * Generate a random password
	 *
	 * @return a random password
	 */
	private String generateRandomPassword() {
		String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()";
		StringBuilder sb = new StringBuilder();
		java.util.Random random = new java.util.Random();

		for (int i = 0; i < 10; i++) {
			int index = random.nextInt(chars.length());
			sb.append(chars.charAt(index));
		}

		return sb.toString();
	}

	public ResponseDto getUser(String userId) {
		try {
			UserRepresentation userRepresentation = keycloak.realm(realm).users().get(userId).toRepresentation();

			UserDTO userDTO = new UserDTO();
			userDTO.setUserName(userRepresentation.getUsername());
			userDTO.setEmail(userRepresentation.getEmail());
			userDTO.setId(userRepresentation.getId());

			String fullName = "";
			if (userRepresentation.getFirstName() != null) {
				fullName += userRepresentation.getFirstName();
			}
			if (userRepresentation.getLastName() != null) {
				if (!fullName.isEmpty()) {
					fullName += " ";
				}
				fullName += userRepresentation.getLastName();
			}
			userDTO.setFullName(fullName);

			Map<String, List<String>> attributes = userRepresentation.getAttributes();
			if (attributes != null) {
				if (attributes.containsKey("phone")) {
					userDTO.setPhone(attributes.get("phone").get(0));
				}

				if (attributes.containsKey("position")) {
					userDTO.setPosition(attributes.get("position").get(0));
				}

				if (attributes.containsKey("unitManagement")) {
					userDTO.setUnitManagement(attributes.get("unitManagement").get(0));
				}

				if (attributes.containsKey("des")) {
					userDTO.setDes(attributes.get("des").get(0));
				}

			}

			List<GroupRepresentation> userGroups = keycloak.realm(realm).users().get(userId).groups();
			if (!userGroups.isEmpty()) {
				List<String> groupIds = new ArrayList<>();
				List<String> groupNames = new ArrayList<>();

				for (GroupRepresentation group : userGroups) {
					groupIds.add(group.getId());
					groupNames.add(group.getName());
				}

				userDTO.setGroup(groupIds);
				userDTO.setGroupName(groupNames);
			}

			return ResponseDto.success(userDTO);
		} catch (Exception e) {
			return ResponseDto.error("Không tìm thấy user");
		}
	}

	public ResponseDto getAllUsers() {
		try {
			List<UserRepresentation> userRepresentations = keycloak.realm(realm).users().list();

			List<UserDTO> userDTOs = new ArrayList<>();

			for (UserRepresentation userRepresentation : userRepresentations) {
				UserDTO userDTO = new UserDTO();
				String userId = userRepresentation.getId();
				userDTO.setUserName(userRepresentation.getUsername());
				userDTO.setEmail(userRepresentation.getEmail());
				userDTO.setId(userId);

				String fullName = "";
				if (userRepresentation.getFirstName() != null) {
					fullName += userRepresentation.getFirstName();
				}
				if (userRepresentation.getLastName() != null) {
					if (!fullName.isEmpty()) {
						fullName += " ";
					}
					fullName += userRepresentation.getLastName();
				}
				userDTO.setFullName(fullName);

				Map<String, List<String>> attributes = userRepresentation.getAttributes();
				if (attributes != null) {
					if (attributes.containsKey("phone")) {
						userDTO.setPhone(attributes.get("phone").get(0));
					}

					if (attributes.containsKey("position")) {
						userDTO.setPosition(attributes.get("position").get(0));
					}

					if (attributes.containsKey("unitManagement")) {
						userDTO.setUnitManagement(attributes.get("unitManagement").get(0));
					}

					if (attributes.containsKey("des")) {
						userDTO.setDes(attributes.get("des").get(0));
					}
				}

				List<GroupRepresentation> userGroups = keycloak.realm(realm).users().get(userId).groups();
				if (!userGroups.isEmpty()) {
					List<String> groupIds = new ArrayList<>();
					List<String> groupNames = new ArrayList<>();

					for (GroupRepresentation group : userGroups) {
						groupIds.add(group.getId());
						groupNames.add(group.getName());
					}

					userDTO.setGroup(groupIds);
					userDTO.setGroupName(groupNames);
				}

				userDTOs.add(userDTO);
			}

			return ResponseDto.success(userDTOs);
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	public ResponseDto updateUser(String userId, UserDTO userDTO) {
		try {
			UserRepresentation user = new UserRepresentation();
			user.setUsername(userDTO.getUserName());
			user.setFirstName(getFirstName(userDTO.getFullName()));
			user.setLastName(getLastName(userDTO.getFullName()));
			user.setEmail(userDTO.getEmail());
			user.setEnabled(true);
	
			Map<String, List<String>> attributes = new HashMap<>();
			attributes.put("unitManagement",
					userDTO.getUnitManagement() != null && !userDTO.getUnitManagement().isEmpty()
							? List.of(userDTO.getUnitManagement())
							: List.of(""));
			attributes.put("phone",
					userDTO.getPhone() != null && !userDTO.getPhone().isEmpty() ? List.of(userDTO.getPhone())
							: List.of(""));
			attributes.put("position",
					userDTO.getPosition() != null && !userDTO.getPosition().isEmpty() ? List.of(userDTO.getPosition())
							: List.of(""));
			attributes.put("des",
					userDTO.getDes() != null && !userDTO.getDes().isEmpty() ? List.of(userDTO.getDes()) : List.of(""));
			attributes.put("passwordChanged", List.of("true"));
			user.setAttributes(attributes);
	
			keycloak.realm(realm).users().get(userId).update(user);
	
			List<GroupRepresentation> currentGroups = keycloak.realm(realm).users().get(userId).groups();
	
			for (GroupRepresentation group : currentGroups) {
				keycloak.realm(realm).users().get(userId).leaveGroup(group.getId());
			}
	
			if (userDTO.getGroup() != null && !userDTO.getGroup().isEmpty()) {
				for (String groupId : userDTO.getGroup()) {
					keycloak.realm(realm).users().get(userId).joinGroup(groupId);
				}
			}
	
			return ResponseDto.success("Cập nhật tài khoản thành công !");
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	public ResponseDto deleteUser(String userId) {
		try {
			keycloak.realm(realm).users().get(userId).remove();
			return ResponseDto.success("Xóa tài khoản thành công !");
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	public ResponseDto getCurrentUserInfo(String authHeader) {
		Map<String, Object> result = new HashMap<>();

		try {
			if (authHeader == null || !authHeader.startsWith("Bearer ")) {
				return ResponseDto.error("Thiếu token");
			}

			String token = authHeader.substring(7);

			AccessToken accessToken = TokenVerifier.create(token, AccessToken.class).getToken();

			String userId = accessToken.getSubject();

			UserRepresentation user = keycloak.realm(realm).users().get(userId).toRepresentation();

			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();

			List<RoleRepresentation> clientRoles = keycloak.realm(realm).users().get(userId).roles()
					.clientLevel(clientUUID).listEffective();

			List<GroupRepresentation> groups = keycloak.realm(realm).users().get(userId).groups();

			result.put("id", user.getId());
			result.put("username", user.getUsername());
			result.put("fullName", user.getFirstName() + user.getLastName());
			result.put("email", user.getEmail());
			result.put("attributes", user.getAttributes());
			result.put("enabled", user.isEnabled());

			result.put("clientRoles", clientRoles.stream().map(RoleRepresentation::getName).toList());
			result.put("groups", groups.stream().map(GroupRepresentation::getName).toList());

			return ResponseDto.success(result);

		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	public ResponseDto getCurrentUserRoleTree(String authHeader) {
		try {
			if (authHeader == null || !authHeader.startsWith("Bearer ")) {
				return ResponseDto.error("Thiếu token");
			}

			String token = authHeader.substring(7);

			AccessToken accessToken = TokenVerifier.create(token, AccessToken.class).getToken();

			String userId = accessToken.getSubject();

			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();

			List<RoleRepresentation> effectiveClientRoles = keycloak.realm(realm).users().get(userId).roles()
					.clientLevel(clientUUID).listEffective();

			List<RoleRepresentation> allRoles = keycloak.realm(realm).clients().get(clientUUID).roles().list();

			Set<String> userRoleIds = effectiveClientRoles.stream().map(RoleRepresentation::getId)
					.collect(Collectors.toSet());

			Map<String, RoleRepresentation> completeRoleMap = new HashMap<>();
			Map<String, Set<RoleRepresentation>> compositeRolesMap = new HashMap<>();

			for (RoleRepresentation role : allRoles) {
				RoleRepresentation completeRole = keycloak.realm(realm).clients().get(clientUUID).roles()
						.get(role.getName()).toRepresentation();
				completeRoleMap.put(role.getId(), completeRole);

				if (role.isComposite()) {
					Set<RoleRepresentation> compositeRoles = keycloak.realm(realm).clients().get(clientUUID).roles()
							.get(role.getName()).getRoleComposites();
					compositeRolesMap.put(role.getId(), compositeRoles);
				}
			}

			Map<String, Map<String, Object>> roleMap = new ConcurrentHashMap<>();
			Map<String, List<String>> childrenMap = new ConcurrentHashMap<>();

			allRoles.parallelStream().forEach(role -> {
				RoleRepresentation completeRole = completeRoleMap.get(role.getId());

				Map<String, Object> roleDetails = new HashMap<>();
				roleDetails.put("id", completeRole.getId());
				roleDetails.put("name", completeRole.getName());
				roleDetails.put("description", completeRole.getDescription());
				roleDetails.put("composite", completeRole.isComposite());
				roleDetails.put("containerId", completeRole.getContainerId());
				roleDetails.put("attributes", completeRole.getAttributes());
				roleDetails.put("hasUser", userRoleIds.contains(completeRole.getId()));
				roleDetails.put("children", new ArrayList<>());
				roleDetails.put("isLeaf", false);

				roleMap.put(completeRole.getId(), roleDetails);
				childrenMap.put(completeRole.getId(), new ArrayList<>());
			});

			allRoles.parallelStream().forEach(role -> {
				if (role.isComposite()) {
					Set<RoleRepresentation> compositeRoles = compositeRolesMap.get(role.getId());
					if (compositeRoles != null) {
						compositeRoles.forEach(childRole -> {
							childrenMap.get(role.getId()).add(childRole.getId());
						});
					}
				}
			});

			Set<String> allChildRoleIds = childrenMap.values().stream().flatMap(List::stream)
					.collect(Collectors.toSet());

			List<String> rootRoleIds = roleMap.keySet().stream().filter(roleId -> !allChildRoleIds.contains(roleId))
					.collect(Collectors.toList());

			List<Map<String, Object>> rootRoles = Collections.synchronizedList(new ArrayList<>());

			rootRoleIds.parallelStream().forEach(roleId -> {
				Map<String, Object> rootRole = buildRoleTree(roleId, roleMap, childrenMap, userRoleIds);
				if (hasUserRole(rootRole)) {
					rootRoles.add(rootRole);
				}
			});

			processRoleTree(rootRoles);

			// Sort root roles by name
			rootRoles.sort((a, b) -> {
				String nameA = (String) a.get("name");
				String nameB = (String) b.get("name");
				return nameA.compareTo(nameB);
			});

			return ResponseDto.success(rootRoles);

		} catch (Exception e) {
			e.printStackTrace();
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	private Map<String, Object> buildRoleTree(String roleId, Map<String, Map<String, Object>> roleMap,
			Map<String, List<String>> childrenMap, Set<String> userRoleIds) {

		Map<String, Object> role = new HashMap<>(roleMap.get(roleId));
		List<Map<String, Object>> children = new ArrayList<>();

		List<String> childIds = childrenMap.get(roleId);
		if (childIds.size() > 10) {
			children = childIds.parallelStream()
					.map(childId -> buildRoleTree(childId, roleMap, childrenMap, userRoleIds)).filter(this::hasUserRole)
					.collect(Collectors.toList());
		} else {
			children = childIds.stream().map(childId -> buildRoleTree(childId, roleMap, childrenMap, userRoleIds))
					.filter(this::hasUserRole).collect(Collectors.toList());
		}
        
		// Sort children by name
		children.sort((a, b) -> {
			String nameA = (String) a.get("name");
			String nameB = (String) b.get("name");
			return nameA.compareTo(nameB);
		});

		role.put("children", children);
		return role;
	}

	private boolean hasUserRole(Map<String, Object> role) {
		if ((Boolean) role.get("hasUser")) {
			return true;
		}

		@SuppressWarnings("unchecked")
		List<Map<String, Object>> children = (List<Map<String, Object>>) role.get("children");

		return children.stream().anyMatch(this::hasUserRole);
	}

	private void processRoleTree(List<Map<String, Object>> roles) {
		if (roles.size() > 10) {
			roles.parallelStream().forEach(this::processRoleSingle);
		} else {
			for (Map<String, Object> role : roles) {
				processRoleSingle(role);
			}
		}
	}

	private void processRoleSingle(Map<String, Object> role) {
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> children = (List<Map<String, Object>>) role.get("children");

		if (children == null || children.isEmpty()) {
			role.put("isLeaf", true);
			return;
		}

		boolean allChildrenAreLeaves = true;
		for (Map<String, Object> child : children) {
			@SuppressWarnings("unchecked")
			List<Map<String, Object>> grandchildren = (List<Map<String, Object>>) child.get("children");
			if (grandchildren != null && !grandchildren.isEmpty()) {
				allChildrenAreLeaves = false;
				break;
			}
		}

		processRoleTree(children);

		if (allChildrenAreLeaves) {
			for (Map<String, Object> child : children) {
				child.put("isLeaf", true);
			}

			role.put("children", new ArrayList<>());
		}
	}

	private String getFirstName(String fullName) {
		String[] nameParts = fullName.split(" ");
		String firstName = nameParts[0];
		return firstName;
	}

	private String getLastName(String fullName) {
		String lastName = fullName.replace(getFirstName(fullName), "");
		return lastName;
	}

	public ResponseDto searchUsersFromDatabase(QueryUserDTO queryUserDTO) {
		try {
			int page = queryUserDTO.getPage();
			int size = queryUserDTO.getSize();
			String username = queryUserDTO.getUserName();
			String fullname = queryUserDTO.getFullName();
			List<String> unitManagements = queryUserDTO.getUnitManagements();
			String groupName = queryUserDTO.getGroupName();

			if (username != null && username.trim().isEmpty()) {
				username = null;
			}

			if (fullname != null && fullname.trim().isEmpty()) {
				fullname = null;
			}

			if (groupName != null && groupName.trim().isEmpty()) {
				groupName = null;
			}

			boolean hasUnitManagements = unitManagements != null && !unitManagements.isEmpty();

			if (!hasUnitManagements) {
				unitManagements = List.of("");
			}

			int offset = page * size;
			int limit = size;

			List<UserEntity> userEntities = userRepository.searchUsers(realm, username, fullname, hasUnitManagements,
					unitManagements, groupName, limit, offset);

			Long totalUsers = userRepository.countUsers(realm, username, fullname, hasUnitManagements, unitManagements,
					groupName);

			List<String> userIds = userEntities.stream().map(UserEntity::getId).collect(Collectors.toList());

			Map<String, Map<String, String>> userAttributesMap = new HashMap<>();
			Map<String, String> organizationNamesMap = new HashMap<>();
			if (!userIds.isEmpty()) {
				List<Object[]> allAttributes = userRepository.getUserAttributesWithOrganization(userIds);

				for (Object[] attr : allAttributes) {
					if (attr[0] == null || attr[1] == null || attr[2] == null)
						continue;

					String userId = (String) attr[0];
					String name = (String) attr[1];
					String value = (String) attr[2];

					userAttributesMap.computeIfAbsent(userId, k -> new HashMap<>()).put(name, value);

					if ("unitManagement".equals(name) && attr[3] != null) {
						organizationNamesMap.put(userId, (String) attr[3]);
					}
				}
			}

			Map<String, List<Object[]>> userGroupsMap = new HashMap<>();
			if (!userIds.isEmpty()) {
				List<Object[]> allGroups = userRepository.getUserGroups(userIds);
				for (Object[] group : allGroups) {
					if (group[0] == null || group[1] == null || group[2] == null)
						continue;

					String userId = (String) group[0];
					userGroupsMap.computeIfAbsent(userId, k -> new ArrayList<>())
							.add(new Object[] { group[1], group[2] });
				}
			}

			List<UserDTO> userDTOs = userEntities.stream().map(entity -> {
				UserDTO dto = new UserDTO();

				dto.setId(entity.getId());
				dto.setUserName(entity.getUserName());

				String firstName = entity.getFirstName() != null ? entity.getFirstName() : "";
				String lastName = entity.getLastName() != null ? entity.getLastName() : "";
				dto.setFullName((firstName.trim() + " " + lastName.trim()).trim());

				dto.setEmail(entity.getEmail());

				Map<String, String> attributes = userAttributesMap.getOrDefault(entity.getId(), Collections.emptyMap());
				dto.setPhone(attributes.get("phone"));
				dto.setPosition(attributes.get("position"));
				dto.setUnitManagement(attributes.get("unitManagement"));
				dto.setNameUnitManagement(organizationNamesMap.get(entity.getId()));
				dto.setDes(attributes.get("des"));

				List<Object[]> groups = userGroupsMap.getOrDefault(entity.getId(), Collections.emptyList());
				if (!groups.isEmpty()) {
					List<String> groupIds = new ArrayList<>();
					List<String> groupNames = new ArrayList<>();

					for (Object[] group : groups) {
						groupIds.add((String) group[0]);
						groupNames.add((String) group[1]);
					}

					dto.setGroup(groupIds);
					dto.setGroupName(groupNames);
				} else {
					dto.setGroup(Collections.emptyList());
					dto.setGroupName(Collections.emptyList());
				}

				return dto;
			}).collect(Collectors.toList());

			PaginatedResponse<UserDTO> paginatedResponse = new PaginatedResponse<>();
			paginatedResponse.setData(userDTOs);
			paginatedResponse.setPage(page);
			paginatedResponse.setPageSize(size);
			paginatedResponse.setTotalItems(totalUsers.intValue());

			return ResponseDto.success(paginatedResponse);
		} catch (Exception e) {
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	public String getRealm() {
		return realm;
	}

	public String getClientUUIDFromDatabase() {
		try {
			String sql = "SELECT c.id FROM client c " + "JOIN realm r ON c.realm_id = r.id "
					+ "WHERE r.name = :realmName AND c.client_id = :clientId";

			Query query = entityManager.createNativeQuery(sql);
			query.setParameter("realmName", realm);
			query.setParameter("clientId", clientId);

			return (String) query.getSingleResult();
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	public List<String> getUserRoleIdsFromDatabase(String userId, String clientUUID) {
		try {
			String sql = "SELECT DISTINCT r.id FROM keycloak_role r "
					+ "JOIN user_role_mapping urm ON r.id = urm.role_id "
					+ "WHERE urm.user_id = :userId AND r.client = :clientUUID";

			Query query = entityManager.createNativeQuery(sql);
			query.setParameter("userId", userId);
			query.setParameter("clientUUID", clientUUID);

			List<String> roleIds = query.getResultList();

			String groupRolesSql = "SELECT DISTINCT r.id FROM keycloak_role r "
					+ "JOIN group_role_mapping grm ON r.id = grm.role_id "
					+ "JOIN user_group_membership ugm ON grm.group_id = ugm.group_id "
					+ "WHERE ugm.user_id = :userId AND r.client = :clientUUID";

			Query groupRolesQuery = entityManager.createNativeQuery(groupRolesSql);
			groupRolesQuery.setParameter("userId", userId);
			groupRolesQuery.setParameter("clientUUID", clientUUID);

			List<String> groupRoleIds = groupRolesQuery.getResultList();

			Set<String> allRoleIds = new HashSet<>(roleIds);
			allRoleIds.addAll(groupRoleIds);

			Set<String> effectiveRoleIds = new HashSet<>(allRoleIds);
			boolean changed;

			do {
				changed = false;

				String compositeSql = "SELECT DISTINCT cr.child_role FROM composite_role cr "
						+ "WHERE cr.composite IN (:roleIds)";

				Query compositeQuery = entityManager.createNativeQuery(compositeSql);
				compositeQuery.setParameter("roleIds", new ArrayList<>(effectiveRoleIds));

				List<String> childRoleIds = compositeQuery.getResultList();

				for (String childRoleId : childRoleIds) {
					if (!effectiveRoleIds.contains(childRoleId)) {
						effectiveRoleIds.add(childRoleId);
						changed = true;
					}
				}

			} while (changed);

			return new ArrayList<>(effectiveRoleIds);
		} catch (Exception e) {
			e.printStackTrace();
			return new ArrayList<>();
		}
	}

	public ResponseDto getCurrentUserRoleTreeFromDatabase(String authHeader) {
		try {
			// Extract user ID from token
			if (authHeader == null || !authHeader.startsWith("Bearer ")) {
				return ResponseDto.error("Thiếu token");
			}
			String userId = TokenVerifier.create(authHeader.substring(7), AccessToken.class).getToken().getSubject();

			// Get client UUID and user roles in one step with a single query
			String clientUUID = getClientUUIDFromDatabase();
			if (clientUUID == null)
				return ResponseDto.error("Không tìm thấy client");

			List<String> userRoleIds;
			List<Map<String, Object>> allRoles;
			List<Object[]> compositeRoles;

			CompletableFuture<List<String>> userRolesFuture = CompletableFuture
					.supplyAsync(() -> getUserRoleIdsFromDatabase(userId, clientUUID));

			CompletableFuture<List<Map<String, Object>>> rolesFuture = CompletableFuture
					.supplyAsync(() -> getAllRolesFromDatabase(clientUUID));

			CompletableFuture<List<Object[]>> compositesFuture = CompletableFuture
					.supplyAsync(() -> getCompositeRolesFromDatabase(clientUUID));

			userRoleIds = userRolesFuture.get();
			allRoles = rolesFuture.get();
			compositeRoles = compositesFuture.get();

			Map<String, Map<String, Object>> roleMap = new HashMap<>(allRoles.size());
			Map<String, List<String>> childrenMap = new HashMap<>(allRoles.size());
			Set<String> userRoleIdSet = new HashSet<>(userRoleIds);

			allRoles.forEach(role -> {
				String roleId = (String) role.get("id");
				role.put("hasUser", userRoleIdSet.contains(roleId));
				role.put("children", new ArrayList<>());
				role.put("isLeaf", false);
				roleMap.put(roleId, role);
				childrenMap.put(roleId, new ArrayList<>());
			});

			Set<String> allChildRoleIds = new HashSet<>();
			for (Object[] composite : compositeRoles) {
				String parentId = (String) composite[0];
				String childId = (String) composite[1];

				if (childrenMap.containsKey(parentId)) {
					childrenMap.get(parentId).add(childId);
					allChildRoleIds.add(childId);
				}
			}

			List<Map<String, Object>> rootRoles = roleMap.keySet().stream()
					.filter(roleId -> !allChildRoleIds.contains(roleId))
					.map(roleId -> buildRoleTree(roleId, roleMap, childrenMap, userRoleIdSet)).filter(this::hasUserRole)
					.collect(Collectors.toList());

			processRoleTree(rootRoles);
            
			// Sort root roles by name
			rootRoles.sort((a, b) -> {
				String nameA = (String) a.get("name");
				String nameB = (String) b.get("name");
				return nameA.compareTo(nameB);
			});

			return ResponseDto.success(rootRoles);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}

	private List<Map<String, Object>> getAllRolesFromDatabase(String clientUUID) {
		try {
			String sql = "SELECT r.id, r.name, r.description, r.client_role, r.client "
					+ "FROM keycloak_role r WHERE r.client = :clientUUID order by r.name ";

			Query query = entityManager.createNativeQuery(sql);
			query.setParameter("clientUUID", clientUUID);

			List<Object[]> results = query.getResultList();
			List<Map<String, Object>> roles = new ArrayList<>(results.size());

			// Batch fetch role attributes for all roles at once
			Map<String, Map<String, List<String>>> allAttributes = getRoleAttributesBatchFromDatabase(
					results.stream().map(r -> (String) r[0]).collect(Collectors.toList()));

			for (Object[] result : results) {
				Map<String, Object> role = new HashMap<>();
				String roleId = (String) result[0];
				role.put("id", roleId);
				role.put("name", result[1]);
				role.put("description", result[2]);
				role.put("clientRole", result[3]);
				role.put("client", result[4]);
				role.put("attributes", allAttributes.getOrDefault(roleId, Collections.emptyMap()));

				roles.add(role);
			}

			return roles;
		} catch (Exception e) {
			e.printStackTrace();
			return new ArrayList<>();
		}
	}

	private Map<String, Map<String, List<String>>> getRoleAttributesBatchFromDatabase(List<String> roleIds) {
		if (roleIds.isEmpty())
			return Collections.emptyMap();

		try {
			String sql = "SELECT role_id, name, value FROM role_attribute WHERE role_id IN (:roleIds) order by name";

			Query query = entityManager.createNativeQuery(sql);
			query.setParameter("roleIds", roleIds);

			List<Object[]> results = query.getResultList();
			Map<String, Map<String, List<String>>> attributesByRole = new HashMap<>();

			for (Object[] result : results) {
				String roleId = (String) result[0];
				String name = (String) result[1];
				String value = (String) result[2];

				attributesByRole.computeIfAbsent(roleId, k -> new HashMap<>())
						.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
			}

			return attributesByRole;
		} catch (Exception e) {
			e.printStackTrace();
			return Collections.emptyMap();
		}
	}

	private List<Object[]> getCompositeRolesFromDatabase(String clientUUID) {
		try {
			String sql = "SELECT cr.composite, cr.child_role " + "FROM composite_role cr "
					+ "JOIN keycloak_role r1 ON cr.composite = r1.id "
					+ "JOIN keycloak_role r2 ON cr.child_role = r2.id "
					+ "WHERE r1.client = :clientUUID AND r2.client = :clientUUID";

			Query query = entityManager.createNativeQuery(sql);
			query.setParameter("clientUUID", clientUUID);

			return query.getResultList();
		} catch (Exception e) {
			e.printStackTrace();
			return new ArrayList<>();
		}
	}


	public ResponseDto getCurrentUserInfoFromDatabase(String authHeader) {
		Map<String, Object> result = new HashMap<>();

		try {
			if (authHeader == null || !authHeader.startsWith("Bearer ")) {
				return ResponseDto.error("Thiếu token");
			}

			String token = authHeader.substring(7);

			AccessToken accessToken = TokenVerifier.create(token, AccessToken.class).getToken();

			String userId = accessToken.getSubject();

			UserEntity user = userRepository.getUserByIdAndRealm(userId, realm);

			if (user == null) {
				return ResponseDto.error("Không tìm thấy người dùng");
			}
			result.put("id", user.getId());
			result.put("username", user.getUserName());
			String firstName = user.getFirstName() != null ? user.getFirstName() : "";
			String lastName = user.getLastName() != null ? user.getLastName() : "";
			result.put("fullName", firstName.trim() + " " + lastName.trim());

			result.put("email", user.getEmail());
			
			// Fetch user attributes
			List<Object[]> userAttributes = userRepository.getUserAttributes(List.of(userId));
			Map<String, String> attributes = new HashMap<>();
			
			for (Object[] attr : userAttributes) {
				if (attr[0] == null || attr[1] == null || attr[2] == null)
					continue;
					
				String attrName = (String) attr[1];
				String attrValue = (String) attr[2];
				attributes.put(attrName, attrValue);
			}
			
			// Add registration-specific information
			result.put("phone", attributes.getOrDefault("phone", ""));
			result.put("occupation", attributes.getOrDefault("occupation", ""));
			result.put("gender", attributes.getOrDefault("gender", ""));
			result.put("dateOfBirth", attributes.getOrDefault("dateOfBirth", ""));

			return ResponseDto.success(result);
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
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
				Optional<OtpEntity> otpOptional = otpRepository.findByPhoneNumberAndOtpCodeAndUsedFalseAndExpiryDateAfter(
						request.getPhoneNumber(), 
						request.getOtpCode(), 
						LocalDateTime.now()
				);
				
				if (otpOptional.isEmpty()) {
					return ResponseDto.error("Mã OTP không hợp lệ hoặc đã hết hạn");
				}
				
				// Mark OTP as used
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
			user.setEnabled(true);
			user.setCredentials(List.of(credential));
			
			// Set attributes
			Map<String, List<String>> attributes = new HashMap<>();
			attributes.put("phone", List.of(request.getPhoneNumber()));
			attributes.put("dateOfBirth", request.getDateOfBirth() != null ? 
                List.of(request.getDateOfBirth().toString()) : List.of(""));
			attributes.put("gender", request.getGender() != null ? List.of(request.getGender()) : List.of(""));
			attributes.put("occupation", request.getOccupation() != null ? List.of(request.getOccupation()) : List.of(""));
			user.setAttributes(attributes);
			
			// Create user in Keycloak
			Response response = keycloak.realm(realm).users().create(user);
			if (response.getStatus() >= 200 && response.getStatus() < 300) {
				String userId = CreatedResponseUtil.getCreatedId(response);
				
				// Add user to default group if needed
				// GroupRepresentation defaultGroup = keycloak.realm(realm).groups().groups("name", "Users", 0, 1).get(0);
				// keycloak.realm(realm).users().get(userId).joinGroup(defaultGroup.getId());
				
				return ResponseDto.success("Đăng ký thành công!");
			} else {
				return ResponseDto.error("Lỗi đăng ký: " + response.getStatusInfo().getReasonPhrase());
			}
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseDto.error("Lỗi: " + e.getMessage());
		}
	}
}