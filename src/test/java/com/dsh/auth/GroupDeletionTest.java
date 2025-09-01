package com.dsh.auth;

import com.dsh.auth.entity.GroupsEntity;
import com.dsh.auth.entity.ResourceSetEntity;
import com.dsh.auth.entity.ResourceSelectionType;
import com.dsh.auth.entity.ResourceType;
import com.dsh.auth.service.GroupService;
import com.dsh.auth.service.ResourceSetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class GroupDeletionTest {

    @Autowired
    private GroupService groupService;

    @Autowired
    private ResourceSetService resourceSetService;

    @Test
    void testGroupDeletionCascadesToResourceSets() {
        // Create a test group
        GroupsEntity testGroup = GroupsEntity.builder()
                .name("Test Group for Deletion")
                .orgId("test-org-id")
                .defaultGroup(false)
                .build();
        
        GroupsEntity savedGroup = groupService.createGroup(testGroup);
        String groupId = savedGroup.getId();
        
        // Create resource sets associated with this group
        ResourceSetEntity gatewayResourceSet = resourceSetService.createResourceSet(
                "SELECTED-GATEWAY-RESOURCE-SET-GROUP-" + groupId,
                "test-org-id",
                ResourceSelectionType.SELECTED,
                ResourceType.GATEWAY
        );
        
        ResourceSetEntity contentResourceSet = resourceSetService.createResourceSet(
                "SELECTED-DIGITAL-CONTENT-RESOURCE-SET-GROUP-" + groupId,
                "test-org-id",
                ResourceSelectionType.SELECTED,
                ResourceType.DIGITAL_CONTENT
        );
        
        // Verify resource sets were created
        assertNotNull(gatewayResourceSet.getId());
        assertNotNull(contentResourceSet.getId());
        
        // Verify we can find the resource sets by group ID
        List<ResourceSetEntity> groupResourceSets = resourceSetService.getAllResourceSets().stream()
                .filter(rs -> rs.getName().contains("GROUP-" + groupId))
                .toList();
        
        assertEquals(2, groupResourceSets.size(), "Should find 2 resource sets for the group");
        
        // Delete the group
        groupService.deleteGroup(groupId);
        
        // Verify the group is deleted
        assertFalse(groupService.getGroupById(groupId).isPresent(), "Group should be deleted");
        
        // Verify associated resource sets are also deleted
        List<ResourceSetEntity> remainingResourceSets = resourceSetService.getAllResourceSets().stream()
                .filter(rs -> rs.getName().contains("GROUP-" + groupId))
                .toList();
        
        assertEquals(0, remainingResourceSets.size(), "All group resource sets should be deleted");
    }

    @Test
    void testGroupDeletionDoesNotAffectOtherResourceSets() {
        // Create a test group
        GroupsEntity testGroup = GroupsEntity.builder()
                .name("Test Group for Isolation")
                .orgId("test-org-id")
                .defaultGroup(false)
                .build();
        
        GroupsEntity savedGroup = groupService.createGroup(testGroup);
        String groupId = savedGroup.getId();
        
        // Create resource sets associated with this group
        ResourceSetEntity groupResourceSet = resourceSetService.createResourceSet(
                "SELECTED-GATEWAY-RESOURCE-SET-GROUP-" + groupId,
                "test-org-id",
                ResourceSelectionType.SELECTED,
                ResourceType.GATEWAY
        );
        
        // Create unrelated resource sets
        ResourceSetEntity unrelatedResourceSet = resourceSetService.createResourceSet(
                "UNRELATED-RESOURCE-SET",
                "test-org-id",
                ResourceSelectionType.ALL,
                ResourceType.GATEWAY
        );
        
        // Count total resource sets before deletion
        int totalResourceSetsBefore = resourceSetService.getAllResourceSets().size();
        
        // Delete the group
        groupService.deleteGroup(groupId);
        
        // Count total resource sets after deletion
        int totalResourceSetsAfter = resourceSetService.getAllResourceSets().size();
        
        // Verify only the group-specific resource set was deleted
        assertEquals(totalResourceSetsBefore - 1, totalResourceSetsAfter, 
                "Only one resource set should be deleted");
        
        // Verify unrelated resource set still exists
        assertTrue(resourceSetService.getResourceSetById(unrelatedResourceSet.getId()).isPresent(),
                "Unrelated resource set should still exist");
    }
}
