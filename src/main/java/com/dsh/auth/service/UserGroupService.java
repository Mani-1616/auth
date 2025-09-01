package com.dsh.auth.service;

import com.dsh.auth.entity.UserGroupEntity;
import com.dsh.auth.entity.GroupsEntity;
import com.dsh.auth.entity.UserEntity;
import com.dsh.auth.repository.UserGroupEntityRepository;
import com.dsh.auth.repository.OrgUserEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class UserGroupService {

    @Autowired
    private UserGroupEntityRepository userGroupRepository;

    @Autowired
    private GroupService groupService;

    @Autowired
    private UserService userService;

    @Autowired
    private OrgUserEntityRepository orgUserRepository;

    /**
     * Assign user to a group
     */
    public UserGroupEntity assignUserToGroup(String userId, String groupId, String orgId, String assignedBy) {
        // Check if user exists
        Optional<UserEntity> user = userService.getUserById(userId);
        if (user.isEmpty()) {
            throw new RuntimeException("User not found with id: " + userId);
        }

        // Check if group exists
        Optional<GroupsEntity> group = groupService.getGroupById(groupId);
        if (group.isEmpty()) {
            throw new RuntimeException("Group not found with id: " + groupId);
        }

        // Validate that user belongs to the organization
        if (!isUserInOrganization(userId, orgId)) {
            throw new RuntimeException("User does not belong to the specified organization");
        }

        // Validate that group belongs to the organization
        if (!group.get().getOrgId().equals(orgId)) {
            throw new RuntimeException("Group does not belong to the specified organization");
        }

        // Check if user is already assigned to this group
        if (userGroupRepository.existsByUserIdAndGroupId(userId, groupId)) {
            throw new RuntimeException("User is already assigned to this group");
        }

        // Create user-group assignment
        UserGroupEntity userGroup = UserGroupEntity.builder()
                .userId(userId)
                .groupId(groupId)
                .orgId(orgId)
                .build();

        return userGroupRepository.save(userGroup);
    }

    /**
     * Unassign user from a group
     */
    public void unassignUserFromGroup(String userId, String groupId) {
        Optional<UserGroupEntity> userGroup = userGroupRepository.findByUserIdAndGroupId(userId, groupId);
        if (userGroup.isPresent()) {
            UserGroupEntity userGroupEntity = userGroup.get();
            userGroupRepository.delete(userGroupEntity);
        } else {
            throw new RuntimeException("User is not assigned to this group");
        }
    }

    /**
     * Get all groups for a user
     */
    public List<GroupsEntity> getUserGroups(String userId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByUserId(userId);
        
        return userGroups.stream()
                .map(userGroup -> groupService.getGroupById(userGroup.getGroupId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    /**
     * Get all groups for a user in a specific organization
     */
    public List<GroupsEntity> getUserGroupsByOrgId(String userId, String orgId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByUserId(userId);
        
        return userGroups.stream()
                .filter(userGroup -> userGroup.getOrgId().equals(orgId))
                .map(userGroup -> groupService.getGroupById(userGroup.getGroupId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    /**
     * Get all users in a group
     */
    public List<UserEntity> getGroupUsers(String groupId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByGroupId(groupId);
        
        return userGroups.stream()
                .map(userGroup -> userService.getUserById(userGroup.getUserId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    /**
     * Get all users in a group for a specific organization
     */
    public List<UserEntity> getGroupUsersByOrgId(String groupId, String orgId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByGroupId(groupId);
        
        return userGroups.stream()
                .filter(userGroup -> userGroup.getOrgId().equals(orgId))
                .map(userGroup -> userService.getUserById(userGroup.getUserId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    /**
     * Check if user is assigned to a group
     */
    public boolean isUserAssignedToGroup(String userId, String groupId) {
        return userGroupRepository.existsByUserIdAndGroupId(userId, groupId);
    }

    /**
     * Get user-group assignment by user and group IDs
     */
    public Optional<UserGroupEntity> getUserGroupAssignment(String userId, String groupId) {
        return userGroupRepository.findByUserIdAndGroupId(userId, groupId);
    }

    /**
     * Get all user-group assignments for an organization
     */
    public List<UserGroupEntity> getUserGroupAssignmentsByOrgId(String orgId) {
        return userGroupRepository.findByOrgId(orgId);
    }

    /**
     * Bulk assign users to a group
     */
    public List<UserGroupEntity> bulkAssignUsersToGroup(List<String> userIds, String groupId, String orgId, String assignedBy) {
        // Check if group exists
        Optional<GroupsEntity> group = groupService.getGroupById(groupId);
        if (group.isEmpty()) {
            throw new RuntimeException("Group not found with id: " + groupId);
        }

        List<UserGroupEntity> assignments = userIds.stream()
                .filter(userId -> !userGroupRepository.existsByUserIdAndGroupId(userId, groupId))
                .map(userId -> UserGroupEntity.builder()
                        .userId(userId)
                        .groupId(groupId)
                        .orgId(orgId)
                        .build())
                .collect(Collectors.toList());

        return userGroupRepository.saveAll(assignments);
    }

    /**
     * Bulk unassign users from a group
     */
    public void bulkUnassignUsersFromGroup(List<String> userIds, String groupId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByGroupId(groupId);
        
        userGroups.stream()
                .filter(userGroup -> userIds.contains(userGroup.getUserId()))
                .forEach(userGroup -> {
                    userGroupRepository.delete(userGroup);
                });
    }

    /**
     * Remove all group assignments for a user
     */
    public void removeAllUserAssignments(String userId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByUserId(userId);
        userGroups.forEach(userGroup -> {
            userGroupRepository.delete(userGroup);
        });
    }

    /**
     * Remove all user assignments for a group
     */
    public void removeAllGroupAssignments(String groupId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByGroupId(groupId);
        userGroups.forEach(userGroup -> {
            userGroupRepository.delete(userGroup);
        });
    }

    /**
     * Remove all user-group assignments for a user in a specific organization
     */
    public void removeAllUserAssignmentsInOrganization(String userId, String orgId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByUserId(userId);
        userGroups.stream()
                .filter(userGroup -> userGroup.getOrgId().equals(orgId))
                .forEach(userGroup -> {
                    userGroupRepository.delete(userGroup);
                });
    }

    /**
     * Check if user belongs to an organization
     */
    public boolean isUserInOrganization(String userId, String orgId) {
        return orgUserRepository.existsByUserIdAndOrgId(userId, orgId);
    }

    /**
     * Delete all user-group assignments for an organization (used for cascading delete)
     */
    public void deleteUserGroupAssignmentsByOrgId(String orgId) {
        List<UserGroupEntity> userGroups = userGroupRepository.findByOrgId(orgId);
        userGroupRepository.deleteAll(userGroups);
    }
}
