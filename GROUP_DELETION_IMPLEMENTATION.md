# Group Deletion with Resource Set Cleanup Implementation

## Overview

When a group is deleted, the system now automatically deletes all associated resource sets and their mappings. This ensures data consistency and prevents orphaned resource sets in the system.

## Implementation Details

### Backend Changes

#### 1. ResourceSetEntityRepository Enhancement
- Added `findByNameContaining(String namePattern)` method to find resource sets by name pattern
- This allows finding resource sets that contain specific group IDs in their names

#### 2. ResourceSetService Enhancement
- Added `deleteResourceSetsByGroupId(String groupId)` method
- Finds all resource sets containing "GROUP-{groupId}" in their name
- Deletes each found resource set (which cascades to delete associated mappings)

#### 3. GroupService Enhancement
- Injected `ResourceSetService` dependency
- Modified `deleteGroup(String id)` method to call `resourceSetService.deleteResourceSetsByGroupId(id)` before deleting the group
- Modified `deleteGroupsByOrgId(String orgId)` method to handle resource sets for each group

### Resource Set Naming Convention

The system uses specific naming patterns for group-associated resource sets:
- `SELECTED-GATEWAY-RESOURCE-SET-GROUP-{groupId}`
- `SELECTED-DIGITAL-CONTENT-RESOURCE-SET-GROUP-{groupId}`

The `deleteResourceSetsByGroupId` method searches for resource sets containing "GROUP-{groupId}" in their names.

### Cascading Deletion

When a resource set is deleted:
1. The resource set entity is removed
2. All associated resource mappings are automatically deleted (handled by the existing `deleteResourceSet` method)
3. This ensures complete cleanup of all related data

### Error Handling

- If a resource set deletion fails, the process continues with other resource sets
- The group deletion will still proceed even if some resource set deletions fail
- Proper error messages are returned to the client

### Frontend

The frontend remains unchanged - it simply calls the existing group deletion API endpoint. The backend now handles all the cascading deletion logic automatically.

## Testing

A comprehensive test suite (`GroupDeletionTest.java`) has been created to verify:
1. Group deletion properly cascades to delete associated resource sets
2. Unrelated resource sets are not affected by group deletion
3. Resource mappings are properly cleaned up

## API Endpoints

The existing group deletion endpoint remains the same:
```
DELETE /api/groups/{id}
```

The endpoint now automatically handles resource set cleanup without requiring any changes to the API contract.

## Benefits

1. **Data Consistency**: Prevents orphaned resource sets and mappings
2. **Automatic Cleanup**: No manual intervention required
3. **Backward Compatibility**: Existing API contracts remain unchanged
4. **Error Resilience**: Partial failures don't prevent group deletion
5. **Comprehensive Coverage**: Handles all group-associated resource sets
