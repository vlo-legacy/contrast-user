package vn.f19.contrast.service;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.GroupRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import vn.f19.contrast.dto.GroupDTO;
import vn.f19.contrast.dto.PaginatedResponse;
import vn.f19.contrast.dto.QueryGroupDTO;
import vn.f19.contrast.exception.ResourceNotFoundException;
import vn.f19.contrast.repository.GroupRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class GroupService {

	@Autowired
	private Keycloak keycloak;

	@Value("${keycloak.realm}")
	private String realm;

	@Value("${keycloak.clientId}")
	private String clientId;

	@Autowired
	private GroupRepository groupRepository;

	public List<GroupDTO> getAllGroups() {
		List<GroupDTO> result = new ArrayList<>();

		try {
			// Get the list of all groups
			List<GroupRepresentation> groups = keycloak.realm(realm).groups().groups();

			if (groups != null) {
				for (GroupRepresentation groupSummary : groups) {
					try {
						GroupRepresentation fullGroup = keycloak.realm(realm).groups().group(groupSummary.getId())
								.toRepresentation();

						GroupDTO dto = new GroupDTO();
						dto.setName(fullGroup.getName());
						dto.setId(fullGroup.getId());

						if (fullGroup.getAttributes() != null && fullGroup.getAttributes().containsKey("description")) {
							List<String> descriptions = fullGroup.getAttributes().get("description");
							if (descriptions != null && !descriptions.isEmpty()) {
								dto.setDescription(descriptions.get(0));
							}
						}

						// Get roles for the group
						try {
							String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();
							List<RoleRepresentation> roles = keycloak.realm(realm).groups().group(fullGroup.getId())
									.roles().clientLevel(clientUUID).listAll();

							List<String> roleNames = roles.stream().map(RoleRepresentation::getName)
									.collect(Collectors.toList());

							dto.setRoles(roleNames);
						} catch (Exception e) {
							dto.setRoles(new ArrayList<>());
						}

						result.add(dto);
					} catch (Exception e) {
					}
				}
			}
		} catch (Exception e) {
		}

		return result;
	}

	/**
	 * Get a group by ID
	 */
	public GroupDTO getGroup(String groupId) {
		try {
			GroupRepresentation group = keycloak.realm(realm).groups().group(groupId).toRepresentation();
			return convertToSimplifiedGroupDTO(group);
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", groupId);
		}
	}

	/**
	 * Create a new group
	 */
	public GroupDTO createGroup(GroupDTO groupDTO) {
		GroupRepresentation group = new GroupRepresentation();
		group.setName(groupDTO.getName());

		// Handle description by setting it as an attribute
		if (groupDTO.getDescription() != null) {
			Map<String, List<String>> attributes = new HashMap<>();
			attributes.put("description", List.of(groupDTO.getDescription()));
			group.setAttributes(attributes);
		}

		try {
			// Create the group
			keycloak.realm(realm).groups().add(group);

			// Find the created group to get its ID
			List<GroupRepresentation> groups = keycloak.realm(realm).groups().groups();
			GroupRepresentation createdGroup = groups.stream().filter(g -> g.getName().equals(groupDTO.getName()))
					.findFirst().orElseThrow(() -> new ResourceNotFoundException("Group", "name", groupDTO.getName()));

			// If roles are provided, assign them to the group
			if (groupDTO.getRoles() != null && !groupDTO.getRoles().isEmpty()) {
				// Get client UUID for the default client
				String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();

				List<RoleRepresentation> rolesToAdd = new ArrayList<>();
				for (String roleName : groupDTO.getRoles()) {
					try {
						RoleRepresentation role = keycloak.realm(realm).clients().get(clientUUID).roles().get(roleName)
								.toRepresentation();
						rolesToAdd.add(role);
					} catch (Exception e) {
						// Skip roles that don't exist
					}
				}

				if (!rolesToAdd.isEmpty()) {
					keycloak.realm(realm).groups().group(createdGroup.getId()).roles().clientLevel(clientUUID)
							.add(rolesToAdd);
				}
			}

			// Return the created group with its ID
			GroupDTO result = new GroupDTO();
			result.setName(createdGroup.getName());

			// Extract description from attributes if it exists
			if (createdGroup.getAttributes() != null && createdGroup.getAttributes().containsKey("description")) {
				List<String> descriptions = createdGroup.getAttributes().get("description");
				if (descriptions != null && !descriptions.isEmpty()) {
					result.setDescription(descriptions.get(0));
				}
			}

			// Set roles
			if (groupDTO.getRoles() != null) {
				result.setRoles(groupDTO.getRoles());
			}

			return result;
		} catch (Exception e) {
			if (e instanceof ResourceNotFoundException) {
				throw e;
			}
			throw new RuntimeException("Failed to create group: " + e.getMessage());
		}
	}

	/**
	 * Update an existing group
	 */
	public GroupDTO updateGroup(String groupId, GroupDTO groupDTO) {
		try {
			GroupRepresentation group = keycloak.realm(realm).groups().group(groupId).toRepresentation();
			group.setName(groupDTO.getName());

			// Handle description by setting it as an attribute
			if (groupDTO.getDescription() != null) {
				Map<String, List<String>> attributes = group.getAttributes();
				if (attributes == null) {
					attributes = new HashMap<>();
				}
				attributes.put("description", List.of(groupDTO.getDescription()));
				group.setAttributes(attributes);
			}

			keycloak.realm(realm).groups().group(groupId).update(group);

			// Update roles if provided
			if (groupDTO.getRoles() != null) {
				updateGroupRoles(groupId, groupDTO.getRoles());
			}

			// Return the updated group
			GroupDTO result = new GroupDTO();
			result.setName(group.getName());

			// Set description
			if (group.getAttributes() != null && group.getAttributes().containsKey("description")) {
				List<String> descriptions = group.getAttributes().get("description");
				if (descriptions != null && !descriptions.isEmpty()) {
					result.setDescription(descriptions.get(0));
				}
			}

			// Set roles
			if (groupDTO.getRoles() != null) {
				result.setRoles(groupDTO.getRoles());
			} else {
				// Get current roles
				String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();
				List<RoleRepresentation> roles = keycloak.realm(realm).groups().group(groupId).roles()
						.clientLevel(clientUUID).listAll();

				List<String> roleNames = roles.stream().map(RoleRepresentation::getName).collect(Collectors.toList());

				result.setRoles(roleNames);
			}

			return result;
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", groupId);
		}
	}

	/**
	 * Helper method to update group roles
	 */
	private void updateGroupRoles(String groupId, List<String> newRoleNames) {
		try {
			// Get client UUID
			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();

			// Get current roles
			List<RoleRepresentation> currentRoles = keycloak.realm(realm).groups().group(groupId).roles()
					.clientLevel(clientUUID).listAll();

			List<String> currentRoleNames = currentRoles.stream().map(RoleRepresentation::getName)
					.collect(Collectors.toList());

			// Roles to remove (roles that are in current but not in new)
			List<RoleRepresentation> rolesToRemove = currentRoles.stream()
					.filter(role -> !newRoleNames.contains(role.getName())).collect(Collectors.toList());

			if (!rolesToRemove.isEmpty()) {
				keycloak.realm(realm).groups().group(groupId).roles().clientLevel(clientUUID).remove(rolesToRemove);
			}

			// Roles to add (roles that are in new but not in current)
			List<String> rolesToAddNames = newRoleNames.stream().filter(role -> !currentRoleNames.contains(role))
					.collect(Collectors.toList());

			if (!rolesToAddNames.isEmpty()) {
				List<RoleRepresentation> rolesToAdd = new ArrayList<>();

				for (String roleName : rolesToAddNames) {
					try {
						RoleRepresentation role = keycloak.realm(realm).clients().get(clientUUID).roles().get(roleName)
								.toRepresentation();
						rolesToAdd.add(role);
					} catch (Exception e) {
						// Skip roles that don't exist
					}
				}

				if (!rolesToAdd.isEmpty()) {
					keycloak.realm(realm).groups().group(groupId).roles().clientLevel(clientUUID).add(rolesToAdd);
				}
			}
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", groupId);
		}
	}

	/**
	 * Delete a group
	 */
	public void deleteGroup(String groupId) {
		try {
			keycloak.realm(realm).groups().group(groupId).remove();
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", groupId);
		}
	}

	/**
	 * Add a subgroup to a parent group
	 */
	public void addSubgroup(String parentGroupId, String childGroupId) {
		try {
			// Get the child group
			GroupRepresentation childGroup = keycloak.realm(realm).groups().group(childGroupId).toRepresentation();

			// Create a new group with the same properties under the parent
			GroupRepresentation newGroup = new GroupRepresentation();
			newGroup.setName(childGroup.getName());
			newGroup.setAttributes(childGroup.getAttributes());

			// Add as subgroup to parent
			keycloak.realm(realm).groups().group(parentGroupId).subGroup(newGroup);

			// Find the newly created group
			List<GroupRepresentation> subGroups = keycloak.realm(realm).groups().group(parentGroupId).toRepresentation()
					.getSubGroups();

			GroupRepresentation createdGroup = subGroups.stream().filter(g -> g.getName().equals(childGroup.getName()))
					.findFirst()
					.orElseThrow(() -> new ResourceNotFoundException("Group", "name", childGroup.getName()));

			// Move all users from old group to new group
			List<UserRepresentation> users = keycloak.realm(realm).groups().group(childGroupId).members();
			for (UserRepresentation user : users) {
				keycloak.realm(realm).users().get(user.getId()).joinGroup(createdGroup.getId());
				keycloak.realm(realm).users().get(user.getId()).leaveGroup(childGroupId);
			}

			// Move all subgroups from old group to new group
			List<GroupRepresentation> oldSubGroups = keycloak.realm(realm).groups().group(childGroupId)
					.toRepresentation().getSubGroups();

			for (GroupRepresentation oldSubGroup : oldSubGroups) {
				GroupRepresentation subGroupCopy = new GroupRepresentation();
				subGroupCopy.setName(oldSubGroup.getName());
				subGroupCopy.setAttributes(oldSubGroup.getAttributes());

				keycloak.realm(realm).groups().group(createdGroup.getId()).subGroup(subGroupCopy);
			}

			// Delete the old group
			keycloak.realm(realm).groups().group(childGroupId).remove();
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", parentGroupId + " or " + childGroupId);
		}
	}

	/**
	 * Remove a subgroup from a parent group (move to root level)
	 */
	public void removeSubgroup(String parentGroupId, String childGroupId) {
		try {
			// Get the child group
			GroupRepresentation childGroup = keycloak.realm(realm).groups().group(childGroupId).toRepresentation();

			// Create a new group at root level with the same properties
			GroupRepresentation newGroup = new GroupRepresentation();
			newGroup.setName(childGroup.getName());
			newGroup.setAttributes(childGroup.getAttributes());

			// Add to root level
			keycloak.realm(realm).groups().add(newGroup);

			// Find the newly created group
			List<GroupRepresentation> rootGroups = keycloak.realm(realm).groups().groups();
			GroupRepresentation createdGroup = rootGroups.stream().filter(g -> g.getName().equals(childGroup.getName()))
					.findFirst()
					.orElseThrow(() -> new ResourceNotFoundException("Group", "name", childGroup.getName()));

			// Move all users from old group to new group
			List<UserRepresentation> users = keycloak.realm(realm).groups().group(childGroupId).members();
			for (UserRepresentation user : users) {
				keycloak.realm(realm).users().get(user.getId()).joinGroup(createdGroup.getId());
				keycloak.realm(realm).users().get(user.getId()).leaveGroup(childGroupId);
			}

			// Move all subgroups from old group to new group
			List<GroupRepresentation> oldSubGroups = keycloak.realm(realm).groups().group(childGroupId)
					.toRepresentation().getSubGroups();

			for (GroupRepresentation oldSubGroup : oldSubGroups) {
				GroupRepresentation subGroupCopy = new GroupRepresentation();
				subGroupCopy.setName(oldSubGroup.getName());
				subGroupCopy.setAttributes(oldSubGroup.getAttributes());

				keycloak.realm(realm).groups().group(createdGroup.getId()).subGroup(subGroupCopy);
			}

			// Delete the old group
			keycloak.realm(realm).groups().group(childGroupId).remove();
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", parentGroupId + " or " + childGroupId);
		}
	}

	/**
	 * Get all users in a group
	 */
	public List<Map<String, Object>> getUsersInGroup(String groupId) {
		try {
			List<UserRepresentation> users = keycloak.realm(realm).groups().group(groupId).members();

			return users.stream().map(user -> {
				Map<String, Object> userMap = new HashMap<>();
				userMap.put("id", user.getId());
				userMap.put("username", user.getUsername());
				userMap.put("firstName", user.getFirstName());
				userMap.put("lastName", user.getLastName());
				userMap.put("email", user.getEmail());
				userMap.put("attributes", user.getAttributes());
				return userMap;
			}).collect(Collectors.toList());
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", groupId);
		}
	}

	/**
	 * Add a user to a group
	 */
	public void addUserToGroup(String groupId, String userId) {
		try {
			keycloak.realm(realm).users().get(userId).joinGroup(groupId);
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group or User", "id", groupId + " or " + userId);
		}
	}

	/**
	 * Remove a user from a group
	 */
	public void removeUserFromGroup(String groupId, String userId) {
		try {
			keycloak.realm(realm).users().get(userId).leaveGroup(groupId);
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group or User", "id", groupId + " or " + userId);
		}
	}

	private GroupDTO convertToSimplifiedGroupDTO(GroupRepresentation group) {
		GroupDTO dto = new GroupDTO();
		dto.setName(group.getName());

		// Extract description from attributes if it exists
		if (group.getAttributes() != null && group.getAttributes().containsKey("description")) {
			List<String> descriptions = group.getAttributes().get("description");
			if (descriptions != null && !descriptions.isEmpty()) {
				dto.setDescription(descriptions.get(0));
			}
		}

		// Get roles for the group
		try {
			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();
			List<RoleRepresentation> roles = keycloak.realm(realm).groups().group(group.getId()).roles()
					.clientLevel(clientUUID).listAll();

			List<String> roleNames = roles.stream().map(RoleRepresentation::getName).collect(Collectors.toList());

			dto.setRoles(roleNames);
		} catch (Exception e) {
			// If we can't get roles, set an empty list
			dto.setRoles(new ArrayList<>());
		}

		return dto;
	}

	private GroupDTO convertToGroupDTOWithSubgroups(GroupRepresentation group) {
		// With the simplified GroupDTO, we don't handle subgroups anymore
		// Just return the basic conversion
		return convertToSimplifiedGroupDTO(group);
	}

	public List<RoleRepresentation> getGroupRoles(String groupId) {
		try {
			return keycloak.realm(realm).groups().group(groupId).roles().realmLevel().listAll();
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", groupId);
		}
	}

	public List<RoleRepresentation> getAvailableGroupRoles(String groupId) {
		try {
			return keycloak.realm(realm).groups().group(groupId).roles().realmLevel().listAvailable();
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group", "id", groupId);
		}
	}

	public void addRolesToGroup(String groupId, List<String> roleNames) {
		try {
			List<RoleRepresentation> rolesToAdd = new ArrayList<>();

			for (String roleName : roleNames) {
				RoleRepresentation role = keycloak.realm(realm).roles().get(roleName).toRepresentation();
				rolesToAdd.add(role);
			}

			keycloak.realm(realm).groups().group(groupId).roles().realmLevel().add(rolesToAdd);
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group or Role", "id", groupId);
		}
	}

	public void removeRolesFromGroup(String groupId, List<String> roleNames) {
		try {
			List<RoleRepresentation> rolesToRemove = new ArrayList<>();

			for (String roleName : roleNames) {
				RoleRepresentation role = keycloak.realm(realm).roles().get(roleName).toRepresentation();
				rolesToRemove.add(role);
			}

			keycloak.realm(realm).groups().group(groupId).roles().realmLevel().remove(rolesToRemove);
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group or Role", "id", groupId);
		}
	}

	public List<RoleRepresentation> getGroupClientRoles(String groupId, String clientId) {
		try {
			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();
			return keycloak.realm(realm).groups().group(groupId).roles().clientLevel(clientUUID).listAll();
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group or Client", "id", groupId + " or " + clientId);
		}
	}

	public List<RoleRepresentation> getAvailableGroupClientRoles(String groupId, String clientId) {
		try {
			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();
			return keycloak.realm(realm).groups().group(groupId).roles().clientLevel(clientUUID).listAvailable();
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group or Client", "id", groupId + " or " + clientId);
		}
	}

	public void addClientRolesToGroup(String groupId, String clientId, List<String> roleNames) {
		try {
			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();
			List<RoleRepresentation> rolesToAdd = new ArrayList<>();

			for (String roleName : roleNames) {
				RoleRepresentation role = keycloak.realm(realm).clients().get(clientUUID).roles().get(roleName)
						.toRepresentation();
				rolesToAdd.add(role);
			}

			keycloak.realm(realm).groups().group(groupId).roles().clientLevel(clientUUID).add(rolesToAdd);
		} catch (Exception e) {

			throw new ResourceNotFoundException("Group, Client or Role", "id",
					groupId + ", " + clientId + ", " + e.getMessage());
		}
	}

	public void removeClientRolesFromGroup(String groupId, String clientId, List<String> roleNames) {
		try {
			String clientUUID = keycloak.realm(realm).clients().findByClientId(clientId).get(0).getId();
			List<RoleRepresentation> rolesToRemove = new ArrayList<>();

			for (String roleName : roleNames) {
				RoleRepresentation role = keycloak.realm(realm).clients().get(clientUUID).roles().get(roleName)
						.toRepresentation();
				rolesToRemove.add(role);
			}

			keycloak.realm(realm).groups().group(groupId).roles().clientLevel(clientUUID).remove(rolesToRemove);
		} catch (Exception e) {
			throw new ResourceNotFoundException("Group, Client or Role", "id", groupId + ", " + clientId);
		}
	}

	public PaginatedResponse<GroupDTO> searchGroupsFromDatabase(QueryGroupDTO queryGroupDTO) {
		try {
			int page = queryGroupDTO.getPage();
			int size = queryGroupDTO.getSize();
			String name = queryGroupDTO.getName();

			if (name != null && name.trim().isEmpty()) {
				name = null;
			}

			int offset = page * size;
			int limit = size;

			List<Object[]> groupResults = groupRepository.searchGroups(realm, name, clientId, limit, offset);
			Long totalGroups = groupRepository.countGroups(realm, name);

			Map<String, GroupDTO> groupDTOMap = new HashMap<>();

			for (Object[] result : groupResults) {
				String groupId = (String) result[0];
				String groupName = (String) result[1];
				String attrName = (String) result[2];
				String attrValue = (String) result[3];
				String roleId = (String) result[4];
				String roleName = (String) result[5];

				// Get or create the GroupDTO for this group
				GroupDTO dto = groupDTOMap.computeIfAbsent(groupId, id -> {
					GroupDTO newDto = new GroupDTO();
					newDto.setId(id);
					newDto.setName(groupName);
					newDto.setRoles(new ArrayList<>());
					return newDto;
				});

				// Add description if this is a description attribute
				if (attrName != null && "description".equals(attrName) && attrValue != null) {
					dto.setDescription(attrValue);
				}

				// Add role if this row has a role
				if (roleId != null && roleName != null && !dto.getRoles().contains(roleName)) {
					dto.getRoles().add(roleName);
				}
			}

			// Convert the map to a list
			List<GroupDTO> groupDTOs = new ArrayList<>(groupDTOMap.values());

			PaginatedResponse<GroupDTO> response = new PaginatedResponse<>(groupDTOs,
					totalGroups != null ? totalGroups.intValue() : 0, page, size);
			response.setStatus(1);
			response.setError(null);
			return response;

		} catch (Exception e) {
			System.out.println("Error getting groups from Keycloak database: " + e.getMessage());
			e.printStackTrace();
			return PaginatedResponse.error("Lỗi: " + e.getMessage());
		}
	}

}