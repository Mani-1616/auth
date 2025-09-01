package com.dsh.auth.service;

import com.dsh.auth.entity.GroupsEntity;
import com.dsh.auth.repository.GroupsEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class GroupService {

    @Autowired
    private GroupsEntityRepository groupRepository;

    @Autowired
    @Lazy
    private UserGroupService userGroupService;

    @Autowired
    private ResourceSetService resourceSetService;

    /**
     * Create a new group
     */
    public GroupsEntity createGroup(GroupsEntity group) {
        return groupRepository.save(group);
    }

    /**
     * Get all groups
     */
    public List<GroupsEntity> getAllGroups() {
        return groupRepository.findAll();
    }

    /**
     * Get group by ID
     */
    public Optional<GroupsEntity> getGroupById(String id) {
        return groupRepository.findById(id);
    }

    /**
     * Get group by name
     */
    public Optional<GroupsEntity> getGroupByName(String name) {
        return groupRepository.findByName(name).stream().findFirst();
    }

    /**
     * Get groups by organization ID
     */
    public List<GroupsEntity> getGroupsByOrgId(String orgId) {
        return groupRepository.findByOrgId(orgId);
    }

    /**
     * Get default groups
     */
    public List<GroupsEntity> getDefaultGroups() {
        return groupRepository.findByDefaultGroup(true);
    }

    /**
     * Get default groups by organization ID
     */
    public List<GroupsEntity> getDefaultGroupsByOrgId(String orgId) {
        return groupRepository.findByOrgIdAndDefaultGroup(orgId, true);
    }

    /**
     * Get custom groups (non-default)
     */
    public List<GroupsEntity> getCustomGroups() {
        return groupRepository.findByDefaultGroup(false);
    }

    /**
     * Get custom groups by organization ID
     */
    public List<GroupsEntity> getCustomGroupsByOrgId(String orgId) {
        return groupRepository.findByOrgIdAndDefaultGroup(orgId, false);
    }

    /**
     * Update group
     */
    public GroupsEntity updateGroup(String id, GroupsEntity groupDetails) {
        Optional<GroupsEntity> existingGroup = groupRepository.findById(id);
        if (existingGroup.isPresent()) {
            GroupsEntity group = existingGroup.get();
            group.setName(groupDetails.getName());
            group.setOrgId(groupDetails.getOrgId());
            group.setDefaultGroup(groupDetails.isDefaultGroup());
            group.setRoles(groupDetails.getRoles());
            group.setResourceAccesses(groupDetails.getResourceAccesses());
            return groupRepository.save(group);
        }
        throw new RuntimeException("Group not found with id: " + id);
    }

    /**
     * Delete group
     */
    public void deleteGroup(String id) {
        if (groupRepository.existsById(id)) {
            // Remove all user assignments for this group before deleting
            userGroupService.removeAllGroupAssignments(id);

            // Delete associated resource sets and their mappings
            resourceSetService.deleteResourceSetsByGroupId(id);

            groupRepository.deleteById(id);
        } else {
            throw new RuntimeException("Group not found with id: " + id);
        }
    }

    public void deleteGroupsByOrgId(String orgId) {
        List<GroupsEntity> groups = groupRepository.findByOrgId(orgId);
        if (!groups.isEmpty()) {
            groups.forEach(group -> {
                deleteGroup(group.getId());
            });
        }
    }

    /**
     * Check if group exists by name
     */
    public boolean existsByName(String name) {
        return groupRepository.existsByName(name);
    }


} 