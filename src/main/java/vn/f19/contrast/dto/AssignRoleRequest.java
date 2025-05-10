package vn.f19.contrast.dto;

import vn.f19.contrast.enums.Role;

/**
 * DTO for assigning roles to users
 */
public class AssignRoleRequest {
    private Role role;

    public AssignRoleRequest() {
    }

    public AssignRoleRequest(Role role) {
        this.role = role;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
} 