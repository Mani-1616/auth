// Global variables
let currentEditingId = null;
let currentUserId = null;
let organizations = [];
let users = [];
let roles = [];
let groups = [];
let permissions = [];
let resources = [];
let gateways = [];
let contents = [];

// Helper functions for group resource management - defined first
window.checkIfGatewayInGroup = async function(groupId, gatewayId) {
    try {
        const result = await groupResourceApiCall(`/gateways/group-resources/group/${groupId}`);
        return result.inGroup.some(gw => gw.id === gatewayId);
    } catch (error) {
        console.error('Error checking if gateway in group:', error);
        return false;
    }
};

window.checkIfContentInGroup = async function(groupId, contentId) {
    try {
        const result = await groupResourceApiCall(`/contents/group-resources/group/${groupId}`);
        return result.inGroup.some(ct => ct.id === contentId);
    } catch (error) {
        console.error('Error checking if content in group:', error);
        return false;
    }
};

window.findOrCreateAllResourceSet = async function(orgId, resourceType) {
    try {
        // Try to find existing ALL resource set
        const resourceSets = await apiCall('/v1/resource-sets');
        const allResourceSet = resourceSets.find(rs => 
            rs.orgId === orgId && 
            rs.resourceSelectionType === 'ALL' && 
            rs.resourceType === resourceType
        );
        
        if (allResourceSet) {
            return allResourceSet;
        }
        
        // Create new ALL resource set if not found
        const resourceSetName = resourceType === 'GATEWAY' ? 'ALL-GATEWAY-RESOURCE-SET' : 'ALL-DIGITAL-CONTENT-RESOURCE-SET';
        const resourceSetDescription = resourceType === 'GATEWAY' ? 
            'All gateway resources for the organization' : 
            'All digital content resources for the organization';
        
        return await apiCall('/v1/resource-sets', {
            method: 'POST',
            body: JSON.stringify({
                name: resourceSetName,
                description: resourceSetDescription,
                orgId: orgId,
                resourceType: resourceType,
                resourceSelectionType: 'ALL'
            })
        });
    } catch (error) {
        console.error('Error finding or creating ALL resource set:', error);
        throw error;
    }
};

// Legacy function - kept for backward compatibility
window.findOrCreateSelectedResourceSet = async function(orgId, resourceType) {
    try {
        // Try to find existing SELECTED resource set
        const resourceSets = await apiCall('/v1/resource-sets');
        const selectedResourceSet = resourceSets.find(rs => 
            rs.orgId === orgId && 
            rs.resourceSelectionType === 'SELECTED' && 
            rs.resourceType === resourceType
        );
        
        if (selectedResourceSet) {
            return selectedResourceSet;
        }
        
        // Create new SELECTED resource set if not found
        const resourceSetName = resourceType === 'GATEWAY' ? 'SELECTED-GATEWAY-RESOURCE-SET' : 'SELECTED-DIGITAL-CONTENT-RESOURCE-SET';
        const resourceSetDescription = resourceType === 'GATEWAY' ? 
            'Selected gateway resources for the organization' : 
            'Selected digital content resources for the organization';
        
        return await apiCall('/v1/resource-sets', {
            method: 'POST',
            body: JSON.stringify({
                name: resourceSetName,
                description: resourceSetDescription,
                orgId: orgId,
                resourceType: resourceType,
                resourceSelectionType: 'SELECTED'
            })
        });
    } catch (error) {
        console.error('Error finding or creating SELECTED resource set:', error);
        throw error;
    }
};

// New function for group-specific SELECTED resource sets
window.findOrCreateGroupSelectedResourceSet = async function(groupId, orgId, resourceType) {
    try {
        // Try to find existing SELECTED resource set for this specific group
        const resourceSets = await apiCall('/v1/resource-sets');
        const selectedResourceSet = resourceSets.find(rs => 
            rs.orgId === orgId && 
            rs.resourceSelectionType === 'SELECTED' && 
            rs.resourceType === resourceType &&
            rs.name && rs.name.includes(`GROUP-${groupId}`)
        );
        
        if (selectedResourceSet) {
            return selectedResourceSet;
        }
        
        // Create new SELECTED resource set for this group
        const resourceSetName = resourceType === 'GATEWAY' ? 
            `SELECTED-GATEWAY-RESOURCE-SET-GROUP-${groupId}` : 
            `SELECTED-DIGITAL-CONTENT-RESOURCE-SET-GROUP-${groupId}`;
        const resourceSetDescription = resourceType === 'GATEWAY' ? 
            `Selected gateway resources for group ${groupId}` : 
            `Selected digital content resources for group ${groupId}`;
        
        return await apiCall('/v1/resource-sets', {
            method: 'POST',
            body: JSON.stringify({
                name: resourceSetName,
                description: resourceSetDescription,
                orgId: orgId,
                resourceType: resourceType,
                resourceSelectionType: 'SELECTED'
            })
        });
    } catch (error) {
        console.error('Error finding or creating group SELECTED resource set:', error);
        throw error;
    }
};

window.addGatewayToGroup = async function(groupId, gatewayId, permissionLevel, groupDetails) {
    try {
        // Find or create SELECTED gateway resource set for this specific group
        const selectedGatewayResourceSet = await window.findOrCreateGroupSelectedResourceSet(groupId, groupDetails.orgId, 'GATEWAY');
        
        // Add gateway to resource set
        await apiCall(`/v1/resource-sets/${selectedGatewayResourceSet.id}/mappings?orgId=${encodeURIComponent(groupDetails.orgId)}&resourceType=GATEWAY&resourceId=${encodeURIComponent(gatewayId)}`, {
            method: 'POST'
        });
        
        // Add resource access to group if not already present
        const resourceAccessExists = groupDetails.resourceAccesses?.some(ra => ra.resourceSetId === selectedGatewayResourceSet.id);
        if (!resourceAccessExists) {
            const newResourceAccess = {
                resourceSetId: selectedGatewayResourceSet.id,
                permissionLevel: permissionLevel
            };
            
            const updatedResourceAccesses = [...(groupDetails.resourceAccesses || []), newResourceAccess];
            
            await apiCall(`/groups/${groupId}`, {
                method: 'PUT',
                body: JSON.stringify({
                    ...groupDetails,
                    resourceAccesses: updatedResourceAccesses
                })
            });
        }
    } catch (error) {
        console.error('Error adding gateway to group:', error);
        throw error;
    }
};

window.removeGatewayFromGroup = async function(groupId, gatewayId, groupDetails) {
    try {
        // Find SELECTED gateway resource set for this specific group
        const resourceSets = await apiCall('/v1/resource-sets');
        const selectedGatewayResourceSet = resourceSets.find(rs => 
            rs.orgId === groupDetails.orgId && 
            rs.resourceSelectionType === 'SELECTED' && 
            rs.resourceType === 'GATEWAY' &&
            rs.name && rs.name.includes(`GROUP-${groupId}`)
        );
        
        if (selectedGatewayResourceSet) {
            // Remove gateway from resource set
            await apiCall(`/v1/resource-sets/${selectedGatewayResourceSet.id}/mappings/${gatewayId}`, {
                method: 'DELETE'
            });
        }
    } catch (error) {
        console.error('Error removing gateway from group:', error);
        throw error;
    }
};

window.addContentToGroup = async function(groupId, contentId, permissionLevel, groupDetails) {
    try {
        // Find or create SELECTED content resource set for this specific group
        const selectedContentResourceSet = await window.findOrCreateGroupSelectedResourceSet(groupId, groupDetails.orgId, 'DIGITAL_CONTENT');
        
        // Add content to resource set
        await apiCall(`/v1/resource-sets/${selectedContentResourceSet.id}/mappings?orgId=${encodeURIComponent(groupDetails.orgId)}&resourceType=DIGITAL_CONTENT&resourceId=${encodeURIComponent(contentId)}`, {
            method: 'POST'
        });
        
        // Add resource access to group if not already present
        const resourceAccessExists = groupDetails.resourceAccesses?.some(ra => ra.resourceSetId === selectedContentResourceSet.id);
        if (!resourceAccessExists) {
            const newResourceAccess = {
                resourceSetId: selectedContentResourceSet.id,
                permissionLevel: permissionLevel
            };
            
            const updatedResourceAccesses = [...(groupDetails.resourceAccesses || []), newResourceAccess];
            
            await apiCall(`/groups/${groupId}`, {
                method: 'PUT',
                body: JSON.stringify({
                    ...groupDetails,
                    resourceAccesses: updatedResourceAccesses
                })
            });
        }
    } catch (error) {
        console.error('Error adding content to group:', error);
        throw error;
    }
};

window.removeContentFromGroup = async function(groupId, contentId, groupDetails) {
    try {
        // Find SELECTED content resource set for this specific group
        const resourceSets = await apiCall('/v1/resource-sets');
        const selectedContentResourceSet = resourceSets.find(rs => 
            rs.orgId === groupDetails.orgId && 
            rs.resourceSelectionType === 'SELECTED' && 
            rs.resourceType === 'DIGITAL_CONTENT' &&
            rs.name && rs.name.includes(`GROUP-${groupId}`)
        );
        
        if (selectedContentResourceSet) {
            // Remove content from resource set
            await apiCall(`/v1/resource-sets/${selectedContentResourceSet.id}/mappings/${contentId}`, {
                method: 'DELETE'
            });
        }
    } catch (error) {
        console.error('Error removing content from group:', error);
        throw error;
    }
};

window.saveGroupResourceManagement = async function() {
    const groupId = document.getElementById('groupManageResourcesGroupId').value;
    const gatewayPermission = document.getElementById('gatewayPermissionSelect').value;
    const contentPermission = document.getElementById('contentPermissionSelect').value;
    
    console.log('Group ID:', groupId);
    console.log('Gateway Permission:', gatewayPermission);
    console.log('Content Permission:', contentPermission);
    console.log('Gateway Permission Type:', typeof gatewayPermission);
    console.log('Content Permission Type:', typeof contentPermission);
    console.log('Gateway Permission Length:', gatewayPermission?.length);
    console.log('Content Permission Length:', contentPermission?.length);
    
    if (!groupId) {
        showToast('Group ID is required', 'error');
        return;
    }
    
    // Check if any resources are selected and permissions are set
    const hasGatewaySelections = window.gatewayAllSelectedState || 
        (document.getElementById('groupManageGatewaysList')?.querySelectorAll('.resource-section:last-child .resource-item').length > 0);
    const hasContentSelections = window.contentAllSelectedState || 
        (document.getElementById('groupManageContentsList')?.querySelectorAll('.resource-section:last-child .resource-item').length > 0);
    
    if (hasGatewaySelections && (!gatewayPermission || gatewayPermission === 'NONE')) {
        showToast('Please select a permission level for gateways', 'error');
        return;
    }
    
    if (hasContentSelections && (!contentPermission || contentPermission === 'NONE')) {
        showToast('Please select a permission level for contents', 'error');
        return;
    }
    
    try {
        // Get current group details
        const groupDetails = await apiCall(`/groups/${groupId}`);
        const orgId = groupDetails.orgId;
        
        console.log('Current group details:', groupDetails);
        console.log('Is default group:', groupDetails.defaultGroup);
        
        // Prepare resource accesses
        const resourceAccesses = [...(groupDetails.resourceAccesses || [])];
        
        // Handle "Select All" selections that were made but not yet saved
        if (window.gatewayAllSelectedState) {
            const allGatewayResourceSet = await window.findOrCreateAllResourceSet(orgId, 'GATEWAY');
            const existingGatewayAccess = resourceAccesses.find(ra => ra.resourceSetId === allGatewayResourceSet.id);
            
            if (existingGatewayAccess) {
                existingGatewayAccess.permissionLevel = gatewayPermission || window.gatewayAllSelectedState.permissionLevel;
            } else {
                resourceAccesses.push({
                    resourceSetId: allGatewayResourceSet.id,
                    permissionLevel: gatewayPermission || window.gatewayAllSelectedState.permissionLevel
                });
            }
        }
        
        if (window.contentAllSelectedState) {
            const allContentResourceSet = await window.findOrCreateAllResourceSet(orgId, 'DIGITAL_CONTENT');
            const existingContentAccess = resourceAccesses.find(ra => ra.resourceSetId === allContentResourceSet.id);
            
            if (existingContentAccess) {
                existingContentAccess.permissionLevel = contentPermission || window.contentAllSelectedState.permissionLevel;
            } else {
                resourceAccesses.push({
                    resourceSetId: allContentResourceSet.id,
                    permissionLevel: contentPermission || window.contentAllSelectedState.permissionLevel
                });
            }
        }
        
        // Handle individual gateway selections from UI
        console.log('Checking individual gateway selection conditions:');
        console.log('- window.gatewayAllSelectedState:', window.gatewayAllSelectedState);
        console.log('- gatewayPermission:', gatewayPermission);
        console.log('- gatewayPermission !== NONE:', gatewayPermission !== 'NONE');
        console.log('- All conditions met:', !window.gatewayAllSelectedState && gatewayPermission && gatewayPermission !== 'NONE');
        
        // Handle gateway selections from UI
        if (!window.gatewayAllSelectedState && gatewayPermission && gatewayPermission !== 'NONE') {
            const selectedGatewaysContainer = document.getElementById('groupManageGatewaysList');
            console.log('Selected gateways container:', selectedGatewaysContainer);
            
            // Check if container exists and has the expected structure
            if (!selectedGatewaysContainer) {
                console.error('Selected gateways container not found');
                showToast('Error: Gateway selection container not found', 'error');
                return;
            }
            
            const selectedGateways = selectedGatewaysContainer.querySelectorAll('.resource-section:last-child .resource-item');
            console.log('Selected gateways found:', selectedGateways.length);
            console.log('Selected gateways container HTML:', selectedGatewaysContainer.innerHTML);
            
            if (selectedGateways.length > 0) {
                const selectedGatewayIds = Array.from(selectedGateways).map(item => {
                    // Try to get ID from onclick attribute first
                    const onclick = item.getAttribute('onclick');
                    if (onclick) {
                        const match = onclick.match(/toggleGatewaySelection\('([^']+)'\)/);
                        if (match) return match[1];
                    }
                    
                    // If no onclick on main div, try to get from button onclick
                    const button = item.querySelector('button[onclick*="toggleGatewaySelection"]');
                    if (button) {
                        const buttonOnclick = button.getAttribute('onclick');
                        const match = buttonOnclick.match(/toggleGatewaySelection\('([^']+)'\)/);
                        if (match) return match[1];
                    }
                    
                    return null;
                }).filter(id => id);
                
                console.log('Extracted gateway IDs:', selectedGatewayIds);
                if (selectedGatewayIds.length > 0) {
                    // Create or find SELECTED gateway resource set for this specific group
                    const selectedGatewayResourceSet = await window.findOrCreateGroupSelectedResourceSet(groupId, orgId, 'GATEWAY');
                    console.log('Selected gateway resource set for group:', selectedGatewayResourceSet);
                    
                    // Get existing mappings for this resource set
                    const existingMappings = await apiCall(`/v1/resource-sets/${selectedGatewayResourceSet.id}/mappings`);
                    const existingGatewayIds = existingMappings.map(mapping => mapping.resourceId);
                    console.log('Existing gateway mappings:', existingGatewayIds);
                    console.log('New selected gateway IDs:', selectedGatewayIds);
                    
                    // Remove mappings for gateways that are no longer selected
                    const gatewaysToRemove = existingGatewayIds.filter(id => !selectedGatewayIds.includes(id));
                    console.log('Gateways to remove from mappings:', gatewaysToRemove);
                    
                    for (const gatewayId of gatewaysToRemove) {
                        await apiCall(`/v1/resource-sets/${selectedGatewayResourceSet.id}/mappings/${gatewayId}`, {
                            method: 'DELETE'
                        });
                        console.log('Removed gateway mapping:', gatewayId);
                    }
                    
                    // Add mappings for newly selected gateways
                    const gatewaysToAdd = selectedGatewayIds.filter(id => !existingGatewayIds.includes(id));
                    console.log('Gateways to add to mappings:', gatewaysToAdd);
                    
                    for (const gatewayId of gatewaysToAdd) {
                        await apiCall(`/v1/resource-sets/${selectedGatewayResourceSet.id}/mappings?orgId=${encodeURIComponent(orgId)}&resourceType=GATEWAY&resourceId=${encodeURIComponent(gatewayId)}`, {
                            method: 'POST'
                        });
                        console.log('Added gateway mapping:', gatewayId);
                    }
                    
                    // Add resource access to group
                    console.log('Looking for existing gateway access with resourceSetId:', selectedGatewayResourceSet.id);
                    console.log('Available resource accesses:', resourceAccesses.map(ra => ({ resourceSetId: ra.resourceSetId, permissionLevel: ra.permissionLevel })));
                    
                    // First, try to find existing access with the same resource set ID
                    let existingGatewayAccess = resourceAccesses.find(ra => ra.resourceSetId === selectedGatewayResourceSet.id);
                    
                    // If not found, try to find any existing gateway access for this group (for backward compatibility)
                    if (!existingGatewayAccess) {
                        console.log('No exact match found, looking for any existing gateway resource access for this group...');
                        // Get all resource sets to check which ones are gateway-related for this group
                        const resourceSets = await apiCall('/v1/resource-sets');
                        const gatewayResourceSetIds = resourceSets
                            .filter(rs => rs.resourceType === 'GATEWAY' && 
                                         rs.orgId === orgId && 
                                         rs.name && rs.name.includes(`GROUP-${groupId}`))
                            .map(rs => rs.id);
                        
                        console.log('Gateway resource set IDs for this group:', gatewayResourceSetIds);
                        existingGatewayAccess = resourceAccesses.find(ra => gatewayResourceSetIds.includes(ra.resourceSetId));
                        console.log('Found existing gateway access by resource type for this group:', existingGatewayAccess);
                    }
                    
                    if (existingGatewayAccess) {
                        console.log('Updating existing gateway access permission from', existingGatewayAccess.permissionLevel, 'to', gatewayPermission);
                        existingGatewayAccess.permissionLevel = gatewayPermission;
                        // Update the resource set ID to the current one for consistency
                        existingGatewayAccess.resourceSetId = selectedGatewayResourceSet.id;
                    } else {
                        console.log('Creating new gateway access with permission:', gatewayPermission);
                        resourceAccesses.push({
                            resourceSetId: selectedGatewayResourceSet.id,
                            permissionLevel: gatewayPermission
                        });
                    }
                }
            }
        }
        
        // Always check for cleanup of gateway mappings when no resources are selected
        if (!window.gatewayAllSelectedState) {
            const selectedGatewaysContainer = document.getElementById('groupManageGatewaysList');
            const selectedGateways = selectedGatewaysContainer.querySelectorAll('.resource-section:last-child .resource-item');
            
            if (selectedGateways.length === 0) {
                console.log('No gateways selected, checking for existing mappings to remove...');
                
                // Find existing gateway resource set for this group
                const resourceSets = await apiCall('/v1/resource-sets');
                const existingGatewayResourceSet = resourceSets.find(rs => 
                    rs.orgId === orgId && 
                    rs.resourceType === 'GATEWAY' && 
                    rs.resourceSelectionType === 'SELECTED' &&
                    rs.name && rs.name.includes(`GROUP-${groupId}`)
                );
                
                if (existingGatewayResourceSet) {
                    console.log('Found existing gateway resource set:', existingGatewayResourceSet.id);
                    const existingMappings = await apiCall(`/v1/resource-sets/${existingGatewayResourceSet.id}/mappings`);
                    console.log('Existing gateway mappings to remove:', existingMappings.length);
                    
                    // Remove all existing mappings
                    for (const mapping of existingMappings) {
                        await apiCall(`/v1/resource-sets/${existingGatewayResourceSet.id}/mappings/${mapping.resourceId}`, {
                            method: 'DELETE'
                        });
                        console.log('Removed gateway mapping:', mapping.resourceId);
                    }
                    
                    // Remove resource access for this empty resource set
                    const gatewayResourceAccessIndex = resourceAccesses.findIndex(ra => ra.resourceSetId === existingGatewayResourceSet.id);
                    if (gatewayResourceAccessIndex !== -1) {
                        console.log('Removing gateway resource access for empty resource set:', existingGatewayResourceSet.id);
                        resourceAccesses.splice(gatewayResourceAccessIndex, 1);
                    }
                }
            }
        }
        
        // Handle content selections from UI
        if (!window.contentAllSelectedState && contentPermission && contentPermission !== 'NONE') {
            const selectedContentsContainer = document.getElementById('groupManageContentsList');
            
            // Check if container exists and has the expected structure
            if (!selectedContentsContainer) {
                console.error('Selected contents container not found');
                showToast('Error: Content selection container not found', 'error');
                return;
            }
            
            const selectedContents = selectedContentsContainer.querySelectorAll('.resource-section:last-child .resource-item');
            console.log('Selected contents found:', selectedContents.length);
            console.log('Selected contents container HTML:', selectedContentsContainer.innerHTML);
            
            if (selectedContents.length > 0) {
                const selectedContentIds = Array.from(selectedContents).map(item => {
                    // Try to get ID from onclick attribute first
                    const onclick = item.getAttribute('onclick');
                    if (onclick) {
                        const match = onclick.match(/toggleContentSelection\('([^']+)'\)/);
                        if (match) return match[1];
                    }
                    
                    // If no onclick on main div, try to get from button onclick
                    const button = item.querySelector('button[onclick*="toggleContentSelection"]');
                    if (button) {
                        const buttonOnclick = button.getAttribute('onclick');
                        const match = buttonOnclick.match(/toggleContentSelection\('([^']+)'\)/);
                        if (match) return match[1];
                    }
                    
                    return null;
                }).filter(id => id);
                
                console.log('Extracted content IDs:', selectedContentIds);
                if (selectedContentIds.length > 0) {
                    // Create or find SELECTED content resource set for this specific group
                    const selectedContentResourceSet = await window.findOrCreateGroupSelectedResourceSet(groupId, orgId, 'DIGITAL_CONTENT');
                    
                    // Get existing mappings for this resource set
                    const existingMappings = await apiCall(`/v1/resource-sets/${selectedContentResourceSet.id}/mappings`);
                    const existingContentIds = existingMappings.map(mapping => mapping.resourceId);
                    console.log('Existing content mappings:', existingContentIds);
                    console.log('New selected content IDs:', selectedContentIds);
                    
                    // Remove mappings for contents that are no longer selected
                    const contentsToRemove = existingContentIds.filter(id => !selectedContentIds.includes(id));
                    console.log('Contents to remove from mappings:', contentsToRemove);
                    
                    for (const contentId of contentsToRemove) {
                        await apiCall(`/v1/resource-sets/${selectedContentResourceSet.id}/mappings/${contentId}`, {
                            method: 'DELETE'
                        });
                        console.log('Removed content mapping:', contentId);
                    }
                    
                    // Add mappings for newly selected contents
                    const contentsToAdd = selectedContentIds.filter(id => !existingContentIds.includes(id));
                    console.log('Contents to add to mappings:', contentsToAdd);
                    
                    for (const contentId of contentsToAdd) {
                        await apiCall(`/v1/resource-sets/${selectedContentResourceSet.id}/mappings?orgId=${encodeURIComponent(orgId)}&resourceType=DIGITAL_CONTENT&resourceId=${encodeURIComponent(contentId)}`, {
                            method: 'POST'
                        });
                        console.log('Added content mapping:', contentId);
                    }
                    
                    // Add resource access to group
                    console.log('Looking for existing content access with resourceSetId:', selectedContentResourceSet.id);
                    
                    // First, try to find existing access with the same resource set ID
                    let existingContentAccess = resourceAccesses.find(ra => ra.resourceSetId === selectedContentResourceSet.id);
                    
                    // If not found, try to find any existing content access for this group (for backward compatibility)
                    if (!existingContentAccess) {
                        console.log('No exact match found, looking for any existing content resource access for this group...');
                        // Get all resource sets to check which ones are content-related for this group
                        const resourceSets = await apiCall('/v1/resource-sets');
                        const contentResourceSetIds = resourceSets
                            .filter(rs => rs.resourceType === 'DIGITAL_CONTENT' && 
                                         rs.orgId === orgId && 
                                         rs.name && rs.name.includes(`GROUP-${groupId}`))
                            .map(rs => rs.id);
                        
                        console.log('Content resource set IDs for this group:', contentResourceSetIds);
                        existingContentAccess = resourceAccesses.find(ra => contentResourceSetIds.includes(ra.resourceSetId));
                        console.log('Found existing content access by resource type for this group:', existingContentAccess);
                    }
                    
                    if (existingContentAccess) {
                        console.log('Updating existing content access permission from', existingContentAccess.permissionLevel, 'to', contentPermission);
                        existingContentAccess.permissionLevel = contentPermission;
                        // Update the resource set ID to the current one for consistency
                        existingContentAccess.resourceSetId = selectedContentResourceSet.id;
                    } else {
                        console.log('Creating new content access with permission:', contentPermission);
                        resourceAccesses.push({
                            resourceSetId: selectedContentResourceSet.id,
                            permissionLevel: contentPermission
                        });
                    }
                }
            }
        }
        
        // Always check for cleanup of content mappings when no resources are selected
        if (!window.contentAllSelectedState) {
            const selectedContentsContainer = document.getElementById('groupManageContentsList');
            const selectedContents = selectedContentsContainer.querySelectorAll('.resource-section:last-child .resource-item');
            
            if (selectedContents.length === 0) {
                console.log('No contents selected, checking for cleanup...');
                console.log('No contents selected, checking for existing mappings to remove...');
                
                // Find existing content resource set for this group
                const resourceSets = await apiCall('/v1/resource-sets');
                const existingContentResourceSet = resourceSets.find(rs => 
                    rs.orgId === orgId && 
                    rs.resourceType === 'DIGITAL_CONTENT' && 
                    rs.resourceSelectionType === 'SELECTED' &&
                    rs.name && rs.name.includes(`GROUP-${groupId}`)
                );
                
                if (existingContentResourceSet) {
                    console.log('Found existing content resource set:', existingContentResourceSet.id);
                    const existingMappings = await apiCall(`/v1/resource-sets/${existingContentResourceSet.id}/mappings`);
                    console.log('Existing content mappings to remove:', existingMappings.length);
                    
                    // Remove all existing mappings
                    for (const mapping of existingMappings) {
                        await apiCall(`/v1/resource-sets/${existingContentResourceSet.id}/mappings/${mapping.resourceId}`, {
                            method: 'DELETE'
                        });
                        console.log('Removed content mapping:', mapping.resourceId);
                    }
                    
                    // Remove resource access for this empty resource set
                    const contentResourceAccessIndex = resourceAccesses.findIndex(ra => ra.resourceSetId === existingContentResourceSet.id);
                    if (contentResourceAccessIndex !== -1) {
                        console.log('Removing content resource access for empty resource set:', existingContentResourceSet.id);
                        resourceAccesses.splice(contentResourceAccessIndex, 1);
                    }
                }
            }
        }
        
        // Clean up resource accesses for empty resource sets
        console.log('Cleaning up resource accesses for empty resource sets...');
        const resourceSets = await apiCall('/v1/resource-sets');
        
        // Remove resource accesses for resource sets that have no mappings
        const resourceAccessesToRemove = [];
        for (const resourceAccess of resourceAccesses) {
            const resourceSet = resourceSets.find(rs => rs.id === resourceAccess.resourceSetId);
            if (resourceSet && resourceSet.resourceSelectionType === 'SELECTED') {
                const mappings = await apiCall(`/v1/resource-sets/${resourceSet.id}/mappings`);
                if (mappings.length === 0) {
                    console.log('Removing resource access for empty resource set:', resourceSet.id);
                    resourceAccessesToRemove.push(resourceAccess);
                }
            }
        }
        
        // Remove the identified resource accesses
        for (const resourceAccessToRemove of resourceAccessesToRemove) {
            const index = resourceAccesses.indexOf(resourceAccessToRemove);
            if (index !== -1) {
                resourceAccesses.splice(index, 1);
                console.log('Removed resource access:', resourceAccessToRemove.resourceSetId);
            }
        }
        
        // Update existing resource accesses with new permissions (fallback)
        console.log('Updating existing resource accesses with new permissions...');
        for (const resourceAccess of resourceAccesses) {
            // Find the resource set to determine its type
            try {
                const resourceSets = await apiCall('/v1/resource-sets');
                const resourceSet = resourceSets.find(rs => rs.id === resourceAccess.resourceSetId);
                
                if (resourceSet) {
                    console.log('Found resource set:', resourceSet.name, 'type:', resourceSet.resourceType);
                    
                    // Only update permissions for resource sets that belong to this group
                    const isGroupResourceSet = resourceSet.name && resourceSet.name.includes(`GROUP-${groupId}`);
                    console.log('Is group resource set:', isGroupResourceSet);
                    
                    if (resourceSet.resourceType === 'GATEWAY' && gatewayPermission && gatewayPermission !== 'NONE' && isGroupResourceSet) {
                        console.log('Updating gateway resource access permission from', resourceAccess.permissionLevel, 'to', gatewayPermission);
                        resourceAccess.permissionLevel = gatewayPermission;
                    } else if (resourceSet.resourceType === 'DIGITAL_CONTENT' && contentPermission && contentPermission !== 'NONE' && isGroupResourceSet) {
                        console.log('Updating content resource access permission from', resourceAccess.permissionLevel, 'to', contentPermission);
                        resourceAccess.permissionLevel = contentPermission;
                    }
                }
            } catch (error) {
                console.error('Error finding resource set for access:', resourceAccess.resourceSetId, error);
            }
        }
        
        // Update group with new resource accesses
        const updateData = {
            ...groupDetails,
            resourceAccesses: resourceAccesses
        };
        
        console.log('Updating group with data:', updateData);
        console.log('Resource accesses:', resourceAccesses);
        
        await apiCall(`/groups/${groupId}`, {
            method: 'PUT',
            body: JSON.stringify(updateData)
        });
        
        // Clear the stored selections
        window.gatewayAllSelectedState = null;
        window.contentAllSelectedState = null;
        
        showToast('Group resource management saved successfully', 'success');
        closeModal('groupManageResourcesModal');
        
        // Refresh groups list
        const currentOrgId = document.getElementById('groupOrgSelect').value;
        if (currentOrgId) {
            loadGroupsByOrg(currentOrgId);
        } else {
            loadAllGroups();
        }
    } catch (error) {
        console.error('Error saving group resource management:', error);
        showToast('Failed to save group resource management: ' + (error.message || 'Unknown error'), 'error');
    }
};

// Function to check and update Save button state
window.updateSaveButtonState = function() {
    console.log('updateSaveButtonState called');
    
    // Find the save button more reliably
    const saveButton = document.querySelector('#groupManageResourcesModal button[onclick="saveGroupResourceManagement()"]');
    if (!saveButton) {
        console.log('Save button not found');
        return;
    }
    
    const gatewayPermission = document.getElementById('gatewayPermissionSelect')?.value;
    const contentPermission = document.getElementById('contentPermissionSelect')?.value;
    
    console.log('Permissions:', { gatewayPermission, contentPermission });
    console.log('Gateway permission value:', gatewayPermission);
    console.log('Content permission value:', contentPermission);
    
    // Check if any resources are selected
    const gatewayContainer = document.getElementById('groupManageGatewaysList');
    const contentContainer = document.getElementById('groupManageContentsList');
    
    console.log('Gateway container found:', !!gatewayContainer);
    console.log('Content container found:', !!contentContainer);
    
    const gatewaySelectedItems = gatewayContainer?.querySelectorAll('.resource-section:last-child .resource-item');
    const contentSelectedItems = contentContainer?.querySelectorAll('.resource-section:last-child .resource-item');
    
    console.log('Gateway selected items:', gatewaySelectedItems?.length || 0);
    console.log('Content selected items:', contentSelectedItems?.length || 0);
    
    // Debug: Check the actual HTML structure
    if (gatewayContainer) {
        const allGatewaySections = gatewayContainer.querySelectorAll('.resource-section');
        console.log('Gateway sections found:', allGatewaySections.length);
        if (allGatewaySections.length > 0) {
            const lastGatewaySection = allGatewaySections[allGatewaySections.length - 1];
            const lastGatewayItems = lastGatewaySection.querySelectorAll('.resource-item');
            console.log('Last gateway section items:', lastGatewayItems.length);
        }
    }
    
    if (contentContainer) {
        const allContentSections = contentContainer.querySelectorAll('.resource-section');
        console.log('Content sections found:', allContentSections.length);
        if (allContentSections.length > 0) {
            const lastContentSection = allContentSections[allContentSections.length - 1];
            const lastContentItems = lastContentSection.querySelectorAll('.resource-item');
            console.log('Last content section items:', lastContentItems.length);
        }
    }
    
    const hasGatewaySelections = window.gatewayAllSelectedState || (gatewaySelectedItems?.length > 0);
    const hasContentSelections = window.contentAllSelectedState || (contentSelectedItems?.length > 0);
    
    console.log('Gateway all selected:', window.gatewayAllSelectedState);
    console.log('Content all selected:', window.contentAllSelectedState);
    console.log('Has gateway selections:', hasGatewaySelections);
    console.log('Has content selections:', hasContentSelections);
    
    // Check if permissions are set for selected resources
    const gatewayPermissionValid = !hasGatewaySelections || (gatewayPermission && gatewayPermission !== 'NONE');
    const contentPermissionValid = !hasContentSelections || (contentPermission && contentPermission !== 'NONE');
    
    console.log('Gateway permission valid:', gatewayPermissionValid);
    console.log('Content permission valid:', contentPermissionValid);
    console.log('Final validation - both valid:', gatewayPermissionValid && contentPermissionValid);
    
    // Enable/disable save button
    if (gatewayPermissionValid && contentPermissionValid) {
        saveButton.disabled = false;
        saveButton.classList.remove('btn-secondary');
        saveButton.classList.add('btn-primary');
        console.log('Save button enabled');
    } else {
        saveButton.disabled = true;
        saveButton.classList.remove('btn-primary');
        saveButton.classList.add('btn-secondary');
        console.log('Save button disabled');
    }
};

// Temporary debug function - call this from console to manually enable save button
window.debugEnableSaveButton = function() {
    const saveButton = document.querySelector('#groupManageResourcesModal button[onclick="saveGroupResourceManagement()"]');
    if (saveButton) {
        saveButton.disabled = false;
        saveButton.classList.remove('btn-secondary');
        saveButton.classList.add('btn-primary');
        console.log('Save button manually enabled for debugging');
    } else {
        console.log('Save button not found');
    }
};

// Debug function to check current state
window.debugCheckState = function() {
    console.log('=== DEBUG STATE CHECK ===');
    
    const gatewayPermission = document.getElementById('gatewayPermissionSelect')?.value;
    const contentPermission = document.getElementById('contentPermissionSelect')?.value;
    
    console.log('Gateway permission:', gatewayPermission);
    console.log('Content permission:', contentPermission);
    
    const gatewayContainer = document.getElementById('groupManageGatewaysList');
    const contentContainer = document.getElementById('groupManageContentsList');
    
    console.log('Gateway container exists:', !!gatewayContainer);
    console.log('Content container exists:', !!contentContainer);
    
    if (gatewayContainer) {
        const sections = gatewayContainer.querySelectorAll('.resource-section');
        console.log('Gateway sections:', sections.length);
        sections.forEach((section, index) => {
            const items = section.querySelectorAll('.resource-item');
            console.log(`Gateway section ${index}:`, items.length, 'items');
        });
    }
    
    if (contentContainer) {
        const sections = contentContainer.querySelectorAll('.resource-section');
        console.log('Content sections:', sections.length);
        sections.forEach((section, index) => {
            const items = section.querySelectorAll('.resource-item');
            console.log(`Content section ${index}:`, items.length, 'items');
        });
    }
    
    console.log('Gateway all selected:', window.gatewayAllSelectedState);
    console.log('Content all selected:', window.contentAllSelectedState);
    
    const saveButton = document.querySelector('#groupManageResourcesModal button[onclick="saveGroupResourceManagement()"]');
    console.log('Save button found:', !!saveButton);
    if (saveButton) {
        console.log('Save button disabled:', saveButton.disabled);
        console.log('Save button classes:', saveButton.className);
    }
    
    console.log('=== END DEBUG STATE CHECK ===');
};

// Define functions in global scope immediately
window.showViewResources = function(groupId, groupName) {
    console.log('showViewResources called with:', { groupId, groupName });
    window.showGroupViewResourcesModalFull(groupId, groupName);
};

window.showManageResources = function(groupId, groupName) {
    console.log('showManageResources called with:', { groupId, groupName });
    window.showGroupManageResourcesModalFull(groupId, groupName);
};

// Full implementation functions - also in global scope
window.showGroupViewResourcesModalFull = async function(groupId, groupName) {
    console.log('showGroupViewResourcesModalFull called with:', { groupId, groupName });
    try {
        // Load group details
        const groupDetails = await apiCall(`/groups/${groupId}`);
        console.log('Group details loaded:', groupDetails);
        
        // Set group info
        document.getElementById('groupViewResourcesGroupId').value = groupId;
        document.getElementById('groupViewResourcesGroupName').value = groupName;
        
        // Load gateways and contents for the specific group
        console.log('Loading resources for groupId:', groupId);
        await Promise.all([
            window.loadGatewaysForViewModal(groupId),
            window.loadContentsForViewModal(groupId)
        ]);
        
        showModal('groupViewResourcesModal');
    } catch (error) {
        console.error('Error in showGroupViewResourcesModal:', error);
        showToast('Failed to load group resources', 'error');
    }
};

window.showGroupManageResourcesModalFull = async function(groupId, groupName) {
    console.log('showGroupManageResourcesModalFull called with:', { groupId, groupName });
    try {
        // Load group details
        const groupDetails = await apiCall(`/groups/${groupId}`);
        console.log('Group details loaded:', groupDetails);
        
        // Set group info
        document.getElementById('groupManageResourcesGroupId').value = groupId;
        document.getElementById('groupManageResourcesGroupName').value = groupName;
        
        // Load existing permissions into dropdowns
        const gatewayPermSelect = document.getElementById('gatewayPermissionSelect');
        const contentPermSelect = document.getElementById('contentPermissionSelect');
        
        // Find existing permissions from group's resource accesses
        const existingGatewayAccess = groupDetails.resourceAccesses?.find(ra => {
            // This would need to be enhanced to properly identify gateway resource sets
            return ra.resourceSetId && ra.permissionLevel;
        });
        
        const existingContentAccess = groupDetails.resourceAccesses?.find(ra => {
            // This would need to be enhanced to properly identify content resource sets
            return ra.resourceSetId && ra.permissionLevel;
        });
        
        console.log('Existing gateway access:', existingGatewayAccess);
        console.log('Existing content access:', existingContentAccess);
        
        if (gatewayPermSelect) {
            if (existingGatewayAccess) {
                gatewayPermSelect.value = existingGatewayAccess.permissionLevel;
                console.log('Set gateway permission dropdown to existing value:', existingGatewayAccess.permissionLevel);
            } else {
                gatewayPermSelect.value = 'NONE';
                console.log('Reset gateway permission dropdown to NONE');
            }
        }
        
        if (contentPermSelect) {
            if (existingContentAccess) {
                contentPermSelect.value = existingContentAccess.permissionLevel;
                console.log('Set content permission dropdown to existing value:', existingContentAccess.permissionLevel);
            } else {
                contentPermSelect.value = 'NONE';
                console.log('Reset content permission dropdown to NONE');
            }
        }
        
        // Reset selections
        currentGroupResourceSelections = { 
            gateways: { ids: new Set(), permission: 'NONE', useAll: false },
            contents: { ids: new Set(), permission: 'NONE', useAll: false }
        };
        
        // Clear any previous "Select All" states
        window.gatewayAllSelectedState = null;
        window.contentAllSelectedState = null;
        
        // Note: Permission dropdowns are already set above based on existing permissions
        
        // Load gateways and contents for the group
        console.log('Loading resources for groupId:', groupId);
        await Promise.all([
            window.loadGatewaysForManageModal(groupId),
            window.loadContentsForManageModal(groupId)
        ]);
        
        showModal('groupManageResourcesModal');
        
        // Add event listeners for permission dropdowns
        const gatewaySelect = document.getElementById('gatewayPermissionSelect');
        const contentSelect = document.getElementById('contentPermissionSelect');
        
        if (gatewaySelect) {
            gatewaySelect.addEventListener('change', function() {
                console.log('Gateway permission changed to:', this.value);
                window.updateSaveButtonState();
            });
        }
        
        if (contentSelect) {
            contentSelect.addEventListener('change', function() {
                console.log('Content permission changed to:', this.value);
                window.updateSaveButtonState();
            });
        }
        
        // Initial save button state
        window.updateSaveButtonState();
    } catch (error) {
        console.error('Error in showGroupManageResourcesModal:', error);
        showToast('Failed to load group resources', 'error');
    }
};

// Helper functions for loading resources - also in global scope
window.loadGatewaysForViewModal = async function(groupId) {
    console.log('loadGatewaysForViewModal called with groupId:', groupId);
    try {
        console.log('Making API call to:', `/gateways/group-resources/group/${groupId}`);
        const result = await groupResourceApiCall(`/gateways/group-resources/group/${groupId}`);
        const gateways = result.inGroup || [];
        console.log('Gateways loaded:', gateways);
        const container = document.getElementById('groupViewGatewaysList');
        
        if (!gateways || gateways.length === 0) {
            container.innerHTML = '<div class="empty-state"><p>No gateways found for this group</p></div>';
            return;
        }
        
        container.innerHTML = gateways.map(gateway => `
            <div class="data-card">
                <div class="data-card-header">
                    <div class="data-card-title">${gateway.name}</div>
                </div>
                <div class="data-card-content">
                    <div class="data-item">
                        <span class="data-label">ID:</span>
                        <span class="data-value">${gateway.id}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Description:</span>
                        <span class="data-value">${gateway.description || 'N/A'}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Status:</span>
                        <span class="data-value">${gateway.status || 'N/A'}</span>
                    </div>
                </div>
            </div>
        `).join('');
    } catch (error) {
        console.error('Error loading gateways for view:', error);
        document.getElementById('groupViewGatewaysList').innerHTML = '<div class="error-state"><p>Failed to load gateways</p></div>';
    }
};

window.loadContentsForViewModal = async function(groupId) {
    console.log('loadContentsForViewModal called with groupId:', groupId);
    try {
        console.log('Making API call to:', `/contents/group-resources/group/${groupId}`);
        const result = await groupResourceApiCall(`/contents/group-resources/group/${groupId}`);
        const contents = result.inGroup || [];
        console.log('Contents loaded:', contents);
        const container = document.getElementById('groupViewContentsList');
        
        if (!contents || contents.length === 0) {
            container.innerHTML = '<div class="empty-state"><p>No contents found for this group</p></div>';
            return;
        }
        
        container.innerHTML = contents.map(content => `
            <div class="data-card">
                <div class="data-card-header">
                    <div class="data-card-title">${content.name}</div>
                </div>
                <div class="data-card-content">
                    <div class="data-item">
                        <span class="data-label">ID:</span>
                        <span class="data-value">${content.id}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Description:</span>
                        <span class="data-value">${content.description || 'N/A'}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Type:</span>
                        <span class="data-value">${content.type || 'N/A'}</span>
                    </div>
                </div>
            </div>
        `).join('');
    } catch (error) {
        console.error('Error loading contents for view:', error);
        document.getElementById('groupViewContentsList').innerHTML = '<div class="error-state"><p>Failed to load contents</p></div>';
    }
};

window.loadGatewaysForManageModal = async function(groupId) {
    console.log('loadGatewaysForManageModal called with groupId:', groupId);
    try {
        const result = await groupResourceApiCall(`/gateways/group-resources/group/${groupId}`);
        const container = document.getElementById('groupManageGatewaysList');
        
        const gatewaysInGroup = result.inGroup || [];
        const gatewaysNotInGroup = result.notInGroup || [];
        
        if (gatewaysInGroup.length === 0 && gatewaysNotInGroup.length === 0) {
            container.innerHTML = '<div class="empty-state"><p>No gateways found for this organization</p></div>';
            return;
        }
        
        container.innerHTML = `
            <div class="resource-selection-container">
                <div class="resource-section">
                    <h4>Available Gateways</h4>
                    <div class="resource-list">
                        ${gatewaysNotInGroup.map(gateway => `
                            <div class="resource-item" onclick="toggleGatewaySelection('${gateway.id}')">
                                <div class="resource-info">
                                    <strong>${gateway.name}</strong>
                                    <small>${gateway.description || 'No description'}</small>
                                </div>
                                <button class="btn btn-sm btn-primary" onclick="event.stopPropagation(); toggleGatewaySelection('${gateway.id}')">
                                    <i class="fas fa-plus"></i> Add
                                </button>
                            </div>
                        `).join('')}
                    </div>
                </div>
                <div class="resource-section">
                    <h4>Selected Gateways</h4>
                    <div class="resource-list">
                        ${gatewaysInGroup.map(gateway => `
                            <div class="resource-item selected">
                                <div class="resource-info">
                                    <strong>${gateway.name}</strong>
                                    <small>${gateway.description || 'No description'}</small>
                                </div>
                                <button class="btn btn-sm btn-danger" onclick="toggleGatewaySelection('${gateway.id}')">
                                    <i class="fas fa-minus"></i> Remove
                                </button>
                            </div>
                        `).join('')}
                    </div>
                </div>
            </div>
        `;
    } catch (error) {
        console.error('Error loading gateways for management:', error);
        document.getElementById('groupManageGatewaysList').innerHTML = '<div class="error-state"><p>Failed to load gateways</p></div>';
    }
};

window.loadContentsForManageModal = async function(groupId) {
    console.log('loadContentsForManageModal called with groupId:', groupId);
    try {
        const result = await groupResourceApiCall(`/contents/group-resources/group/${groupId}`);
        const container = document.getElementById('groupManageContentsList');
        
        const contentsInGroup = result.inGroup || [];
        const contentsNotInGroup = result.notInGroup || [];
        
        if (contentsInGroup.length === 0 && contentsNotInGroup.length === 0) {
            container.innerHTML = '<div class="empty-state"><p>No contents found for this organization</p></div>';
            return;
        }
        
        container.innerHTML = `
            <div class="resource-selection-container">
                <div class="resource-section">
                    <h4>Available Contents</h4>
                    <div class="resource-list">
                        ${contentsNotInGroup.map(content => `
                            <div class="resource-item" onclick="toggleContentSelection('${content.id}')">
                                <div class="resource-info">
                                    <strong>${content.name}</strong>
                                    <small>${content.description || 'No description'}</small>
                                </div>
                                <button class="btn btn-sm btn-primary" onclick="event.stopPropagation(); toggleContentSelection('${content.id}')">
                                    <i class="fas fa-plus"></i> Add
                                </button>
                            </div>
                        `).join('')}
                    </div>
                </div>
                <div class="resource-section">
                    <h4>Selected Contents</h4>
                    <div class="resource-list">
                        ${contentsInGroup.map(content => `
                            <div class="resource-item selected">
                                <div class="resource-info">
                                    <strong>${content.name}</strong>
                                    <small>${content.description || 'No description'}</small>
                                </div>
                                <button class="btn btn-sm btn-danger" onclick="toggleContentSelection('${content.id}')">
                                    <i class="fas fa-minus"></i> Remove
                                </button>
                            </div>
                        `).join('')}
                    </div>
                </div>
            </div>
        `;
    } catch (error) {
        console.error('Error loading contents for management:', error);
        document.getElementById('groupManageContentsList').innerHTML = '<div class="error-state"><p>Failed to load contents</p></div>';
    }
};

// Additional helper functions for the manage modal
window.toggleGatewaySelection = function(gatewayId) {
    console.log('toggleGatewaySelection called with gatewayId:', gatewayId);
    
    // Get current group ID
    const groupId = document.getElementById('groupManageResourcesGroupId').value;
    if (!groupId) {
        console.error('No group ID found');
        return;
    }
    
    // Find the gateway element in the current display
    const container = document.getElementById('groupManageGatewaysList');
    if (!container) {
        console.error('Container groupManageGatewaysList not found');
        return;
    }
    
    const availableSection = container.querySelector('.resource-section:first-child .resource-list');
    const selectedSection = container.querySelector('.resource-section:last-child .resource-list');
    
    if (!availableSection || !selectedSection) {
        console.error('Available or selected section not found');
        return;
    }
    
    // Find the gateway element in selected list
    // Selected items don't have onclick on the main div, so we need to look for the button
    let selectedGatewayElement = selectedSection.querySelector(`[onclick*="${gatewayId}"]`);
    if (!selectedGatewayElement) {
        // If not found by onclick, try to find by button onclick
        const selectedButton = selectedSection.querySelector(`button[onclick*="${gatewayId}"]`);
        if (selectedButton) {
            selectedGatewayElement = selectedButton.closest('.resource-item');
        }
    }
    
    // Ensure we have the resource-item container, not the button
    if (selectedGatewayElement && selectedGatewayElement.classList.contains('btn')) {
        selectedGatewayElement = selectedGatewayElement.closest('.resource-item');
    }
    
    if (selectedGatewayElement) {
        console.log('Found selected gateway element:', selectedGatewayElement);
        console.log('Element class list:', selectedGatewayElement.classList.toString());
        console.log('Element tag name:', selectedGatewayElement.tagName);
        
        // Gateway is in selected list, move it to available
        const nameElement = selectedGatewayElement.querySelector('strong');
        const descriptionElement = selectedGatewayElement.querySelector('small');
        
        console.log('Name element:', nameElement);
        console.log('Description element:', descriptionElement);
        
        if (!nameElement || !descriptionElement) {
            console.error('Could not find name or description elements in selected gateway');
            console.log('Selected gateway element HTML:', selectedGatewayElement.innerHTML);
            return;
        }
        
        const gatewayName = nameElement.textContent;
        const gatewayDescription = descriptionElement.textContent;
        
        // Create available gateway element
        const availableElement = document.createElement('div');
        availableElement.className = 'resource-item';
        availableElement.setAttribute('onclick', `toggleGatewaySelection('${gatewayId}')`);
        availableElement.innerHTML = `
            <div class="resource-info">
                <strong>${gatewayName}</strong>
                <small>${gatewayDescription}</small>
            </div>
            <button class="btn btn-sm btn-primary" onclick="event.stopPropagation(); toggleGatewaySelection('${gatewayId}')">
                <i class="fas fa-plus"></i> Add
            </button>
        `;
        
        availableSection.appendChild(availableElement);
        selectedGatewayElement.remove();
        showToast('Gateway removed from selection', 'success');
    } else {
        // Gateway is in available list, move it to selected
        const availableGatewayElement = availableSection.querySelector(`[onclick*="${gatewayId}"]`);
        if (availableGatewayElement) {
            const nameElement = availableGatewayElement.querySelector('strong');
            const descriptionElement = availableGatewayElement.querySelector('small');
            
            if (!nameElement || !descriptionElement) {
                console.error('Could not find name or description elements in available gateway');
                return;
            }
            
            const gatewayName = nameElement.textContent;
            const gatewayDescription = descriptionElement.textContent;
            
            // Create selected gateway element
            const selectedElement = document.createElement('div');
            selectedElement.className = 'resource-item selected';
            selectedElement.setAttribute('onclick', `toggleGatewaySelection('${gatewayId}')`);
            selectedElement.innerHTML = `
                <div class="resource-info">
                    <strong>${gatewayName}</strong>
                    <small>${gatewayDescription}</small>
                </div>
                <button class="btn btn-sm btn-danger" onclick="event.stopPropagation(); toggleGatewaySelection('${gatewayId}')">
                    <i class="fas fa-minus"></i> Remove
                </button>
            `;
            
            selectedSection.appendChild(selectedElement);
            availableGatewayElement.remove();
            showToast('Gateway added to selection', 'success');
        }
    }
    
    // Update save button state
    window.updateSaveButtonState();
};

window.toggleContentSelection = function(contentId) {
    console.log('toggleContentSelection called with contentId:', contentId);
    
    // Get current group ID
    const groupId = document.getElementById('groupManageResourcesGroupId').value;
    if (!groupId) {
        console.error('No group ID found');
        return;
    }
    
    // Find the content element in the current display
    const container = document.getElementById('groupManageContentsList');
    if (!container) {
        console.error('Container groupManageContentsList not found');
        return;
    }
    
    const availableSection = container.querySelector('.resource-section:first-child .resource-list');
    const selectedSection = container.querySelector('.resource-section:last-child .resource-list');
    
    if (!availableSection || !selectedSection) {
        console.error('Available or selected section not found');
        return;
    }
    
    // Find the content element in selected list
    // Selected items don't have onclick on the main div, so we need to look for the button
    let selectedContentElement = selectedSection.querySelector(`[onclick*="${contentId}"]`);
    if (!selectedContentElement) {
        // If not found by onclick, try to find by button onclick
        const selectedButton = selectedSection.querySelector(`button[onclick*="${contentId}"]`);
        if (selectedButton) {
            selectedContentElement = selectedButton.closest('.resource-item');
        }
    }
    
    // Ensure we have the resource-item container, not the button
    if (selectedContentElement && selectedContentElement.classList.contains('btn')) {
        selectedContentElement = selectedContentElement.closest('.resource-item');
    }
    
    if (selectedContentElement) {
        console.log('Found selected content element:', selectedContentElement);
        console.log('Element class list:', selectedContentElement.classList.toString());
        console.log('Element tag name:', selectedContentElement.tagName);
        
        // Content is in selected list, move it to available
        const nameElement = selectedContentElement.querySelector('strong');
        const descriptionElement = selectedContentElement.querySelector('small');
        
        console.log('Name element:', nameElement);
        console.log('Description element:', descriptionElement);
        
        if (!nameElement || !descriptionElement) {
            console.error('Could not find name or description elements in selected content');
            console.log('Selected content element HTML:', selectedContentElement.innerHTML);
            return;
        }
        
        const contentName = nameElement.textContent;
        const contentDescription = descriptionElement.textContent;
        
        // Create available content element
        const availableElement = document.createElement('div');
        availableElement.className = 'resource-item';
        availableElement.setAttribute('onclick', `toggleContentSelection('${contentId}')`);
        availableElement.innerHTML = `
            <div class="resource-info">
                <strong>${contentName}</strong>
                <small>${contentDescription}</small>
            </div>
            <button class="btn btn-sm btn-primary" onclick="event.stopPropagation(); toggleContentSelection('${contentId}')">
                <i class="fas fa-plus"></i> Add
            </button>
        `;
        
        availableSection.appendChild(availableElement);
        selectedContentElement.remove();
        showToast('Content removed from selection', 'success');
    } else {
        // Content is in available list, move it to selected
        const availableContentElement = availableSection.querySelector(`[onclick*="${contentId}"]`);
        if (availableContentElement) {
            const nameElement = availableContentElement.querySelector('strong');
            const descriptionElement = availableContentElement.querySelector('small');
            
            if (!nameElement || !descriptionElement) {
                console.error('Could not find name or description elements in available content');
                return;
            }
            
            const contentName = nameElement.textContent;
            const contentDescription = descriptionElement.textContent;
            
            // Create selected content element
            const selectedElement = document.createElement('div');
            selectedElement.className = 'resource-item selected';
            selectedElement.setAttribute('onclick', `toggleContentSelection('${contentId}')`);
            selectedElement.innerHTML = `
                <div class="resource-info">
                    <strong>${contentName}</strong>
                    <small>${contentDescription}</small>
                </div>
                <button class="btn btn-sm btn-danger" onclick="event.stopPropagation(); toggleContentSelection('${contentId}')">
                    <i class="fas fa-minus"></i> Remove
                </button>
            `;
            
            selectedSection.appendChild(selectedElement);
            availableContentElement.remove();
            showToast('Content added to selection', 'success');
        }
    }
    
    // Update save button state
    console.log('Calling updateSaveButtonState from toggleContentSelection');
    window.updateSaveButtonState();
};

window.selectAllGatewaysForGroup = function() {
    console.log('selectAllGatewaysForGroup called');
    
    const groupId = document.getElementById('groupManageResourcesGroupId').value;
    const permissionLevel = document.getElementById('gatewayPermissionSelect').value;
    
    if (!groupId) {
        showToast('No group selected', 'error');
        return;
    }
    
    if (!permissionLevel || permissionLevel === 'NONE') {
        showToast('Please select a permission level', 'error');
        return;
    }
    
    // Just disable the resource selection UI - backend changes will happen on Save
    document.getElementById('gatewayResourceSelection').style.display = 'none';
    document.getElementById('gatewayAllSelected').style.display = 'block';
    
    // Store the selection state for later use when Save is clicked
    window.gatewayAllSelectedState = {
        groupId: groupId,
        permissionLevel: permissionLevel
    };
    
    showToast('All gateways selected - click Save to apply changes', 'success');
    
    // Update save button state
    console.log('Calling updateSaveButtonState from selectAllGatewaysForGroup');
    window.updateSaveButtonState();
};

window.selectAllContentsForGroup = function() {
    console.log('selectAllContentsForGroup called');
    
    const groupId = document.getElementById('groupManageResourcesGroupId').value;
    const permissionLevel = document.getElementById('contentPermissionSelect').value;
    
    if (!groupId) {
        showToast('No group selected', 'error');
        return;
    }
    
    if (!permissionLevel || permissionLevel === 'NONE') {
        showToast('Please select a permission level', 'error');
        return;
    }
    
    // Just disable the resource selection UI - backend changes will happen on Save
    document.getElementById('contentResourceSelection').style.display = 'none';
    document.getElementById('contentAllSelected').style.display = 'block';
    
    // Store the selection state for later use when Save is clicked
    window.contentAllSelectedState = {
        groupId: groupId,
        permissionLevel: permissionLevel
    };
    
    showToast('All contents selected - click Save to apply changes', 'success');
    
    // Update save button state
    console.log('Calling updateSaveButtonState from selectAllContentsForGroup');
    window.updateSaveButtonState();
};

window.switchTab = function(tabId) {
    // Hide all tab contents
    document.querySelectorAll('.tab-content').forEach(content => {
        content.classList.remove('active');
    });
    
    // Remove active class from all tab buttons
    document.querySelectorAll('.tab-button').forEach(button => {
        button.classList.remove('active');
    });
    
    // Show selected tab content
    document.getElementById(tabId).classList.add('active');
    
    // Add active class to clicked button
    const clickedButton = event.target;
    if (clickedButton) {
        clickedButton.classList.add('active');
    }
};

window.switchManageTab = function(tabId) {
    // Hide all tab contents
    document.querySelectorAll('.tab-content').forEach(content => {
        content.classList.remove('active');
    });
    
    // Remove active class from all tab buttons
    document.querySelectorAll('.tab-button').forEach(button => {
        button.classList.remove('active');
    });
    
    // Show selected tab content
    document.getElementById(tabId).classList.add('active');
    
    // Add active class to clicked button
    const clickedButton = event.target;
    if (clickedButton) {
        clickedButton.classList.add('active');
    }
};

// API Base URL
const API_BASE = '/api';

// Initialize the application
document.addEventListener('DOMContentLoaded', function() {
    initializeNavigation();
    loadOrganizations();
    loadUsersForCurrentUserSelect();
    setupEventListeners();
    
    // Set initial user selector state for default section (organizations)
    toggleUserSelector('organisations');
});

// Navigation functionality
function initializeNavigation() {
    const navButtons = document.querySelectorAll('.nav-btn');
    const sections = document.querySelectorAll('.content-section');

    navButtons.forEach(button => {
        button.addEventListener('click', () => {
            const targetSection = button.getAttribute('data-section');
            
            // Update active button
            navButtons.forEach(btn => btn.classList.remove('active'));
            button.classList.add('active');
            
            // Show target section
            sections.forEach(section => {
                section.classList.remove('active');
                if (section.id === targetSection) {
                    section.classList.add('active');
                }
            });
            
            // Show/hide user selector based on section
            toggleUserSelector(targetSection);
            
            // Load data for the section
            loadSectionData(targetSection);
        });
    });
}

// Toggle user selector visibility and content section state
function toggleUserSelector(section) {
    const userSelector = document.getElementById('userSelector');
    const requiresUser = section === 'gateways' || section === 'contents';
    
    console.log('Toggling user selector for section:', section, 'requiresUser:', requiresUser);
    
    if (requiresUser) {
        userSelector.style.display = 'flex';
        console.log('User selector should be visible');
        
        // Show appropriate content based on user selection
        if (!currentUserId) {
            toggleContentVisibility(section, false);
            const select = document.getElementById('currentUserSelect');
            if (select) {
                select.classList.add('warning');
            }
        } else {
            toggleContentVisibility(section, true);
            const select = document.getElementById('currentUserSelect');
            if (select) {
                select.classList.remove('warning');
            }
        }
    } else {
        userSelector.style.display = 'none';
        console.log('User selector should be hidden');
        
        // Clear current user if it was set, as it's not needed for this section
        if (currentUserId) {
            currentUserId = null;
            const select = document.getElementById('currentUserSelect');
            if (select) {
                select.value = '';
                select.classList.remove('warning');
            }
        }
    }
}

// Show user selection required message or load user's accessible data
function toggleContentVisibility(section, show) {
    const sectionContainer = document.getElementById(section);
    const container = section === 'gateways' ? document.getElementById('gatewaysList') : document.getElementById('contentsList');
    const sectionHeader = sectionContainer?.querySelector('.section-header');
    const searchBar = sectionContainer?.querySelector('.search-bar');
    
    if (!container || !sectionContainer) return;
    
    if (show && currentUserId) {
        // User is selected, show the section content and load data
        sectionHeader.style.display = 'flex';
        searchBar.style.display = 'flex';
        
        if (section === 'gateways') {
            loadUserGateways();
        } else if (section === 'contents') {
            loadUserContents();
        }
    } else {
        // No user selected, hide section controls and show selection required message
        sectionHeader.style.display = 'none';
        searchBar.style.display = 'none';
        
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-user-lock"></i>
                <h3>User Selection Required</h3>
                <p>Please select a user from the dropdown above to view ${section === 'gateways' ? 'gateways' : 'digital contents'} they have access to.</p>
            </div>
        `;
    }
}

function loadSectionData(section) {
    switch(section) {
        case 'organisations':
            loadOrganizations();
            break;
        case 'users':
            loadAllUsers();
            break;
        case 'roles':
            loadOrganizationsForSelect('roleOrgSelect');
            loadRoles();
            break;
        case 'groups':
            loadOrganizationsForSelect('groupOrgSelect');
            loadAllGroups();
            break;
        case 'permissions':
            loadPermissions();
            break;
        case 'resources':
            loadOrganizationsForSelect('resourceOrgSelect');
            loadAllResourceSets();
            break;
        case 'gateways':
            // Organization dropdown will be populated when user is selected
            if (currentUserId) {
                loadUserGateways();
            } else {
                loadAllGateways();
            }
            break;
        case 'contents':
            // Organization dropdown will be populated when user is selected
            if (currentUserId) {
                loadUserContents();
            } else {
                loadAllContents();
            }
            break;
        case 'user-compact':
            loadUsersForCompactSelect();
            loadOrganizationsForCompactSelect();
            // Ensure View JSON button is hidden initially
            const viewJsonBtn = document.getElementById('viewJsonBtn');
            if (viewJsonBtn) {
                viewJsonBtn.style.display = 'none';
            }
            break;
        case 'settings':
            loadUsersForAdminSelect();
            loadAdminUsersList();
            break;
    }
}

// Load users for current user selector
async function loadUsersForCurrentUserSelect() {
    try {
        const data = await apiCall('/users');
        const select = document.getElementById('currentUserSelect');
        if (select) {
            select.innerHTML = '<option value="">Select User</option>';
            data.forEach(user => {
                const option = document.createElement('option');
                option.value = user.id;
                option.textContent = `${user.firstName} ${user.lastName} (${user.username})`;
                select.appendChild(option);
            });
            
            // Add change event listener
            select.addEventListener('change', function() {
                currentUserId = this.value;
                console.log('Current user changed to:', currentUserId);
                
                // Update visual state
                if (currentUserId) {
                    this.classList.remove('warning');
                    
                                    // Load data for current section if user is selected
                const activeSection = document.querySelector('.content-section.active');
                if (activeSection) {
                    const sectionId = activeSection.id;
                    if (sectionId === 'gateways') {
                        toggleContentVisibility(sectionId, true);
                    } else if (sectionId === 'contents') {
                        toggleContentVisibility(sectionId, true);
                    }
                }
            } else {
                this.classList.add('warning');
                
                // Hide content when no user is selected
                const activeSection = document.querySelector('.content-section.active');
                if (activeSection) {
                    const sectionId = activeSection.id;
                    if (sectionId === 'gateways' || sectionId === 'contents') {
                        toggleContentVisibility(sectionId, false);
                    }
                }
            }
            });
            
            // Set initial warning state
            if (!currentUserId) {
                select.classList.add('warning');
            }
        }
    } catch (error) {
        console.error('Failed to load users for current user select:', error);
        showToast('Failed to load users', 'error');
    }
}

function setupEventListeners() {

    
    document.getElementById('roleOrgSelect')?.addEventListener('change', function() {
        if (this.value) {
            loadRolesByOrg(this.value);
        } else {
            loadRoles();
        }
    });
    
    document.getElementById('groupOrgSelect')?.addEventListener('change', function() {
        if (this.value) {
            loadGroupsByOrg(this.value);
        } else {
            loadAllGroups();
        }
    });
    
    document.getElementById('resourceOrgSelect')?.addEventListener('change', function() {
        if (this.value) {
            loadResourceSetsByOrg(this.value);
        } else {
            loadAllResourceSets();
        }
    });
    
    document.getElementById('gatewayOrgSelect')?.addEventListener('change', function() {
        if (!currentUserId) {
            showToast('Please select a user first', 'error');
            return;
        }
        
        if (this.value) {
            // Selected specific organization - get gateways for that org only
            loadGatewaysByOrg(this.value);
        } else {
            // "All Organizations" selected - get gateways from all user's orgs
            loadUserGateways();
        }
    });
    
    document.getElementById('contentOrgSelect')?.addEventListener('change', function() {
        if (!currentUserId) {
            showToast('Please select a user first', 'error');
            return;
        }
        
        if (this.value) {
            // Selected specific organization - get contents for that org only
            loadContentsByOrg(this.value);
        } else {
            // "All Organizations" selected - get contents from all user's orgs
            loadUserContents();
        }
    });
}

// API Helper Functions
async function apiCall(endpoint, options = {}) {
    const defaultOptions = {
        headers: {
            'Content-Type': 'application/json',
        },
    };
    
    // Add X-User-ID header if currentUserId is set
    if (currentUserId) {
        defaultOptions.headers['X-User-ID'] = currentUserId;
        console.log('Adding X-User-ID header:', currentUserId);
    }
    
    // Add X-Org-ID header for CREATE operations (POST to /gateways or /contents)
    const isCreateOperation = (endpoint === '/gateways' || endpoint === '/contents') && 
                             options.method === 'POST';
    
    // Exclude multi-org endpoints that don't need X-Org-ID header
    const isMultiOrgEndpoint = endpoint.includes('/gateways/orgs') || endpoint.includes('/contents/orgs');
    
    if (isCreateOperation && !isMultiOrgEndpoint) {
        // Try to get org ID from the current context
        let orgId = null;
        
        // Check if orgId is passed in options
        if (options.orgId) {
            orgId = options.orgId;
        } else {
            // Try to get from current dropdown selections
            const gatewayOrgSelect = document.getElementById('gatewayOrgSelect');
            const contentOrgSelect = document.getElementById('contentOrgSelect');
            
            if (gatewayOrgSelect && gatewayOrgSelect.value) {
                orgId = gatewayOrgSelect.value;
            } else if (contentOrgSelect && contentOrgSelect.value) {
                orgId = contentOrgSelect.value;
            }
        }
        
        if (orgId) {
            defaultOptions.headers['X-Org-ID'] = orgId;
            console.log('Adding X-Org-ID header:', orgId);
        } else {
            console.warn('X-Org-ID header required but no organization selected');
            showToast('Please select an organization to perform this action', 'warning');
            throw new Error('Organization ID required but not selected');
        }
    }
    
    const finalOptions = { ...defaultOptions, ...options };
    
    // Check if endpoint requires user ID but none is selected
    // Exclude group resource management endpoints from user ID requirement
    const isGroupResourceEndpoint = endpoint.includes('/gateways/orgs') || endpoint.includes('/contents/orgs') || 
                                   endpoint.includes('/gateways/org/') || endpoint.includes('/contents/org/') ||
                                   (endpoint === '/gateways' && !endpoint.includes('?')) || 
                                   (endpoint === '/contents' && !endpoint.includes('?'));
    const requiresUserId = (endpoint.includes('/gateways') || endpoint.includes('/contents')) && !isGroupResourceEndpoint;
    if (requiresUserId && !currentUserId) {
        console.log('User ID required but not selected for endpoint:', endpoint);
        showToast('Please select a user from the dropdown above to perform this action', 'warning');
        throw new Error('User ID required but not selected');
    }
    
    try {
        const response = await fetch(`${API_BASE}${endpoint}`, finalOptions);
        
        if (!response.ok) {
            // Try to extract error message from response body
            const contentType = response.headers.get('content-type');
            if (contentType && contentType.includes('application/json')) {
                const errorData = await response.json();
                const errorMessage = errorData.error || errorData.message || `HTTP ${response.status}: ${response.statusText}`;
                throw new Error(errorMessage);
            } else {
                throw new Error(`HTTP ${response.status}: ${response.statusText}`);
            }
        }
        
        const contentType = response.headers.get('content-type');
        if (contentType && contentType.includes('application/json')) {
            return await response.json();
        }
        
        return await response.text();
    } catch (error) {
        console.error('API call failed:', error);
        showToast('Error: ' + error.message, 'error');
        throw error;
    }
}

// Special API call for group resource management (without user ID requirement)
async function groupResourceApiCall(endpoint, options = {}) {
    const finalOptions = {
        method: 'GET',
        headers: {
            'Content-Type': 'application/json',
            ...options.headers
        },
        ...options
    };

    try {
        const response = await fetch(`${API_BASE}${endpoint}`, finalOptions);
        
        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const contentType = response.headers.get('content-type');
        if (contentType && contentType.includes('application/json')) {
            return await response.json();
        }
        
        return await response.text();
    } catch (error) {
        console.error('Group resource API call failed:', error);
        throw error;
    }
}

// Toast notification
function showToast(message, type = 'info') {
    const toast = document.getElementById('toast');
    toast.textContent = message;
    toast.className = `toast ${type}`;
    toast.classList.add('show');
    
    setTimeout(() => {
        toast.classList.remove('show');
    }, 3000);
}

// Modal functions
function showModal(modalId) {
    console.log('showModal called with modalId:', modalId);
    const modalElement = document.getElementById(modalId);
    if (modalElement) {
        modalElement.style.display = 'block';
        console.log('Modal displayed successfully');
    } else {
        console.error('Modal element not found:', modalId);
    }
}

function closeModal(modalId) {
    document.getElementById(modalId).style.display = 'none';
    resetForm(modalId);
    currentEditingId = null;
    
    // Reset organization field visibility for gateway and content modals
    if (modalId === 'gatewayModal') {
        const orgField = document.getElementById('gatewayOrgId').closest('.form-group');
        orgField.style.display = 'block';

    } else if (modalId === 'contentModal') {
        const orgField = document.getElementById('contentOrgId').closest('.form-group');
        orgField.style.display = 'block';
        const visibilityField = document.getElementById('contentVisibility').closest('.form-group');
        visibilityField.style.display = 'block';
    }
}

function resetForm(modalId) {
    const form = document.querySelector(`#${modalId} form`);
    if (form) {
        form.reset();
    }
}

// Organization Functions
async function loadOrganizations() {
    try {
        const data = await apiCall('/organisations');
        organizations = data;
        displayOrganizations(data);
    } catch (error) {
        showToast('Failed to load organizations', 'error');
    }
}

function displayOrganizations(orgs) {
    const container = document.getElementById('organisationsList');
    
    if (!orgs || orgs.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-building"></i>
                <h3>No Organizations Found</h3>
                <p>Create your first organization to get started.</p>
            </div>
        `;
        return;
    }
    
    container.innerHTML = orgs.map(org => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${org.displayName || org.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editOrganization('${org.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteOrganization('${org.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${org.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Display Name:</span>
                    <span class="data-value">${org.displayName || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${org.id}</span>
                </div>
            </div>
        </div>
    `).join('');
}

function showCreateOrgModal() {
    document.getElementById('orgModalTitle').textContent = 'Create Organization';
    showModal('orgModal');
}

async function saveOrganization() {
    const name = document.getElementById('orgName').value;
    const displayName = document.getElementById('orgDisplayName').value;
    
    if (!name) {
        showToast('Organization name is required', 'error');
        return;
    }
    
    const orgData = {
        name: name,
        displayName: displayName
    };
    
    try {
        if (currentEditingId) {
            await apiCall(`/organisations/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(orgData)
            });
            showToast('Organization updated successfully', 'success');
        } else {
            await apiCall('/organisations', {
                method: 'POST',
                body: JSON.stringify(orgData)
            });
            showToast('Organization created successfully', 'success');
        }
        
        closeModal('orgModal');
        loadOrganizations();
    } catch (error) {
        showToast('Failed to save organization', 'error');
    }
}

async function editOrganization(id) {
    const org = organizations.find(o => o.id === id);
    if (!org) return;
    
    currentEditingId = id;
    document.getElementById('orgModalTitle').textContent = 'Edit Organization';
    document.getElementById('orgName').value = org.name;
    document.getElementById('orgDisplayName').value = org.displayName || '';
    showModal('orgModal');
}

async function deleteOrganization(id) {
    if (!confirm('Are you sure you want to delete this organization?')) return;
    
    try {
        await apiCall(`/organisations/${id}`, { method: 'DELETE' });
        showToast('Organization deleted successfully', 'success');
        loadOrganizations();
    } catch (error) {
        showToast('Failed to delete organization', 'error');
    }
}

function searchOrganizations() {
    const searchTerm = document.getElementById('orgSearch').value.toLowerCase();
    const filtered = organizations.filter(org => 
        org.name.toLowerCase().includes(searchTerm) ||
        (org.displayName && org.displayName.toLowerCase().includes(searchTerm))
    );
    displayOrganizations(filtered);
}

// User Functions
async function loadAllUsers() {
    console.log('loadAllUsers called');
    try {
        const data = await apiCall('/users');
        console.log('Users data loaded:', data.length, 'users');
        users = data;
        await displayUsersWithOrganizations(data);
        console.log('Users display updated');
    } catch (error) {
        console.error('Error in loadAllUsers:', error);
        showToast('Failed to load users', 'error');
    }
}

async function loadUsersByOrg(orgId) {
    try {
        const data = await apiCall(`/users/org/${orgId}`);
        users = data;
        displayUsers(data);
    } catch (error) {
        showToast('Failed to load users', 'error');
    }
}

async function displayUsersWithOrganizations(userList) {
    const container = document.getElementById('usersList');
    
    if (!userList || userList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-users"></i>
                <h3>No Users Found</h3>
                <p>Create your first user to get started.</p>
            </div>
        `;
        return;
    }
    
    // Load organizations and groups for each user
    const usersWithOrgs = await Promise.all(userList.map(async (user) => {
        try {
            const orgs = await apiCall(`/users/${user.id}/organizations`);
            
            // Load groups for each organization
            const groupsByOrg = {};
            if (orgs && orgs.length > 0) {
                for (const org of orgs) {
                    try {
                        const userGroups = await apiCall(`/user-groups/user/${user.id}/org/${org.id}/groups`);
                        groupsByOrg[org.id] = userGroups;
                    } catch (error) {
                        groupsByOrg[org.id] = [];
                    }
                }
            }
            
            return { ...user, organizations: orgs, groupsByOrg: groupsByOrg };
        } catch (error) {
            return { ...user, organizations: [], groupsByOrg: {} };
        }
    }));
    
    container.innerHTML = usersWithOrgs.map(user => {
        const orgNames = user.organizations && user.organizations.length > 0 
            ? user.organizations.map(org => org.displayName || org.name).join(', ')
            : 'Not assigned to any organization';
            
        // Create groups display organized by organization
        let groupsDisplay = '';
        if (user.organizations && user.organizations.length > 0) {
            const groupsByOrgList = user.organizations.map(org => {
                const orgGroups = user.groupsByOrg[org.id] || [];
                const groupNames = orgGroups.length > 0 
                    ? orgGroups.map(group => group.name).join(', ')
                    : 'No groups assigned';
                return `<strong>${org.displayName || org.name}:</strong> ${groupNames}`;
            });
            groupsDisplay = groupsByOrgList.join('<br>');
        } else {
            groupsDisplay = 'Not assigned to any groups';
        }
            
        const orgButtons = user.organizations && user.organizations.length > 0 
            ? user.organizations.map(org => `
                <button class="btn btn-sm btn-warning" onclick="event.preventDefault(); removeUserFromOrgDirect('${user.id}', '${org.id}', '${org.displayName || org.name}'); return false;">
                    <i class="fas fa-user-minus"></i> Remove from ${org.displayName || org.name}
                </button>
            `).join('')
            : '';
            

            
        return `
            <div class="data-card">
                <div class="data-card-header">
                    <div class="data-card-title">${user.firstName} ${user.lastName}</div>
                    <div class="data-card-actions">
                        <button class="btn btn-secondary" onclick="editUser('${user.id}')">
                            <i class="fas fa-edit"></i> Edit
                        </button>
                        <button class="btn btn-danger" onclick="deleteUser('${user.id}')">
                            <i class="fas fa-trash"></i> Delete
                        </button>
                    </div>
                </div>
                <div class="data-card-content">
                    <div class="data-item">
                        <span class="data-label">Username:</span>
                        <span class="data-value">${user.username}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">ID:</span>
                        <span class="data-value">${user.id}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Email:</span>
                        <span class="data-value">${user.email}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">First Name:</span>
                        <span class="data-value">${user.firstName}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Last Name:</span>
                        <span class="data-value">${user.lastName}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Portal Admin Status:</span>
                        <span class="data-value">
                            ${user.superAdmin ? 'Super Admin' : user.admin ? 'Admin' : 'N/A'}
                        </span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Organizations:</span>
                        <span class="data-value">${orgNames}</span>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Groups:</span>
                        <div class="data-value">${groupsDisplay}</div>
                    </div>
                    <div class="data-item">
                        <span class="data-label">Organization Management:</span>
                        <div class="org-actions">
                            <button class="btn btn-sm btn-info" onclick="showUserOrgManagementModal('${user.id}', '${user.firstName} ${user.lastName}')">
                                <i class="fas fa-building"></i> Manage Organizations
                            </button>
                        </div>
                    </div>

                </div>
            </div>
        `;
    }).join('');
}

function displayUsers(userList) {
    const container = document.getElementById('usersList');
    
    if (!userList || userList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-users"></i>
                <h3>No Users Found</h3>
                <p>Create your first user to get started.</p>
            </div>
        `;
        return;
    }
    
    container.innerHTML = userList.map(user => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${user.firstName} ${user.lastName}</div>
                <div class="data-card-actions">
                    <button class="btn btn-success" onclick="activateUser('${user.id}')">
                        <i class="fas fa-check"></i> Activate
                    </button>
                    <button class="btn btn-warning" onclick="deactivateUser('${user.id}')">
                        <i class="fas fa-pause"></i> Deactivate
                    </button>
                    <button class="btn btn-secondary" onclick="editUser('${user.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteUser('${user.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Username:</span>
                    <span class="data-value">${user.username}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${user.id}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Email:</span>
                    <span class="data-value">${user.email}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">First Name:</span>
                    <span class="data-value">${user.firstName}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Last Name:</span>
                    <span class="data-value">${user.lastName}</span>
                </div>
            </div>
        </div>
    `).join('');
}

function showCreateUserModal() {
    document.getElementById('userModalTitle').textContent = 'Create User';
    // Reset form fields
    document.getElementById('userUsername').value = '';
    document.getElementById('userEmail').value = '';
    document.getElementById('userFirstName').value = '';
    document.getElementById('userLastName').value = '';
    showModal('userModal');
}

async function saveUser() {
    const username = document.getElementById('userUsername').value;
    const email = document.getElementById('userEmail').value;
    const firstName = document.getElementById('userFirstName').value;
    const lastName = document.getElementById('userLastName').value;
    
    if (!username || !email || !firstName || !lastName) {
        showToast('All fields are required', 'error');
        return;
    }
    
    const userData = {
        username: username,
        email: email,
        firstName: firstName,
        lastName: lastName
    };
    
    try {
        if (currentEditingId) {
            await apiCall(`/users/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(userData)
            });
            showToast('User updated successfully', 'success');
        } else {
            await apiCall('/users', {
                method: 'POST',
                body: JSON.stringify(userData)
            });
            showToast('User created successfully', 'success');
        }
        
        closeModal('userModal');
        loadAllUsers();
    } catch (error) {
        showToast('Failed to save user', 'error');
    }
}

async function editUser(id) {
    const user = users.find(u => u.id === id);
    if (!user) return;
    
    currentEditingId = id;
    document.getElementById('userModalTitle').textContent = 'Edit User';
    document.getElementById('userUsername').value = user.username;
    document.getElementById('userEmail').value = user.email;
    document.getElementById('userFirstName').value = user.firstName;
    document.getElementById('userLastName').value = user.lastName;
    showModal('userModal');
}

async function deleteUser(id) {
    if (!confirm('Are you sure you want to delete this user?')) return;
    
    try {
        await apiCall(`/users/${id}`, { method: 'DELETE' });
        showToast('User deleted successfully', 'success');
        loadAllUsers();
    } catch (error) {
        showToast('Failed to delete user', 'error');
    }
}



function searchUsers() {
    const searchTerm = document.getElementById('userSearch').value.toLowerCase();
    
    if (!searchTerm) {
        // If no search term, reload all users
        loadAllUsers();
        return;
    }
    
    // Filter the current users
    const filtered = users.filter(user => 
        user.username.toLowerCase().includes(searchTerm) ||
        user.email.toLowerCase().includes(searchTerm) ||
        user.firstName.toLowerCase().includes(searchTerm) ||
        user.lastName.toLowerCase().includes(searchTerm)
    );
    displayUsersWithOrganizations(filtered);
}

// User-Organization Management Functions
async function showAddUserToOrgModal() {
    try {
        // Load users and organizations for the dropdowns
        const [usersData, orgsData] = await Promise.all([
            apiCall('/users'),
            apiCall('/organisations')
        ]);
        
        const userSelect = document.getElementById('addUserToOrgUserId');
        const orgSelect = document.getElementById('addUserToOrgOrgId');
        
        // Populate user dropdown
        userSelect.innerHTML = '<option value="">Select User</option>';
        usersData.forEach(user => {
            userSelect.innerHTML += `<option value="${user.id}">${user.firstName} ${user.lastName} (${user.username})</option>`;
        });
        
        // Populate organization dropdown
        orgSelect.innerHTML = '<option value="">Select Organization</option>';
        orgsData.forEach(org => {
            orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
        });
        
        showModal('addUserToOrgModal');
    } catch (error) {
        showToast('Failed to load data for modal', 'error');
    }
}

async function showRemoveUserFromOrgModal() {
    try {
        // Load users and organizations for the dropdowns
        const [usersData, orgsData] = await Promise.all([
            apiCall('/users'),
            apiCall('/organisations')
        ]);
        
        const userSelect = document.getElementById('removeUserFromOrgUserId');
        const orgSelect = document.getElementById('removeUserFromOrgOrgId');
        
        // Populate user dropdown
        userSelect.innerHTML = '<option value="">Select User</option>';
        usersData.forEach(user => {
            userSelect.innerHTML += `<option value="${user.id}">${user.firstName} ${user.lastName} (${user.username})</option>`;
        });
        
        // Populate organization dropdown
        orgSelect.innerHTML = '<option value="">Select Organization</option>';
        orgsData.forEach(org => {
            orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
        });
        
        showModal('removeUserFromOrgModal');
    } catch (error) {
        showToast('Failed to load data for modal', 'error');
    }
}

async function addUserToOrganization() {
    const userId = document.getElementById('addUserToOrgUserId').value;
    const orgId = document.getElementById('addUserToOrgOrgId').value;
    const invitedBy = document.getElementById('addUserToOrgInvitedBy').value;
    
    if (!userId || !orgId || !invitedBy) {
        showToast('Please fill in all fields', 'warning');
        return;
    }
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            orgId: orgId,
            invitedBy: invitedBy
        });
        
        await apiCall(`/v1/org-users/add?${params}`, { method: 'POST' });
        showToast('User added to organization successfully', 'success');
        closeModal('addUserToOrgModal');
        
        // Clear form
        document.getElementById('addUserToOrgForm').reset();
        
        // Refresh user list to show updated organization associations
        loadAllUsers();
    } catch (error) {
        showToast('Failed to add user to organization', 'error');
    }
}

async function removeUserFromOrganization() {
    const userId = document.getElementById('removeUserFromOrgUserId').value;
    const orgId = document.getElementById('removeUserFromOrgOrgId').value;
    
    if (!userId || !orgId) {
        showToast('Please select both user and organization', 'warning');
        return;
    }
    
    if (!confirm('Are you sure you want to remove this user from the organization?')) {
        return;
    }
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            orgId: orgId
        });
        
        await apiCall(`/v1/org-users/remove?${params}`, { method: 'DELETE' });
        showToast('User removed from organization successfully', 'success');
        closeModal('removeUserFromOrgModal');
        
        // Clear form
        document.getElementById('removeUserFromOrgForm').reset();
        
        // Refresh user list to show updated organization associations
        loadAllUsers();
    } catch (error) {
        showToast('Failed to remove user from organization', 'error');
    }
}

async function addUserToOrgDirect(userId, userName) {
    try {
        // Load organizations for the dropdown
        const orgsData = await apiCall('/organisations');
        
        // Create a simple prompt for organization selection
        const orgOptions = orgsData.map(org => `${org.id}:${org.displayName || org.name}`).join('\n');
        const orgId = prompt(`Select organization ID for ${userName}:\n\n${orgOptions}`);
        
        if (!orgId) return;
        
        const invitedBy = prompt('Enter your username (who is inviting):');
        if (!invitedBy) return;
        
        const params = new URLSearchParams({
            userId: userId,
            orgId: orgId,
            invitedBy: invitedBy
        });
        
        await apiCall(`/v1/org-users/add?${params}`, { method: 'POST' });
        showToast('User added to organization successfully', 'success');
        
        // Refresh user list
        loadAllUsers();
    } catch (error) {
        showToast('Failed to add user to organization', 'error');
    }
}

async function removeUserFromOrgDirect(userId, orgId, orgName) {
    if (!confirm(`Are you sure you want to remove this user from ${orgName}?`)) {
        return false; // Prevent any default behavior
    }
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            orgId: orgId
        });
        
        const response = await apiCall(`/v1/org-users/remove?${params}`, { method: 'DELETE' });
        
        showToast('User removed from organization successfully', 'success');
        
        // Check if we're in the organization management modal
        const modal = document.getElementById('userOrgManagementModal');
        const userNameElement = document.getElementById('userOrgManagementUserId');
        
        if (modal && modal.style.display === 'block' && userNameElement && userNameElement.value) {
            // Modal is open, refresh just the current organizations display
            try {
                const userName = userNameElement.value.split(' (')[0];
                
                // Reload user's current organizations
                const userOrgs = await apiCall(`/users/${userId}/organizations`);
                const allOrgs = await apiCall('/organisations');
                
                // Update current organizations display
                const currentOrgsDiv = document.getElementById('userOrgManagementCurrentOrgs');
                if (userOrgs && userOrgs.length > 0) {
                    currentOrgsDiv.innerHTML = userOrgs.map(org => `
                        <div class="group-item">
                            <span>${org.displayName || org.name}</span>
                            <button class="btn btn-sm btn-danger" onclick="removeUserFromOrgDirect('${userId}', '${org.id}', '${org.displayName || org.name}')">
                                <i class="fas fa-times"></i> Remove
                            </button>
                        </div>
                    `).join('');
                } else {
                    currentOrgsDiv.innerHTML = '<span class="text-muted">No organizations assigned</span>';
                }
                
                // Update available organizations dropdown
                const assignedOrgIds = userOrgs.map(org => org.id);
                const availableOrgsFiltered = allOrgs.filter(org => !assignedOrgIds.includes(org.id));
                
                const orgSelect = document.getElementById('userOrgManagementAddOrg');
                orgSelect.innerHTML = '<option value="">Select Organization to Add</option>';
                availableOrgsFiltered.forEach(org => {
                    orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
                });
                
            } catch (modalError) {
                console.error('Error refreshing modal:', modalError);
                showToast('Operation completed, but failed to refresh display', 'warning');
            }
        } else {
            // Modal is not open, refresh user list only if we're on the users page
            const currentSection = document.querySelector('.content-section.active');
            if (currentSection && currentSection.id === 'users') {
                loadAllUsers();
            }
        }
        
        return false; // Prevent any default behavior
    } catch (error) {
        console.error('Error removing user from organization:', error);
        showToast('Failed to remove user from organization: ' + (error.message || 'Unknown error'), 'error');
        return false; // Prevent any default behavior
    }
}

// User-specific Organization and Group Management
async function showUserOrgManagementModal(userId, userName) {
    try {
        // Load user's current organizations and all available organizations
        const [userOrgs, allOrgs] = await Promise.all([
            apiCall(`/users/${userId}/organizations`),
            apiCall('/organisations')
        ]);
        
        // Set user (readonly)
        document.getElementById('userOrgManagementUserId').value = `${userName} (${userId})`;
        
        // Display current organizations
        const currentOrgsDiv = document.getElementById('userOrgManagementCurrentOrgs');
        if (userOrgs && userOrgs.length > 0) {
            currentOrgsDiv.innerHTML = userOrgs.map(org => `
                <div class="group-item">
                    <span>${org.displayName || org.name}</span>
                    <button class="btn btn-sm btn-danger" onclick="event.preventDefault(); removeUserFromOrgDirect('${userId}', '${org.id}', '${org.displayName || org.name}'); return false;">
                        <i class="fas fa-times"></i> Remove
                    </button>
                </div>
            `).join('');
        } else {
            currentOrgsDiv.innerHTML = '<span class="text-muted">No organizations assigned</span>';
        }
        
        // Populate available organizations dropdown (excluding already assigned ones)
        const assignedOrgIds = userOrgs.map(org => org.id);
        const availableOrgsFiltered = allOrgs.filter(org => !assignedOrgIds.includes(org.id));
        
        const orgSelect = document.getElementById('userOrgManagementAddOrg');
        orgSelect.innerHTML = '<option value="">Select Organization to Add</option>';
        availableOrgsFiltered.forEach(org => {
            orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
        });
        
        showModal('userOrgManagementModal');
    } catch (error) {
        showToast('Failed to load organization data', 'error');
    }
}

async function addUserToOrganizationFromModal() {
    const userId = document.getElementById('userOrgManagementUserId').value.match(/\(([^)]+)\)/)?.[1]; // Extract userId from display text
    const orgId = document.getElementById('userOrgManagementAddOrg').value;
    const invitedBy = document.getElementById('userOrgManagementInvitedBy').value;
    
    if (!userId || !orgId || !invitedBy) {
        showToast('Please fill in all fields', 'warning');
        return;
    }
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            orgId: orgId,
            invitedBy: invitedBy
        });
        
        await apiCall(`/v1/org-users/add?${params}`, { method: 'POST' });
        showToast('User added to organization successfully', 'success');
        
        // Refresh just the current organizations display without full modal reload
        try {
            // Reload user's current organizations
            const userOrgs = await apiCall(`/users/${userId}/organizations`);
            const allOrgs = await apiCall('/organisations');
            
            // Update current organizations display
            const currentOrgsDiv = document.getElementById('userOrgManagementCurrentOrgs');
            if (userOrgs && userOrgs.length > 0) {
                currentOrgsDiv.innerHTML = userOrgs.map(org => `
                    <div class="group-item">
                        <span>${org.displayName || org.name}</span>
                        <button class="btn btn-sm btn-danger" onclick="event.preventDefault(); removeUserFromOrgDirect('${userId}', '${org.id}', '${org.displayName || org.name}'); return false;">
                            <i class="fas fa-times"></i> Remove
                        </button>
                    </div>
                `).join('');
            } else {
                currentOrgsDiv.innerHTML = '<span class="text-muted">No organizations assigned</span>';
            }
            
            // Update available organizations dropdown
            const assignedOrgIds = userOrgs.map(org => org.id);
            const availableOrgsFiltered = allOrgs.filter(org => !assignedOrgIds.includes(org.id));
            
            const orgSelect = document.getElementById('userOrgManagementAddOrg');
            orgSelect.innerHTML = '<option value="">Select Organization to Add</option>';
            availableOrgsFiltered.forEach(org => {
                orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
            });
            
            // Clear the form fields
            document.getElementById('userOrgManagementInvitedBy').value = '';
            
        } catch (refreshError) {
            console.error('Error refreshing modal after add:', refreshError);
            showToast('Organization added successfully, but failed to refresh display', 'warning');
        }
    } catch (error) {
        showToast('Failed to add user to organization', 'error');
    }
}

async function showUserGroupManagementModal(userId, orgId, orgName) {
    try {
        // Load user's current groups in this organization
        const [userGroups, availableGroups] = await Promise.all([
            apiCall(`/user-groups/user/${userId}/org/${orgId}/groups`),
            apiCall(`/groups/org/${orgId}`)
        ]);
        
        // Set user and organization (readonly)
        document.getElementById('userGroupManagementUserId').value = userId;
        document.getElementById('userGroupManagementOrgId').value = `${orgName} (${orgId})`;
        
        // Display current groups
        const currentGroupsDiv = document.getElementById('userGroupManagementCurrentGroups');
        if (userGroups && userGroups.length > 0) {
            currentGroupsDiv.innerHTML = userGroups.map(group => `
                <div class="group-item">
                    <span>${group.name}</span>
                    <button class="btn btn-sm btn-danger" onclick="removeUserFromGroupDirect('${userId}', '${group.id}', 'User', '${group.name}')">
                        <i class="fas fa-times"></i> Remove
                    </button>
                </div>
            `).join('');
        } else {
            currentGroupsDiv.innerHTML = '<span class="text-muted">No groups assigned</span>';
        }
        
        // Populate available groups dropdown (excluding already assigned ones)
        const assignedGroupIds = userGroups.map(g => g.id);
        const availableGroupsFiltered = availableGroups.filter(group => !assignedGroupIds.includes(group.id));
        
        const groupSelect = document.getElementById('userGroupManagementAddGroup');
        groupSelect.innerHTML = '<option value="">Select Group to Add</option>';
        availableGroupsFiltered.forEach(group => {
            groupSelect.innerHTML += `<option value="${group.id}">${group.name} - ${group.description || 'No description'}</option>`;
        });
        
        showModal('userGroupManagementModal');
    } catch (error) {
        showToast('Failed to load group data', 'error');
    }
}

async function addUserToGroupFromModal() {
    const userId = document.getElementById('userGroupManagementUserId').value;
    const orgId = document.getElementById('userGroupManagementOrgId').value.match(/\(([^)]+)\)/)?.[1]; // Extract orgId from display text
    const groupId = document.getElementById('userGroupManagementAddGroup').value;
    const assignedBy = document.getElementById('userGroupManagementAssignedBy').value;
    
    if (!userId || !orgId || !groupId || !assignedBy) {
        showToast('Please fill in all fields', 'warning');
        return;
    }
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            groupId: groupId,
            orgId: orgId,
            assignedBy: assignedBy
        });
        
        await apiCall(`/user-groups/assign?${params}`, { method: 'POST' });
        showToast('User added to group successfully', 'success');
        
        // Refresh the modal if it's open, otherwise refresh user list
        const modal = document.getElementById('userGroupManagementModal');
        if (modal.style.display === 'block') {
            // Modal is open, refresh it
            const orgId = document.getElementById('userGroupManagementOrgId').value.match(/\(([^)]+)\)/)?.[1];
            const orgName = document.getElementById('userGroupManagementOrgId').value.split(' (')[0];
            await showUserGroupManagementModal(userId, orgId, orgName);
        } else {
            // Modal is closed, refresh user list
            loadAllUsers();
        }
    } catch (error) {
        showToast('Failed to add user to group: ' + (error.message || 'Unknown error'), 'error');
    }
}

async function removeUserFromGroupDirect(userId, groupId, userName, groupName) {
    console.log('removeUserFromGroupDirect called with:', { userId, groupId, userName, groupName });
    
    if (!confirm(`Are you sure you want to remove ${userName} from ${groupName}?`)) {
        console.log('User cancelled the removal');
        return;
    }
    
    console.log('User confirmed removal, proceeding...');
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            groupId: groupId
        });
        
        console.log('Making API call to remove user from group...');
        await apiCall(`/user-groups/unassign?${params}`, { method: 'DELETE' });
        console.log('API call successful');
        showToast('User removed from group successfully', 'success');
        
        // Simple approach: just remove the user element from the DOM if modal is open
        const groupUserModal = document.getElementById('groupUserManagementModal');
        if (groupUserModal && groupUserModal.style.display === 'block') {
            console.log('Modal is open, removing user element from DOM');
            
            // Find and remove the user element from the current users list
            const currentUsersDiv = document.getElementById('groupUserManagementCurrentUsers');
            const userElements = currentUsersDiv.querySelectorAll('.group-item');
            
            for (const userElement of userElements) {
                const spanElement = userElement.querySelector('span');
                if (spanElement && spanElement.textContent.includes(userName)) {
                    console.log('Found user element, removing it');
                    userElement.remove();
                    break;
                }
            }
            
            // If no users left, show "No users assigned" message
            const remainingUsers = currentUsersDiv.querySelectorAll('.group-item');
            if (remainingUsers.length === 0) {
                currentUsersDiv.innerHTML = '<span class="text-muted">No users assigned</span>';
            }
            
            console.log('User element removed from DOM');
        } else {
            console.log('Modal is not open, no DOM update needed');
        }
        
    } catch (error) {
        console.error('Error removing user from group:', error);
        showToast('Failed to remove user from group', 'error');
    }
}

// Group User Management Functions
async function showGroupUserManagementModal(groupId, groupName, orgName) {
    console.log('showGroupUserManagementModal called with:', { groupId, groupName, orgName });
    try {
        // Load group details first to get orgId
        console.log('Loading group details...');
        const groupDetails = await apiCall(`/groups/${groupId}`);
        const orgId = groupDetails.orgId;
        console.log('Group details loaded, orgId:', orgId);
        
        // Load users in this group and users in the organization
        const [groupUsers, orgUsers] = await Promise.all([
            apiCall(`/user-groups/group/${groupId}/users`),
            apiCall(`/users/org/${orgId}`)
        ]);
        
        // Set group and organization (readonly)
        document.getElementById('groupUserManagementGroupId').value = groupId;
        document.getElementById('groupUserManagementGroupName').value = `${groupName} (${orgName})`;
        document.getElementById('groupUserManagementOrgId').value = orgId;
        
        // Display current users
        const currentUsersDiv = document.getElementById('groupUserManagementCurrentUsers');
        if (groupUsers && groupUsers.length > 0) {
            currentUsersDiv.innerHTML = groupUsers.map(user => `
                <div class="group-item">
                    <span>${user.firstName} ${user.lastName} (${user.username})</span>
                    <button class="btn btn-sm btn-danger" onclick="removeUserFromGroupDirect('${user.id}', '${groupId}', '${user.firstName} ${user.lastName}', '${groupName}')">
                        <i class="fas fa-times"></i> Remove
                    </button>
                </div>
            `).join('');
        } else {
            currentUsersDiv.innerHTML = '<span class="text-muted">No users assigned</span>';
        }
        
        // Populate available users dropdown (only users in the organization, excluding already assigned ones)
        const assignedUserIds = groupUsers.map(u => u.id);
        const availableUsersFiltered = orgUsers.filter(user => !assignedUserIds.includes(user.id));
        
        const userSelect = document.getElementById('groupUserManagementAddUser');
        userSelect.innerHTML = '<option value="">Select User to Add</option>';
        availableUsersFiltered.forEach(user => {
            userSelect.innerHTML += `<option value="${user.id}">${user.firstName} ${user.lastName} (${user.username})</option>`;
        });
        
        console.log('About to show modal...');
        showModal('groupUserManagementModal');
        console.log('Modal shown successfully');
    } catch (error) {
        console.error('Error in showGroupUserManagementModal:', error);
        showToast('Failed to load group user data', 'error');
    }
}

async function addUserToGroupFromGroupModal() {
    const groupId = document.getElementById('groupUserManagementGroupId').value;
    const userId = document.getElementById('groupUserManagementAddUser').value;
    const orgId = document.getElementById('groupUserManagementOrgId').value;
    const assignedBy = document.getElementById('groupUserManagementAssignedBy').value;
    
    if (!groupId || !userId || !orgId || !assignedBy) {
        showToast('Please fill in all fields', 'warning');
        return;
    }
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            groupId: groupId,
            orgId: orgId,
            assignedBy: assignedBy
        });
        
        await apiCall(`/user-groups/assign?${params}`, { method: 'POST' });
        showToast('User added to group successfully', 'success');
        
        // Clear form fields
        document.getElementById('groupUserManagementAddUser').value = '';
        document.getElementById('groupUserManagementAssignedBy').value = '';
        
        // Refresh the modal
        const groupName = document.getElementById('groupUserManagementGroupName').value.split(' (')[0];
        const orgName = document.getElementById('groupUserManagementGroupName').value.match(/\(([^)]+)\)/)?.[1];
        await showGroupUserManagementModal(groupId, groupName, orgName);
    } catch (error) {
        showToast('Failed to add user to group: ' + (error.message || 'Unknown error'), 'error');
    }
}

// Group Resource Management Functions
async function showGroupResourceManagementModal(groupId, groupName) {
    try {
        // Load current group details and available resource sets
        const [groupDetails, resourceSets] = await Promise.all([
            apiCall(`/groups/${groupId}`),
            apiCall('/v1/resource-sets')
        ]);
        
        // Set group (readonly)
        document.getElementById('groupResourceManagementGroupId').value = groupId;
        document.getElementById('groupResourceManagementGroupName').value = groupName;
        
        // Display current resource accesses
        const currentResourcesDiv = document.getElementById('groupResourceManagementCurrentResources');
        if (groupDetails.resourceAccesses && groupDetails.resourceAccesses.length > 0) {
            currentResourcesDiv.innerHTML = groupDetails.resourceAccesses.map(access => `
                <div class="group-item">
                    <span>Resource Set: ${access.resourceSetId} - ${access.permissionLevel}</span>
                    <button class="btn btn-sm btn-danger" onclick="removeResourceAccessFromGroup('${groupId}', '${access.resourceSetId}')">
                        <i class="fas fa-times"></i> Remove
                    </button>
                </div>
            `).join('');
        } else {
            currentResourcesDiv.innerHTML = '<span class="text-muted">No resource accesses assigned</span>';
        }
        
        // Populate resource sets dropdown (excluding already assigned ones)
        const assignedResourceIds = (groupDetails.resourceAccesses || []).map(access => access.resourceSetId);
        const availableResourcesFiltered = resourceSets.filter(resource => !assignedResourceIds.includes(resource.id));
        
        const resourceSelect = document.getElementById('groupResourceManagementAddResource');
        resourceSelect.innerHTML = '<option value="">Select Resource Set</option>';
        availableResourcesFiltered.forEach(resource => {
            resourceSelect.innerHTML += `<option value="${resource.id}">${resource.name || resource.id}</option>`;
        });
        
        showModal('groupResourceManagementModal');
    } catch (error) {
        showToast('Failed to load group resource data', 'error');
    }
}

async function addResourceAccessToGroup() {
    const groupId = document.getElementById('groupResourceManagementGroupId').value;
    const resourceSetId = document.getElementById('groupResourceManagementAddResource').value;
    const permissionLevel = document.getElementById('groupResourceManagementPermissionLevel').value;
    
    if (!groupId || !resourceSetId || !permissionLevel) {
        showToast('Please fill in all fields', 'warning');
        return;
    }
    
    try {
        // Get current group details
        const groupDetails = await apiCall(`/groups/${groupId}`);
        
        // Add new resource access
        const newResourceAccess = {
            resourceSetId: resourceSetId,
            permissionLevel: permissionLevel
        };
        
        const updatedResourceAccesses = [...(groupDetails.resourceAccesses || []), newResourceAccess];
        
        // Update group with new resource accesses
        await apiCall(`/groups/${groupId}`, {
            method: 'PUT',
            body: JSON.stringify({
                ...groupDetails,
                resourceAccesses: updatedResourceAccesses
            })
        });
        
        showToast('Resource access added to group successfully', 'success');
        
        // Clear form fields
        document.getElementById('groupResourceManagementAddResource').value = '';
        document.getElementById('groupResourceManagementPermissionLevel').value = '';
        
        // Refresh the modal
        await showGroupResourceManagementModal(groupId, document.getElementById('groupResourceManagementGroupName').value);
    } catch (error) {
        showToast('Failed to add resource access to group: ' + (error.message || 'Unknown error'), 'error');
    }
}

async function removeResourceAccessFromGroup(groupId, resourceSetId) {
    if (!confirm('Are you sure you want to remove this resource access from the group?')) {
        return;
    }
    
    try {
        // Get current group details
        const groupDetails = await apiCall(`/groups/${groupId}`);
        
        // Remove the specific resource access
        const updatedResourceAccesses = (groupDetails.resourceAccesses || []).filter(
            access => access.resourceSetId !== resourceSetId
        );

// Tab switching functions
function switchTab(tabId) {
    // Hide all tab contents
    document.querySelectorAll('.tab-content').forEach(content => {
        content.classList.remove('active');
    });
    
    // Remove active class from all tab buttons
    document.querySelectorAll('.tab-button').forEach(button => {
        button.classList.remove('active');
    });
    
    // Show selected tab content
    document.getElementById(tabId).classList.add('active');
    
    // Add active class to clicked button
    const clickedButton = event.target;
    if (clickedButton) {
        clickedButton.classList.add('active');
    }
}

function switchManageTab(tabId) {
    // Hide all tab contents
    document.querySelectorAll('.tab-content').forEach(content => {
        content.classList.remove('active');
    });
    
    // Remove active class from all tab buttons
    document.querySelectorAll('.tab-button').forEach(button => {
        button.classList.remove('active');
    });
    
    // Show selected tab content
    document.getElementById(tabId).classList.add('active');
    
    // Add active class to clicked button
    const clickedButton = event.target;
    if (clickedButton) {
        clickedButton.classList.add('active');
    }
}



// Test function to check if functions are being defined
window.testFunction = function() {
    alert('Test function is available!');
};

// Debug: Check if functions are being defined
console.log('Defining functions in global scope...');

// This function is now defined in the global scope at the beginning of the file

// This function is now defined in the global scope at the beginning of the file

// This function is now defined in the global scope at the beginning of the file

// This function is now defined in the global scope at the beginning of the file

// These functions are now defined in the global scope at the beginning of the file

function selectAllContentsForGroup() {
    currentGroupResourceSelections.contents.useAll = true;
    currentGroupResourceSelections.contents.ids.clear();
    showToast('All contents from organization will be linked to this group', 'info');
}

// saveGroupResourceManagement function (duplicate removed - defined at top of file)

// findOrCreateAllResourceSet function (duplicate removed - defined at top of file)

// Helper functions for group resource management (duplicates removed - defined at top of file)

// findOrCreateSelectedResourceSet function (duplicate removed - defined at top of file)
        
        // Update group with updated resource accesses
        await apiCall(`/groups/${groupId}`, {
            method: 'PUT',
            body: JSON.stringify({
                ...groupDetails,
                resourceAccesses: updatedResourceAccesses
            })
        });
        
        showToast('Resource access removed from group successfully', 'success');
        
        // Refresh the modal
        await showGroupResourceManagementModal(groupId, document.getElementById('groupResourceManagementGroupName').value);
    } catch (error) {
        showToast('Failed to remove resource access from group', 'error');
    }
}

// User-Group Management Functions
async function showAddUserToGroupModal(userId, orgId, orgName) {
    try {
        // Load groups for the specific organization
        const groupsData = await apiCall(`/groups/org/${orgId}`);
        
        const groupSelect = document.getElementById('addUserToGroupGroupId');
        
        // Populate group dropdown
        groupSelect.innerHTML = '<option value="">Select Group</option>';
        groupsData.forEach(group => {
            groupSelect.innerHTML += `<option value="${group.id}">${group.name} - ${group.description || 'No description'}</option>`;
        });
        
        // Set user and organization (readonly)
        document.getElementById('addUserToGroupUserId').value = userId;
        document.getElementById('addUserToGroupOrgId').value = `${orgName} (${orgId})`;
        
        showModal('addUserToGroupModal');
    } catch (error) {
        showToast('Failed to load groups for organization', 'error');
    }
}

async function addUserToGroup() {
    const userId = document.getElementById('addUserToGroupUserId').value;
    const orgIdField = document.getElementById('addUserToGroupOrgId');
    const groupId = document.getElementById('addUserToGroupGroupId').value;
    const assignedBy = document.getElementById('addUserToGroupAssignedBy').value;
    
    // Handle both readonly (org-specific) and dropdown (global) orgId fields
    let orgId;
    if (orgIdField.readOnly) {
        // Extract orgId from display text like "Org Name (orgId)"
        orgId = orgIdField.value.match(/\(([^)]+)\)/)?.[1];
    } else {
        // Direct value from dropdown
        orgId = orgIdField.value;
    }
    
    if (!userId || !orgId || !groupId || !assignedBy) {
        showToast('Please fill in all fields', 'warning');
        return;
    }
    
    try {
        const params = new URLSearchParams({
            userId: userId,
            groupId: groupId,
            orgId: orgId,
            assignedBy: assignedBy
        });
        
        await apiCall(`/user-groups/assign?${params}`, { method: 'POST' });
        showToast('User added to group successfully', 'success');
        closeModal('addUserToGroupModal');
        
        // Clear form
        document.getElementById('addUserToGroupForm').reset();
        
        // Refresh user list to show updated group associations
        loadAllUsers();
    } catch (error) {
        showToast('Failed to add user to group: ' + (error.message || 'Unknown error'), 'error');
    }
}

async function showAddUserToGroupModalGlobal() {
    try {
        // Load users and organizations for the dropdowns
        const [usersData, orgsData] = await Promise.all([
            apiCall('/users'),
            apiCall('/organisations')
        ]);
        
        const userSelect = document.getElementById('addUserToGroupUserId');
        const orgSelect = document.getElementById('addUserToGroupOrgId');
        
        // Populate user dropdown
        userSelect.innerHTML = '<option value="">Select User</option>';
        usersData.forEach(user => {
            userSelect.innerHTML += `<option value="${user.id}">${user.firstName} ${user.lastName} (${user.username})</option>`;
        });
        
        // Populate organization dropdown
        orgSelect.innerHTML = '<option value="">Select Organization</option>';
        orgsData.forEach(org => {
            orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
        });
        
        // Make fields editable for global modal
        userSelect.readOnly = false;
        orgSelect.readOnly = false;
        
        // Add event listener for organization selection change
        orgSelect.onchange = async function() {
            const groupSelect = document.getElementById('addUserToGroupGroupId');
            groupSelect.innerHTML = '<option value="">Select Group</option>';
            
            if (this.value) {
                try {
                    const groupsData = await apiCall(`/groups/org/${this.value}`);
                    groupsData.forEach(group => {
                        groupSelect.innerHTML += `<option value="${group.id}">${group.name} - ${group.description || 'No description'}</option>`;
                    });
                } catch (error) {
                    showToast('Failed to load groups for organization', 'error');
                }
            }
        };
        
        showModal('addUserToGroupModal');
    } catch (error) {
        showToast('Failed to load data for modal', 'error');
    }
}

// Role Functions
async function loadRoles() {
    try {
        const data = await apiCall('/roles');
        roles = data;
        await displayRolesWithOrganizations(data);
    } catch (error) {
        showToast('Failed to load roles', 'error');
    }
}

async function loadRolesByOrg(orgId) {
    try {
        const data = await apiCall(`/roles/org/${orgId}`);
        roles = data;
        await displayRolesWithOrganizations(data);
    } catch (error) {
        showToast('Failed to load roles', 'error');
    }
}

async function displayRolesWithOrganizations(roleList) {
    const container = document.getElementById('rolesList');
    
    if (!roleList || roleList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-user-tag"></i>
                <h3>No Roles Found</h3>
                <p>Create your first role to get started.</p>
            </div>
        `;
        return;
    }
    
    // Load organizations for all roles
    const rolesWithOrgs = await Promise.all(roleList.map(async (role) => {
        if (role.orgId) {
            try {
                const org = await apiCall(`/organisations/${role.orgId}`);
                return { ...role, organization: org };
            } catch (error) {
                return { ...role, organization: null };
            }
        } else {
            return { ...role, organization: null };
        }
    }));
    
    container.innerHTML = rolesWithOrgs.map(role => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${role.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editRole('${role.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteRole('${role.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${role.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${role.id}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${role.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization:</span>
                    <span class="data-value">${role.organization ? (role.organization.displayName || role.organization.name) : 'No Organization'}</span>
                </div>
            </div>
        </div>
    `).join('');
}

function displayRoles(roleList) {
    const container = document.getElementById('rolesList');
    
    if (!roleList || roleList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-user-tag"></i>
                <h3>No Roles Found</h3>
                <p>Create your first role to get started.</p>
            </div>
        `;
        return;
    }
    
    container.innerHTML = roleList.map(role => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${role.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editRole('${role.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteRole('${role.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${role.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${role.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization ID:</span>
                    <span class="data-value">${role.orgId || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${role.id}</span>
                </div>
            </div>
        </div>
    `).join('');
}

function showCreateRoleModal() {
    document.getElementById('roleModalTitle').textContent = 'Create Role';
    showModal('roleModal');
}

async function saveRole() {
    const name = document.getElementById('roleName').value;
    const description = document.getElementById('roleDescription').value;
    const orgId = document.getElementById('roleOrgId').value;
    
    if (!name) {
        showToast('Role name is required', 'error');
        return;
    }
    
    const roleData = {
        name: name,
        description: description,
        orgId: orgId || null
    };
    
    try {
        if (currentEditingId) {
            await apiCall(`/roles/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(roleData)
            });
            showToast('Role updated successfully', 'success');
        } else {
            await apiCall('/roles', {
                method: 'POST',
                body: JSON.stringify(roleData)
            });
            showToast('Role created successfully', 'success');
        }
        
        closeModal('roleModal');
        loadRoles();
    } catch (error) {
        showToast('Failed to save role', 'error');
    }
}

async function editRole(id) {
    const role = roles.find(r => r.id === id);
    if (!role) return;
    
    currentEditingId = id;
    document.getElementById('roleModalTitle').textContent = 'Edit Role';
    document.getElementById('roleName').value = role.name;
    document.getElementById('roleDescription').value = role.description || '';
    document.getElementById('roleOrgId').value = role.orgId || '';
    showModal('roleModal');
}

async function deleteRole(id) {
    if (!confirm('Are you sure you want to delete this role?')) return;
    
    try {
        await apiCall(`/roles/${id}`, { method: 'DELETE' });
        showToast('Role deleted successfully', 'success');
        loadRoles();
    } catch (error) {
        showToast('Failed to delete role', 'error');
    }
}

// Group Functions
async function loadAllGroups() {
    try {
        const data = await apiCall('/groups');
        groups = data;
        await displayGroupsWithOrganizations(data);
    } catch (error) {
        showToast('Failed to load groups', 'error');
    }
}

async function loadGroupsByOrg(orgId) {
    try {
        const data = await apiCall(`/groups/org/${orgId}`);
        groups = data;
        await displayGroupsWithOrganizations(data);
    } catch (error) {
        showToast('Failed to load groups', 'error');
    }
}

async function displayGroupsWithOrganizations(groupList) {
    const container = document.getElementById('groupsList');
    
    // Debug logging to see what data we're receiving
    console.log('Groups data received:', groupList);
    groupList.forEach((group, index) => {
        console.log(`Group ${index + 1}:`, {
            name: group.name,
            id: group.id,
            defaultGroup: group.defaultGroup,
            type: typeof group.defaultGroup
        });
    });
    
    if (!groupList || groupList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-layer-group"></i>
                <h3>No Groups Found</h3>
                <p>Create your first group to get started.</p>
            </div>
        `;
        return;
    }
    
    // Load organizations and resource sets for all groups
    const groupsWithOrgs = await Promise.all(groupList.map(async (group) => {
        try {
            const [org, resourceSets] = await Promise.all([
                apiCall(`/organisations/${group.orgId}`),
                apiCall('/v1/resource-sets')
            ]);
            
            // Map resource access to include resource set names
            const resourceAccessesWithNames = group.resourceAccesses ? group.resourceAccesses.map(access => {
                const resourceSet = resourceSets.find(rs => rs.id === access.resourceSetId);
                return {
                    ...access,
                    resourceSetName: resourceSet ? resourceSet.name : access.resourceSetId
                };
            }) : [];
            
            return { 
                ...group, 
                organization: org,
                resourceAccesses: resourceAccessesWithNames
            };
        } catch (error) {
            return { ...group, organization: null, resourceAccesses: group.resourceAccesses || [] };
        }
    }));
    
    container.innerHTML = groupsWithOrgs.map(group => {
        console.log('Rendering group:', group.name, 'defaultGroup:', group.defaultGroup, 'type:', typeof group.defaultGroup, 'boolean check:', group.defaultGroup === true);
        return `
        <div class="data-card ${group.defaultGroup ? 'default-group' : ''}">
            <div class="data-card-header">
                <div class="data-card-title">
                    ${group.name}
                    ${group.defaultGroup ? '<span class="default-badge"><i class="fas fa-shield-alt"></i> Default</span>' : ''}
                </div>
                <div class="data-card-actions">
                    ${group.defaultGroup ? 
                        '<button class="btn btn-secondary" disabled title="Default groups cannot be edited"><i class="fas fa-edit"></i> Edit</button>' :
                        `<button class="btn btn-secondary" onclick="editGroup('${group.id}')"><i class="fas fa-edit"></i> Edit</button>`
                    }
                    ${group.defaultGroup ? 
                        '<button class="btn btn-danger" disabled title="Default groups cannot be deleted"><i class="fas fa-trash"></i> Delete</button>' :
                        `<button class="btn btn-danger" onclick="deleteGroup('${group.id}')"><i class="fas fa-trash"></i> Delete</button>`
                    }
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${group.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${group.id}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Type:</span>
                    <span class="data-value">
                        ${group.defaultGroup ? 
                            '<span class="default-type"><i class="fas fa-shield-alt"></i> Default Group</span>' : 
                            '<span class="custom-type"><i class="fas fa-user-plus"></i> Custom Group</span>'
                        }
                    </span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${group.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization:</span>
                    <span class="data-value">${group.organization ? (group.organization.displayName || group.organization.name) : 'Unknown Organization'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Resource Access:</span>
                    <div class="data-value">
                        ${group.resourceAccesses && group.resourceAccesses.length > 0 ? 
                            group.resourceAccesses.map(access => `
                                <div class="resource-access-item">
                                    <span class="resource-set">${access.resourceSetName || access.resourceSetId}</span>
                                    <span class="permission-level ${access.permissionLevel.toLowerCase()}">${access.permissionLevel}</span>
                                </div>
                            `).join('') : 
                            '<span class="text-muted">No resource access assigned</span>'
                        }
                    </div>
                </div>
                <div class="data-item">
                    <span class="data-label">Roles:</span>
                    <div class="data-value">
                        ${group.roles && group.roles.length > 0 ? 
                            group.roles.map(role => `
                                <div class="role-display-item">
                                    <span class="role-name">${role.name}</span>
                                    <span class="role-badge ${role.isCustomRole ? 'custom' : 'default'}">${role.isCustomRole ? 'Custom' : 'Default'}</span>
                                </div>
                            `).join('') : 
                            '<span class="text-muted">No roles assigned</span>'
                        }
                    </div>
                </div>
                <div class="data-item">
                    <span class="data-label">Management Options:</span>
                    <div class="org-actions">
                        <button class="btn btn-sm btn-info" onclick="showGroupUserManagementModal('${group.id}', '${group.name}', '${group.organization ? (group.organization.displayName || group.organization.name) : 'Unknown'}')">
                            <i class="fas fa-users"></i> User Management
                        </button>

                        ${(group.defaultGroup === true || group.defaultGroup === 'true') ? `
                            <button class="btn btn-sm btn-info" onclick="showViewResources('${group.id}', '${group.name}')">
                                <i class="fas fa-eye"></i> View Resources
                            </button>
                        ` : `
                            <button class="btn btn-sm btn-warning" onclick="showManageResources('${group.id}', '${group.name}')">
                                <i class="fas fa-cog"></i> Manage Resources
                            </button>
                            <button class="btn btn-sm btn-primary" onclick="showManageRoles('${group.id}', '${group.name}')">
                                <i class="fas fa-user-tag"></i> Manage Roles
                            </button>
                        `}
                    </div>
                </div>
            </div>
        </div>
        `;
    }).join('');
}

async function displayGroups(groupList) {
    const container = document.getElementById('groupsList');
    
    // Debug logging to see what data we're receiving
    console.log('Groups data received (displayGroups):', groupList);
    groupList.forEach((group, index) => {
        console.log(`Group ${index + 1}:`, {
            name: group.name,
            id: group.id,
            defaultGroup: group.defaultGroup,
            type: typeof group.defaultGroup
        });
    });
    
    if (!groupList || groupList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-layer-group"></i>
                <h3>No Groups Found</h3>
                <p>Create your first group to get started.</p>
            </div>
        `;
        return;
    }
    
    // Load resource sets for all groups
    const groupsWithResourceSets = await Promise.all(groupList.map(async (group) => {
        try {
            const resourceSets = await apiCall('/v1/resource-sets');
            
            // Map resource access to include resource set names
            const resourceAccessesWithNames = group.resourceAccesses ? group.resourceAccesses.map(access => {
                const resourceSet = resourceSets.find(rs => rs.id === access.resourceSetId);
                return {
                    ...access,
                    resourceSetName: resourceSet ? resourceSet.name : access.resourceSetId
                };
            }) : [];
            
            return { 
                ...group, 
                resourceAccesses: resourceAccessesWithNames
            };
        } catch (error) {
            return { ...group, resourceAccesses: group.resourceAccesses || [] };
        }
    }));
    
    container.innerHTML = groupsWithResourceSets.map(group => `
        <div class="data-card ${group.defaultGroup ? 'default-group' : ''}">
            <div class="data-card-header">
                <div class="data-card-title">
                    ${group.name}
                    ${group.defaultGroup ? '<span class="default-badge"><i class="fas fa-shield-alt"></i> Default</span>' : ''}
                </div>
                <div class="data-card-actions">
                    ${group.defaultGroup ? 
                        '<button class="btn btn-secondary" disabled title="Default groups cannot be edited"><i class="fas fa-edit"></i> Edit</button>' :
                        `<button class="btn btn-secondary" onclick="editGroup('${group.id}')"><i class="fas fa-edit"></i> Edit</button>`
                    }
                    ${group.defaultGroup ? 
                        '<button class="btn btn-danger" disabled title="Default groups cannot be deleted"><i class="fas fa-trash"></i> Delete</button>' :
                        `<button class="btn btn-danger" onclick="deleteGroup('${group.id}')"><i class="fas fa-trash"></i> Delete</button>`
                    }
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${group.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Type:</span>
                    <span class="data-value">
                        ${group.defaultGroup ? 
                            '<span class="default-type"><i class="fas fa-shield-alt"></i> Default Group</span>' : 
                            '<span class="custom-type"><i class="fas fa-user-plus"></i> Custom Group</span>'
                        }
                    </span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${group.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization ID:</span>
                    <span class="data-value">${group.orgId}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${group.id}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Resource Access:</span>
                    <div class="data-value">
                        ${group.resourceAccesses && group.resourceAccesses.length > 0 ? 
                            group.resourceAccesses.map(access => `
                                <div class="resource-access-item">
                                    <span class="resource-set">${access.resourceSetName || access.resourceSetId}</span>
                                    <span class="permission-level ${access.permissionLevel.toLowerCase()}">${access.permissionLevel}</span>
                                </div>
                            `).join('') : 
                            '<span class="text-muted">No resource access assigned</span>'
                        }
                    </div>
                </div>
                <div class="data-item">
                    <span class="data-label">Management Options:</span>
                    <div class="org-actions">
                        <button class="btn btn-sm btn-info" onclick="showGroupUserManagementModal('${group.id}', '${group.name}', 'Organization')">
                            <i class="fas fa-users"></i> User Management
                        </button>
                        ${(group.defaultGroup === true || group.defaultGroup === 'true') ? `
                            <button class="btn btn-sm btn-info" onclick="showViewResources('${group.id}', '${group.name}')">
                                <i class="fas fa-eye"></i> View Resources
                            </button>
                        ` : `
                            <button class="btn btn-sm btn-warning" onclick="showManageResources('${group.id}', '${group.name}')">
                                <i class="fas fa-cog"></i> Manage Resources
                            </button>
                        `}
                    </div>
                </div>
            </div>
        </div>
    `).join('');
}

function showCreateGroupModal() {
    currentEditingId = null;
    document.getElementById('groupModalTitle').textContent = 'Create Group';
    document.getElementById('groupName').value = '';
    document.getElementById('groupDescription').value = '';
    document.getElementById('groupOrgId').value = '';
    // Populate org dropdown
    populateOrganizationsDropdown('groupOrgId');
    // Reset any previous selection summary
    const summary = document.getElementById('groupResourceSelectionSummary');
    if (summary) { summary.style.display = 'none'; summary.textContent = ''; }
    showModal('groupModal');
}

async function saveGroup() {
    const name = document.getElementById('groupName').value;
    const description = document.getElementById('groupDescription').value;
    const orgId = document.getElementById('groupOrgId').value;
    
    if (!name || !orgId) {
        showToast('Name and Organization ID are required', 'error');
        return;
    }
    
    const groupData = {
        name: name,
        description: description,
        orgId: orgId,
        defaultGroup: false
    };
    
    try {
        if (currentEditingId) {
            await apiCall(`/groups/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(groupData)
            });
            showToast('Group updated successfully', 'success');
        } else {
            // Create the group first
            const created = await apiCall('/groups', {
                method: 'POST',
                body: JSON.stringify(groupData)
            });
            showToast('Group created successfully. You can now manage resources for this group.', 'success');
        }
        
        closeModal('groupModal');
        const orgId = document.getElementById('groupOrgSelect').value;
        if (orgId) {
            loadGroupsByOrg(orgId);
        } else {
            loadAllGroups();
        }
    } catch (error) {
        showToast('Failed to save group', 'error');
    }
}

// Helper: populate any org dropdown with all organizations
async function populateOrganizationsDropdown(selectId) {
    try {
        if (!organizations || organizations.length === 0) {
            organizations = await apiCall('/organisations');
        }
        const sel = document.getElementById(selectId);
        if (!sel) return;
        sel.innerHTML = '<option value="">Select Organization</option>' +
            organizations.map(o => `<option value="${o.id}">${o.displayName || o.name}</option>`).join('');
    } catch (e) {
        console.warn('Failed to populate org dropdown', e);
    }
}

// State for create-group resource selections
let tempGroupGatewaySelections = { ids: new Set(), permission: 'NONE' };
let tempGroupContentSelections = { ids: new Set(), permission: 'NONE' };

// State for group resource management
let currentGroupResourceSelections = { 
    gateways: { ids: new Set(), permission: 'NONE', useAll: false },
    contents: { ids: new Set(), permission: 'NONE', useAll: false }
};

// Legacy function - kept for backward compatibility but no longer used
function openGroupResourceSelection() {
    showToast('Resource selection is now done after group creation', 'info');
}

async function loadGatewaysForGroupModal(orgId) {
    try {
        const data = await apiCall(`/gateways/orgs?orgIds=${orgId}`);
        const container = document.getElementById('groupGatewayList');
        container.innerHTML = data.map(g => `
            <label class="checkbox-item">
                <input type="checkbox" value="${g.id}" ${tempGroupGatewaySelections.ids.has(g.id)?'checked':''} onchange="toggleGatewaySelection(this)"> ${g.name}
            </label>
        `).join('');
    } catch (e) {
        showToast('Failed to load gateways', 'error');
    }
}

async function loadContentsForGroupModal(orgId) {
    try {
        const data = await apiCall(`/contents/org/${orgId}`);
        const container = document.getElementById('groupContentList');
        container.innerHTML = data.map(c => `
            <label class="checkbox-item">
                <input type="checkbox" value="${c.id}" ${tempGroupContentSelections.ids.has(c.id)?'checked':''} onchange="toggleContentSelection(this)"> ${c.name}
            </label>
        `).join('');
    } catch (e) {
        showToast('Failed to load contents', 'error');
    }
}

function toggleGatewaySelection(cb) {
    if (cb.checked) tempGroupGatewaySelections.ids.add(cb.value); else tempGroupGatewaySelections.ids.delete(cb.value);
}
function toggleContentSelection(cb) {
    if (cb.checked) tempGroupContentSelections.ids.add(cb.value); else tempGroupContentSelections.ids.delete(cb.value);
}

function clearGroupResourceSelection() {
    tempGroupGatewaySelections = { ids: new Set(), permission: 'NONE' };
    tempGroupContentSelections = { ids: new Set(), permission: 'NONE' };
    document.getElementById('groupGatewayPermission').value = 'NONE';
    document.getElementById('groupContentPermission').value = 'NONE';
    document.getElementById('groupResourceSelectionSummary').style.display = 'none';
    document.getElementById('groupResourceSelectionSummary').textContent = '';
}

function confirmGroupResourceSelection() {
    tempGroupGatewaySelections.permission = document.getElementById('groupGatewayPermission').value;
    tempGroupContentSelections.permission = document.getElementById('groupContentPermission').value;
    const gwCount = tempGroupGatewaySelections.ids.size;
    const ctCount = tempGroupContentSelections.ids.size;
    const summary = document.getElementById('groupResourceSelectionSummary');
    summary.style.display = 'block';
    summary.textContent = `Gateways: ${gwCount} (${tempGroupGatewaySelections.permission}), Contents: ${ctCount} (${tempGroupContentSelections.permission})`;
    closeModal('groupResourceSelectModal');
}

// After group creation, create two SELECTED resource sets and attach access
async function attachSelectedResourcesToGroup(group) {
    const orgId = group.orgId;
    // Build and create resource sets if there are selections
    const tasks = [];
    if (tempGroupGatewaySelections.ids.size > 0 && tempGroupGatewaySelections.permission !== 'NONE') {
        tasks.push(createSelectedResourceSet(orgId, `GW-Set-${group.name}-${Date.now()}`, 'GATEWAY', Array.from(tempGroupGatewaySelections.ids))
            .then(rs => addResourceAccessToGroupInternal(group.id, rs.id, tempGroupGatewaySelections.permission)));
    }
    if (tempGroupContentSelections.ids.size > 0 && tempGroupContentSelections.permission !== 'NONE') {
        tasks.push(createSelectedResourceSet(orgId, `CT-Set-${group.name}-${Date.now()}`, 'DIGITAL_CONTENT', Array.from(tempGroupContentSelections.ids))
            .then(rs => addResourceAccessToGroupInternal(group.id, rs.id, tempGroupContentSelections.permission)));
    }
    await Promise.all(tasks);
    // Clear temp state after use
    clearGroupResourceSelection();
}

async function createSelectedResourceSet(orgId, name, resourceType, ids) {
    // 1) Create resource set with SELECTED
    const resourceSet = await apiCall('/v1/resource-sets', {
        method: 'POST',
        body: JSON.stringify({
            name: name,
            orgId: orgId,
            resourceSelectionType: 'SELECTED',
            resourceType: resourceType,
            resourceIds: ids
        })
    });
    return resourceSet;
}

async function addResourceAccessToGroupInternal(groupId, resourceSetId, permissionLevel) {
    // groupService expects GroupsEntity with resourceAccesses, but there is an endpoint to add? If not, update group.
    // Fetch group, append access, save.
    const group = await apiCall(`/groups/${groupId}`);
    const accesses = Array.isArray(group.resourceAccesses) ? group.resourceAccesses : [];
    accesses.push({ resourceSetId: resourceSetId, permissionLevel: permissionLevel });
    await apiCall(`/groups/${groupId}`, {
        method: 'PUT',
        body: JSON.stringify({
            name: group.name,
            orgId: group.orgId,
            defaultGroup: false,
            roles: group.roles || [],
            resourceAccesses: accesses
        })
    });
}

async function editGroup(id) {
    const group = groups.find(g => g.id === id);
    if (!group) return;
    
    // Check if this is a default group
    if (group.defaultGroup) {
        showToast('Default groups cannot be edited. Only users can be added/removed from default groups.', 'error');
        return;
    }
    
    currentEditingId = id;
    document.getElementById('groupModalTitle').textContent = 'Edit Group';
    document.getElementById('groupName').value = group.name;
    document.getElementById('groupDescription').value = group.description || '';
    document.getElementById('groupOrgId').value = group.orgId;
    document.getElementById('groupIsDefault').checked = group.defaultGroup || false;
    showModal('groupModal');
}

async function deleteGroup(id) {
    const group = groups.find(g => g.id === id);
    if (!group) return;
    
    // Check if this is a default group
    if (group.defaultGroup) {
        showToast('Default groups cannot be deleted. Only users can be added/removed from default groups.', 'error');
        return;
    }
    
    if (!confirm('Are you sure you want to delete this group?')) return;
    
    try {
        await apiCall(`/groups/${id}`, { method: 'DELETE' });
        showToast('Group deleted successfully', 'success');
        const orgId = document.getElementById('groupOrgSelect').value;
        if (orgId) {
            loadGroupsByOrg(orgId);
        } else {
            loadAllGroups();
        }
    } catch (error) {
        if (error.message && error.message.includes('Cannot delete default groups')) {
            showToast('Default groups cannot be deleted. Only users can be added/removed from default groups.', 'error');
        } else {
            showToast('Failed to delete group', 'error');
        }
    }
}

// Permission Functions
async function loadPermissions() {
    try {
        const data = await apiCall('/permissions');
        permissions = data;
        displayPermissions(data);
    } catch (error) {
        showToast('Failed to load permissions', 'error');
    }
}

function displayPermissions(permissionList) {
    const container = document.getElementById('permissionsList');
    
    if (!permissionList || permissionList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-key"></i>
                <h3>No Permissions Found</h3>
                <p>Create your first permission to get started.</p>
            </div>
        `;
        return;
    }
    
    container.innerHTML = permissionList.map(permission => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${permission.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editPermission('${permission.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deletePermission('${permission.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${permission.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${permission.description || 'N/A'}</span>
                </div>

                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${permission.id}</span>
                </div>
            </div>
        </div>
    `).join('');
}

function showCreatePermissionModal() {
    document.getElementById('permissionModalTitle').textContent = 'Create Permission';
    showModal('permissionModal');
}

async function savePermission() {
    const name = document.getElementById('permissionName').value;
    const description = document.getElementById('permissionDescription').value;
    
    if (!name) {
        showToast('Name is required', 'error');
        return;
    }
    
    const permissionData = {
        name: name,
        description: description
    };
    
    try {
        if (currentEditingId) {
            await apiCall(`/permissions/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(permissionData)
            });
            showToast('Permission updated successfully', 'success');
        } else {
            await apiCall('/permissions', {
                method: 'POST',
                body: JSON.stringify(permissionData)
            });
            showToast('Permission created successfully', 'success');
        }
        
        closeModal('permissionModal');
        loadPermissions();
    } catch (error) {
        showToast('Failed to save permission', 'error');
    }
}

async function editPermission(id) {
    const permission = permissions.find(p => p.id === id);
    if (!permission) return;
    
    currentEditingId = id;
    document.getElementById('permissionModalTitle').textContent = 'Edit Permission';
    document.getElementById('permissionName').value = permission.name;
    document.getElementById('permissionDescription').value = permission.description || '';
    showModal('permissionModal');
}

async function deletePermission(id) {
    if (!confirm('Are you sure you want to delete this permission?')) return;
    
    try {
        await apiCall(`/permissions/${id}`, { method: 'DELETE' });
        showToast('Permission deleted successfully', 'success');
        loadPermissions();
    } catch (error) {
        showToast('Failed to delete permission', 'error');
    }
}

// Resource Set Functions
async function loadAllResourceSets() {
    try {
        const data = await apiCall('/v1/resource-sets');
        resources = data;
        await displayResourceSetsWithOrganizations(data);
    } catch (error) {
        showToast('Failed to load resource sets', 'error');
    }
}

async function loadResourceSetsByOrg(orgId) {
    try {
        const data = await apiCall(`/v1/resource-sets/org/${orgId}`);
        resources = data;
        await displayResourceSetsWithOrganizations(data);
    } catch (error) {
        showToast('Failed to load resource sets', 'error');
    }
}

async function displayResourceSetsWithOrganizations(resourceList) {
    const container = document.getElementById('resourcesList');
    
    if (!resourceList || resourceList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-database"></i>
                <h3>No Resource Sets Found</h3>
                <p>Create your first resource set to get started.</p>
            </div>
        `;
        return;
    }
    
    // Load organizations for all resource sets
    const resourcesWithOrgs = await Promise.all(resourceList.map(async (resource) => {
        try {
            const org = await apiCall(`/organisations/${resource.orgId}`);
            return { ...resource, organization: org };
        } catch (error) {
            return { ...resource, organization: null };
        }
    }));
    
    container.innerHTML = resourcesWithOrgs.map(resource => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${resource.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editResourceSet('${resource.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteResourceSet('${resource.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${resource.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${resource.id}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${resource.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization:</span>
                    <span class="data-value">${resource.organization ? (resource.organization.displayName || resource.organization.name) : 'Unknown Organization'}</span>
                </div>
            </div>
        </div>
    `).join('');
}

function displayResourceSets(resourceList) {
    const container = document.getElementById('resourcesList');
    
    if (!resourceList || resourceList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-database"></i>
                <h3>No Resource Sets Found</h3>
                <p>Create your first resource set to get started.</p>
            </div>
        `;
        return;
    }
    
    container.innerHTML = resourceList.map(resource => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${resource.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editResourceSet('${resource.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteResourceSet('${resource.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${resource.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${resource.id}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${resource.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization ID:</span>
                    <span class="data-value">${resource.orgId}</span>
                </div>
            </div>
        </div>
    `).join('');
}

function showCreateResourceSetModal() {
    document.getElementById('resourceModalTitle').textContent = 'Create Resource Set';
    showModal('resourceModal');
}

async function saveResourceSet() {
    const name = document.getElementById('resourceName').value;
    const description = document.getElementById('resourceDescription').value;
    const orgId = document.getElementById('resourceOrgId').value;
    
    if (!name || !orgId) {
        showToast('Name and Organization ID are required', 'error');
        return;
    }
    
    const resourceData = {
        name: name,
        description: description,
        orgId: orgId
    };
    
    try {
        if (currentEditingId) {
            await apiCall(`/v1/resource-sets/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(resourceData)
            });
            showToast('Resource set updated successfully', 'success');
        } else {
            await apiCall('/v1/resource-sets', {
                method: 'POST',
                body: JSON.stringify(resourceData)
            });
            showToast('Resource set created successfully', 'success');
        }
        
        closeModal('resourceModal');
        const orgId = document.getElementById('resourceOrgSelect').value;
        if (orgId) {
            loadResourceSetsByOrg(orgId);
        } else {
            loadAllResourceSets();
        }
    } catch (error) {
        showToast('Failed to save resource set', 'error');
    }
}

async function editResourceSet(id) {
    const resource = resources.find(r => r.id === id);
    if (!resource) return;
    
    currentEditingId = id;
    document.getElementById('resourceModalTitle').textContent = 'Edit Resource Set';
    document.getElementById('resourceName').value = resource.name;
    document.getElementById('resourceDescription').value = resource.description || '';
    document.getElementById('resourceOrgId').value = resource.orgId;
    showModal('resourceModal');
}

async function deleteResourceSet(id) {
    if (!confirm('Are you sure you want to delete this resource set?')) return;
    
    try {
        await apiCall(`/v1/resource-sets/${id}`, { method: 'DELETE' });
        showToast('Resource set deleted successfully', 'success');
        const orgId = document.getElementById('resourceOrgSelect').value;
        if (orgId) {
            loadResourceSetsByOrg(orgId);
        } else {
            loadAllResourceSets();
        }
    } catch (error) {
        showToast('Failed to delete resource set', 'error');
    }
}

// Load all gateways the user has access to across all organizations
async function loadUserGateways() {
    if (!currentUserId) {
        showToast('Please select a user first', 'error');
        return;
    }
    
    try {
        // Get all organizations the user belongs to
        const userOrgs = await apiCall(`/users/${currentUserId}/organizations`);
        
        if (userOrgs.length === 0) {
            gateways = [];
            await displayGateways([]);
            showToast('No organizations found for the selected user', 'info');
            return;
        }
        
        // Populate organization dropdown with user's organizations
        await populateUserOrgDropdown('gatewayOrgSelect', userOrgs);
        
        // Extract organization IDs
        const orgIds = userOrgs.map(org => org.id);
        
        // Use the new endpoint to get gateways from all organizations
        const allUserGateways = await apiCall(`/gateways/orgs?orgIds=${orgIds.join(',')}`);
        
        gateways = allUserGateways;
        await displayGateways(allUserGateways);
        
        if (allUserGateways.length === 0) {
            showToast('No gateways found for the selected user', 'info');
        }
    } catch (error) {
        console.error('Error loading user gateways:', error);
        showToast('Failed to load user gateways', 'error');
    }
}

// Gateway Functions
async function loadAllGateways() {
    if (!currentUserId) {
        const container = document.getElementById('gatewaysList');
        if (container) {
            container.innerHTML = `
                <div class="empty-state">
                    <i class="fas fa-user-lock"></i>
                    <h3>User Selection Required</h3>
                    <p>Please select a user from the dropdown above to view gateways they have access to.</p>
                </div>
            `;
        }
        return;
    }
    
    try {
        // Since there's no endpoint to get all gateways, we'll show an empty state
        gateways = [];
        await displayGateways([]);
        showToast('Please select an organization to view gateways', 'info');
    } catch (error) {
        showToast('Failed to load gateways', 'error');
    }
}

async function loadGatewaysByOrg(orgId) {
    try {
        // Use the new endpoint with a single organization ID
        const data = await apiCall(`/gateways/orgs?orgIds=${orgId}`);
        gateways = data;
        await displayGateways(data);
    } catch (error) {
        showToast('Failed to load gateways', 'error');
    }
}

async function displayGateways(gatewayList) {
    const container = document.getElementById('gatewaysList');
    
    if (!gatewayList || gatewayList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-network-wired"></i>
                <h3>No Gateways Found</h3>
                <p>Create your first gateway to get started.</p>
            </div>
        `;
        return;
    }
    
    // Load user information for createdBy fields and organization information
    const gatewaysWithDetails = await Promise.all(gatewayList.map(async (gateway) => {
        try {
            let creatorName = 'Unknown';
            let orgName = 'Unknown';
            
            // Get creator information
            if (gateway.createdBy) {
                try {
                    const creator = await apiCall(`/users/${gateway.createdBy}`);
                    creatorName = `${creator.firstName} ${creator.lastName} (${creator.username})`;
                } catch (error) {
                    console.log('Failed to load creator info for gateway:', gateway.id);
                }
            }
            
            // Get organization information
            if (gateway.orgId) {
                try {
                    const org = await apiCall(`/organisations/${gateway.orgId}`);
                    orgName = org.displayName || org.name;
                } catch (error) {
                    console.log('Failed to load org info for gateway:', gateway.id);
                }
            }
            
            return { 
                ...gateway, 
                creatorName: creatorName,
                orgName: orgName
            };
        } catch (error) {
            return { 
                ...gateway, 
                creatorName: 'Unknown',
                orgName: 'Unknown'
            };
        }
    }));
    
    container.innerHTML = gatewaysWithDetails.map(gateway => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${gateway.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editGateway('${gateway.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteGateway('${gateway.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Name:</span>
                    <span class="data-value">${gateway.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">URL:</span>
                    <span class="data-value">${gateway.url}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${gateway.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization:</span>
                    <span class="data-value">${gateway.orgName}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Created By:</span>
                    <span class="data-value">${gateway.creatorName}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${gateway.id}</span>
                </div>
            </div>
        </div>
    `).join('');
}

async function showCreateGatewayModal() {
    if (!currentUserId) {
        showToast('Please select a user before creating a gateway', 'error');
        return;
    }
    
    try {
        // Get user's organizations only
        const userOrgs = await apiCall(`/users/${currentUserId}/organizations`);
        
        if (userOrgs.length === 0) {
            showToast('User does not belong to any organizations', 'error');
            return;
        }
        
        // Populate organization dropdown with user's organizations only
        const orgSelect = document.getElementById('gatewayOrgId');
        orgSelect.innerHTML = '<option value="">Select Organization</option>';
        userOrgs.forEach(org => {
            orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
        });
        
        // Show the organization field when creating
        const orgField = document.getElementById('gatewayOrgId').closest('.form-group');
        orgField.style.display = 'block';
        

        
        document.getElementById('gatewayModalTitle').textContent = 'Create Gateway';
        showModal('gatewayModal');
    } catch (error) {
        showToast('Failed to load organizations', 'error');
    }
}

async function saveGateway() {
    if (!currentUserId) {
        showToast('Please select a user before creating a gateway', 'error');
        return;
    }
    
    const name = document.getElementById('gatewayName').value;
    const description = document.getElementById('gatewayDescription').value;
    const url = document.getElementById('gatewayUrl').value;
    const orgId = document.getElementById('gatewayOrgId').value;
    
    if (!name || !url) {
        showToast('Name and URL are required', 'error');
        return;
    }
    
    // Organization ID is only required for creating new gateways
    if (!currentEditingId && !orgId) {
        showToast('Organization is required when creating new gateways', 'error');
        return;
    }
    
    const gatewayData = {
        name: name,
        description: description,
        url: url
    };
    
    // Only include orgId for new gateway creation
    if (!currentEditingId) {
        gatewayData.orgId = orgId;
    }
    
    console.log('Saving gateway with data:', gatewayData);
    console.log('Current user ID:', currentUserId);
    
    try {
        if (currentEditingId) {
            await apiCall(`/gateways/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(gatewayData)
            });
            showToast('Gateway updated successfully', 'success');
        } else {
            await apiCall('/gateways', {
                method: 'POST',
                body: JSON.stringify(gatewayData),
                orgId: orgId
            });
            showToast('Gateway created successfully', 'success');
        }
        
        closeModal('gatewayModal');
        const currentOrgId = document.getElementById('gatewayOrgSelect').value;
        if (currentOrgId) {
            loadGatewaysByOrg(currentOrgId);
        } else {
            loadUserGateways();
        }
    } catch (error) {
        console.error('Gateway save error:', error);
        const errorMessage = error.message || 'Failed to save gateway';
        showToast(errorMessage, 'error');
    }
}

async function editGateway(id) {
    if (!currentUserId) {
        showToast('Please select a user before editing a gateway', 'error');
        return;
    }
    
    try {
        const gateway = gateways.find(g => g.id === id);
        if (!gateway) return;
        
        currentEditingId = id;
        document.getElementById('gatewayModalTitle').textContent = 'Edit Gateway';
        document.getElementById('gatewayName').value = gateway.name;
        document.getElementById('gatewayDescription').value = gateway.description || '';
        document.getElementById('gatewayUrl').value = gateway.url;
        
        // Hide the organization field when editing
        const orgField = document.getElementById('gatewayOrgId').closest('.form-group');
        orgField.style.display = 'none';
        

        
        showModal('gatewayModal');
    } catch (error) {
        showToast('Failed to load gateway details', 'error');
    }
}

async function deleteGateway(id) {
    if (!currentUserId) {
        showToast('Please select a user before deleting a gateway', 'error');
        return;
    }
    
    if (!confirm('Are you sure you want to delete this gateway?')) return;
    
    try {
        await apiCall(`/gateways/${id}`, { method: 'DELETE' });
        showToast('Gateway deleted successfully', 'success');
        const orgId = document.getElementById('gatewayOrgSelect').value;
        if (orgId) {
            loadGatewaysByOrg(orgId);
        } else {
            loadUserGateways();
        }
    } catch (error) {
        showToast(error.message, 'error');
    }
}

// Load all contents the user has access to across all organizations
async function loadUserContents() {
    if (!currentUserId) {
        showToast('Please select a user first', 'error');
        return;
    }
    
    try {
        // Get all organizations the user belongs to
        const userOrgs = await apiCall(`/users/${currentUserId}/organizations`);
        
        if (userOrgs.length === 0) {
            contents = [];
            await displayContents([]);
            showToast('No organizations found for the selected user', 'info');
            return;
        }
        
        // Populate organization dropdown with user's organizations
        await populateUserOrgDropdown('contentOrgSelect', userOrgs);
        
        // Extract organization IDs
        const orgIds = userOrgs.map(org => org.id);
        
        // Use the new endpoint to get contents from all organizations
        const allUserContents = await apiCall(`/contents/orgs?orgIds=${orgIds.join(',')}`);
        
        contents = allUserContents;
        await displayContents(allUserContents);
        
        if (allUserContents.length === 0) {
            showToast('No digital contents found for the selected user', 'info');
        }
    } catch (error) {
        console.error('Error loading user contents:', error);
        showToast('Failed to load user contents', 'error');
    }
}

// Content Functions
async function loadAllContents() {
    if (!currentUserId) {
        const container = document.getElementById('contentsList');
        if (container) {
            container.innerHTML = `
                <div class="empty-state">
                    <i class="fas fa-user-lock"></i>
                    <h3>User Selection Required</h3>
                    <p>Please select a user from the dropdown above to view digital contents they have access to.</p>
                </div>
            `;
        }
        return;
    }
    
    try {
        // Since there's no endpoint to get all contents, we'll show an empty state
        contents = [];
        await displayContents([]);
        showToast('Please select an organization to view digital contents', 'info');
    } catch (error) {
        showToast('Failed to load contents', 'error');
    }
}

async function loadContentsByOrg(orgId) {
    try {
        // Use the new endpoint with a single organization ID
        const data = await apiCall(`/contents/orgs?orgIds=${orgId}`);
        contents = data;
        await displayContents(data);
    } catch (error) {
        showToast('Failed to load contents', 'error');
    }
}

async function displayContents(contentList) {
    const container = document.getElementById('contentsList');
    
    if (!contentList || contentList.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <i class="fas fa-file-alt"></i>
                <h3>No Digital Contents Found</h3>
                <p>Create your first digital content to get started.</p>
            </div>
        `;
        return;
    }
    
    // Load organization information for each content
    const contentsWithDetails = await Promise.all(contentList.map(async (content) => {
        try {
            let orgName = 'Unknown';
            
            // Get organization information
            if (content.orgId) {
                try {
                    const org = await apiCall(`/organisations/${content.orgId}`);
                    orgName = org.displayName || org.name;
                } catch (error) {
                    console.log('Failed to load org info for content:', content.id);
                }
            }
            
            return { 
                ...content, 
                orgName: orgName
            };
        } catch (error) {
            return { 
                ...content, 
                orgName: 'Unknown'
            };
        }
    }));
    
    container.innerHTML = contentsWithDetails.map(content => `
        <div class="data-card">
            <div class="data-card-header">
                <div class="data-card-title">${content.name}</div>
                <div class="data-card-actions">
                    <button class="btn btn-secondary" onclick="editContent('${content.id}')">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="btn btn-danger" onclick="deleteContent('${content.id}')">
                        <i class="fas fa-trash"></i> Delete
                    </button>
                </div>
            </div>
            <div class="data-card-content">
                <div class="data-item">
                    <span class="data-label">Title:</span>
                    <span class="data-value">${content.name}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Description:</span>
                    <span class="data-value">${content.description || 'N/A'}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">Organization:</span>
                    <span class="data-value">${content.orgName}</span>
                </div>
                <div class="data-item">
                    <span class="data-label">ID:</span>
                    <span class="data-value">${content.id}</span>
                </div>
            </div>
        </div>
    `).join('');
}

async function showCreateContentModal() {
    if (!currentUserId) {
        showToast('Please select a user before creating content', 'error');
        return;
    }
    
    document.getElementById('contentModalTitle').textContent = 'Create Digital Content';
    
    // Populate org dropdown with user's orgs
    try {
        const userOrgs = await apiCall(`/users/${currentUserId}/organizations`);
        const orgSelect = document.getElementById('contentOrgId');
        orgSelect.innerHTML = '<option value="">Select Organization</option>';
        userOrgs.forEach(org => {
            orgSelect.innerHTML += `<option value="${org.id}">${org.displayName || org.name}</option>`;
        });
    } catch (e) {
        console.error('Failed to load user orgs for content modal', e);
    }
    
    // Show the organization field when creating
    const orgField = document.getElementById('contentOrgId').closest('.form-group');
    orgField.style.display = 'block';
    
    // Show the visibility field when creating
    const visibilityField = document.getElementById('contentVisibility').closest('.form-group');
    visibilityField.style.display = 'block';
    
    // Reset versions area
    const versionsDiv = document.getElementById('contentVersions');
    versionsDiv.innerHTML = '';
    addContentVersionRow();
    
    showModal('contentModal');
}

async function saveContent() {
    if (!currentUserId) {
        showToast('Please select a user before creating content', 'error');
        return;
    }
    
    const name = document.getElementById('contentName').value;
    const description = document.getElementById('contentDescription').value;
    const orgId = document.getElementById('contentOrgId').value;
    const visibility = document.getElementById('contentVisibility').value;
    
    // Collect versions
    const versionRows = document.querySelectorAll('.content-version-row');
    const versions = Array.from(versionRows).map(row => ({
        version: row.querySelector('.version-input').value,
        description: row.querySelector('.version-desc-input').value,
        changeLog: row.querySelector('.version-changelog-input').value
    })).filter(v => v.version);
    
    if (!name || !visibility) {
        showToast('Name and Visibility are required', 'error');
        return;
    }
    
    // Organization ID is only required for creating new content
    if (!currentEditingId && !orgId) {
        showToast('Organization is required when creating new content', 'error');
        return;
    }
    
    const contentData = {
        name: name,
        description: description,
        versions: versions,
        visibility: visibility
    };
    
    // Only include orgId for new content creation
    if (!currentEditingId) {
        contentData.orgId = orgId;
    }
    
    try {
        if (currentEditingId) {
            await apiCall(`/contents/${currentEditingId}`, {
                method: 'PUT',
                body: JSON.stringify(contentData)
            });
            showToast('Content updated successfully', 'success');
        } else {
            await apiCall('/contents', {
                method: 'POST',
                body: JSON.stringify(contentData),
                orgId: orgId
            });
            showToast('Content created successfully', 'success');
        }
        
        closeModal('contentModal');
        const currentOrgId = document.getElementById('contentOrgSelect').value;
        if (currentOrgId) {
            loadContentsByOrg(currentOrgId);
        } else {
            loadUserContents();
        }
    } catch (error) {
        showToast(error.message, 'error');
    }
}

async function editContent(id) {
    if (!currentUserId) {
        showToast('Please select a user before editing content', 'error');
        return;
    }
    
    try {
        const content = contents.find(c => c.id === id);
        if (!content) return;
        
        currentEditingId = id;
        document.getElementById('contentModalTitle').textContent = 'Edit Digital Content';
        document.getElementById('contentName').value = content.name || '';
        document.getElementById('contentDescription').value = content.description || '';
        document.getElementById('contentVisibility').value = content.visibility || 'INTERNAL';
        
        // Populate versions
        const versionsDiv = document.getElementById('contentVersions');
        versionsDiv.innerHTML = '';
        (content.versions || []).forEach(v => {
            addContentVersionRow();
            const lastRow = versionsDiv.lastElementChild;
            lastRow.querySelector('.version-input').value = v.version || '';
            lastRow.querySelector('.version-desc-input').value = v.description || '';
            lastRow.querySelector('.version-changelog-input').value = v.changeLog || '';
        });
        if (!content.versions || content.versions.length === 0) {
            addContentVersionRow();
        }
        
        // Hide the organization field when editing
        const orgField = document.getElementById('contentOrgId').closest('.form-group');
        orgField.style.display = 'none';
        
        // Show the visibility field when editing
        const visibilityField = document.getElementById('contentVisibility').closest('.form-group');
        visibilityField.style.display = 'block';
        
        showModal('contentModal');
    } catch (error) {
        showToast('Failed to load content details', 'error');
    }
}

async function deleteContent(id) {
    if (!currentUserId) {
        showToast('Please select a user before deleting content', 'error');
        return;
    }
    
    if (!confirm('Are you sure you want to delete this content?')) return;
    
    try {
        await apiCall(`/contents/${id}`, { method: 'DELETE' });
        showToast('Content deleted successfully', 'success');
        const orgId = document.getElementById('contentOrgSelect').value;
        if (orgId) {
            loadContentsByOrg(orgId);
        } else {
            loadUserContents();
        }
    } catch (error) {
        showToast(error.message, 'error');
    }
}

// Helper function to populate organization selects with all organizations
async function loadOrganizationsForSelect(selectId) {
    try {
        const data = await apiCall('/organisations');
        const select = document.getElementById(selectId);
        if (select) {
            select.innerHTML = '<option value="">All Organizations</option>';
            data.forEach(org => {
                const option = document.createElement('option');
                option.value = org.id;
                option.textContent = org.displayName || org.name;
                select.appendChild(option);
            });
        }
    } catch (error) {
        console.error('Failed to load organizations for select:', error);
    }
}

// Helper function to populate organization dropdown with user's organizations only
async function populateUserOrgDropdown(selectId, userOrgs) {
    const select = document.getElementById(selectId);
    if (select) {
        select.innerHTML = '<option value="">All Organizations</option>';
        userOrgs.forEach(org => {
            const option = document.createElement('option');
            option.value = org.id;
            option.textContent = org.displayName || org.name;
            select.appendChild(option);
        });
    }
}

// Load functions for different sections
function loadGroups() {
    const orgId = document.getElementById('groupOrgSelect').value;
    if (orgId) {
        loadGroupsByOrg(orgId);
    } else {
        loadAllGroups();
    }
}



function loadResourceSets() {
    const orgId = document.getElementById('resourceOrgSelect').value;
    if (orgId) {
        loadResourceSetsByOrg(orgId);
    } else {
        loadAllResourceSets();
    }
}

function loadGateways() {
    const orgId = document.getElementById('gatewayOrgSelect').value;
    if (orgId) {
        loadGatewaysByOrg(orgId);
    } else {
        // When "All Organizations" is selected, load all user gateways
        loadUserGateways();
    }
}

function loadContents() {
    const orgId = document.getElementById('contentOrgSelect').value;
    if (orgId) {
        loadContentsByOrg(orgId);
    } else {
        // When "All Organizations" is selected, load all user contents
        loadUserContents();
    }
}

// User Compact Functions
async function loadUsersForCompactSelect() {
    try {
        const data = await apiCall('/users');
        const select = document.getElementById('userCompactSelect');
        if (select) {
            select.innerHTML = '<option value="">Choose a user...</option>';
            data.forEach(user => {
                const option = document.createElement('option');
                option.value = user.id;
                option.textContent = `${user.firstName} ${user.lastName} (${user.username})`;
                select.appendChild(option);
            });
        }
    } catch (error) {
        console.error('Failed to load users for compact select:', error);
        showToast('Failed to load users', 'error');
    }
}

async function loadOrganizationsForCompactSelect() {
    try {
        const data = await apiCall('/organisations');
        const select = document.getElementById('orgCompactSelect');
        if (select) {
            select.innerHTML = '';
            data.forEach(org => {
                const option = document.createElement('option');
                option.value = org.id;
                option.textContent = org.displayName || org.name;
                select.appendChild(option);
            });
        }
    } catch (error) {
        console.error('Failed to load organizations for compact select:', error);
        showToast('Failed to load organizations', 'error');
    }
}

async function getUserCompact() {
    const userId = document.getElementById('userCompactSelect').value;
    const orgSelect = document.getElementById('orgCompactSelect');
    const selectedOrgs = Array.from(orgSelect.selectedOptions).map(option => option.value);
    
    if (!userId) {
        showToast('Please select a user', 'error');
        return;
    }
    
    if (selectedOrgs.length === 0) {
        showToast('Please select at least one organization', 'error');
        return;
    }
    
    try {
        const params = new URLSearchParams();
        params.append('userId', userId);
        selectedOrgs.forEach(orgId => params.append('orgIds', orgId));
        
        const data = await apiCall(`/user-compact?${params.toString()}`);
        lastUserCompactResponse = data;
        displayUserCompactResult(data);
        
        // Show the View JSON button
        const viewJsonBtn = document.getElementById('viewJsonBtn');
        if (viewJsonBtn) {
            viewJsonBtn.style.display = 'inline-block';
        }
    } catch (error) {
        console.error('Failed to get user compact:', error);
        showToast('Failed to get user compact information', 'error');
    }
}

function displayUserCompactResult(data) {
    const resultDiv = document.getElementById('userCompactResult');
    
    let html = `
        <h3><i class="fas fa-user-check"></i> User Compact Information</h3>
        <div class="user-info">
            <h4>User: ${data.userId}</h4>
            <div class="admin-status">
                <span class="admin-badge ${data.portalSuperAdmin}">
                    <i class="fas fa-crown"></i> Portal Super Admin: ${data.portalSuperAdmin ? 'Yes' : 'No'}
                </span>
                <span class="admin-badge ${data.portalAdmin}">
                    <i class="fas fa-user-shield"></i> Portal Admin: ${data.portalAdmin ? 'Yes' : 'No'}
                </span>
            </div>
        </div>
        <div class="orgs-section">
            <h4><i class="fas fa-building"></i> Organization Details</h4>
    `;
    
    if (Object.keys(data.orgs).length === 0) {
        html += '<p class="empty-message">No organization details available</p>';
    } else {
        Object.entries(data.orgs).forEach(([orgId, orgDetails]) => {
            html += `
                <div class="org-item">
                    <div class="org-header">
                        <span class="org-id">
                            <span class="org-name">${orgDetails.orgName || 'Unknown'}</span>
                            <span class="org-id-text">(${orgId})</span>
                        </span>
                        <span class="org-admin-badge ${orgDetails.orgAdmin}">
                            <i class="fas fa-user-cog"></i> Org Admin: ${orgDetails.orgAdmin ? 'Yes' : 'No'}
                        </span>
                    </div>
                    
                    <div class="permissions-section">
                        <div class="section-title">
                            <i class="fas fa-key"></i> Permissions (${orgDetails.permissions.length})
                        </div>
                        <div class="permissions-list">
            `;
            
            if (orgDetails.permissions.length === 0) {
                html += '<span class="empty-message">No permissions assigned</span>';
            } else {
                orgDetails.permissions.forEach(permission => {
                    html += `<span class="permission-badge">${permission}</span>`;
                });
            }
            
            html += `
                        </div>
                    </div>
                    
                    <div class="resource-access-section">
                        <div class="section-title">
                            <i class="fas fa-database"></i> Resource Access (${orgDetails.resourceAccess.length})
                        </div>
                        <div class="resource-access-list">
            `;
            
            if (orgDetails.resourceAccess.length === 0) {
                html += '<span class="empty-message">No resource access assigned</span>';
            } else {
                orgDetails.resourceAccess.forEach(access => {
                    html += `
                        <div class="resource-access-item">
                            <span class="resource-set-id">Resource Set: ${access.resourceSetId}</span>
                            <br>
                            <span class="permission-level">Permission Level: ${access.permissionLevel}</span>
                        </div>
                    `;
                });
            }
            
            html += `
                        </div>
                    </div>
                </div>
            `;
        });
    }
    
    html += `
        </div>
    `;
    
    resultDiv.innerHTML = html;
}

function clearUserCompact() {
    document.getElementById('userCompactSelect').value = '';
    document.getElementById('orgCompactSelect').selectedIndex = -1;
    document.getElementById('userCompactResult').innerHTML = '';
    
    // Hide the View JSON button
    const viewJsonBtn = document.getElementById('viewJsonBtn');
    if (viewJsonBtn) {
        viewJsonBtn.style.display = 'none';
    }
}

// Global variable to store the last user compact response
let lastUserCompactResponse = null;

// Settings Functions
async function loadUsersForAdminSelect() {
    try {
        const data = await apiCall('/users');
        const select = document.getElementById('adminUserSelect');
        if (select) {
            select.innerHTML = '<option value="">Choose a user...</option>';
            data.forEach(user => {
                const option = document.createElement('option');
                option.value = user.id;
                option.textContent = `${user.firstName} ${user.lastName} (${user.username})`;
                select.appendChild(option);
            });
        }
    } catch (error) {
        console.error('Failed to load users for admin select:', error);
        showToast('Failed to load users', 'error');
    }
}

async function loadAdminUsersList() {
    try {
        const data = await apiCall('/users');
        const adminUsers = data.filter(user => user.admin || user.superAdmin);
        
        const container = document.getElementById('adminUsersList');
        if (adminUsers.length === 0) {
            container.innerHTML = `
                <div class="empty-state">
                    <i class="fas fa-user-shield"></i>
                    <h3>No Admin Users</h3>
                    <p>No users have been assigned admin privileges yet.</p>
                </div>
            `;
            return;
        }
        
        container.innerHTML = adminUsers.map(user => {
            let adminLevel = 'N/A';
            let badgeClass = 'none';
            
            if (user.isSuperAdmin) {
                adminLevel = 'Super Admin';
                badgeClass = 'super-admin';
            } else if (user.admin) {
                adminLevel = 'Admin';
                badgeClass = 'admin';
            }
            
            return `
                <div class="admin-user-item">
                    <div class="admin-user-info">
                        <div class="admin-user-name">${user.firstName} ${user.lastName}</div>
                        <div class="admin-user-email">${user.email} (${user.username})</div>
                    </div>
                    <span class="admin-level-badge ${badgeClass}">${adminLevel}</span>
                </div>
            `;
        }).join('');
    } catch (error) {
        console.error('Failed to load admin users list:', error);
        showToast('Failed to load admin users', 'error');
    }
}

async function updateUserAdminLevel() {
    const userId = document.getElementById('adminUserSelect').value;
    const adminLevel = document.getElementById('adminLevelSelect').value;
    
    if (!userId) {
        showToast('Please select a user', 'error');
        return;
    }
    
    if (!adminLevel) {
        showToast('Please select an admin level', 'error');
        return;
    }
    
    try {
        const adminFlags = {
            admin: adminLevel === 'admin',
            superAdmin: adminLevel === 'super-admin'
        };
        
        await apiCall(`/users/${userId}/admin`, {
            method: 'PUT',
            body: JSON.stringify(adminFlags)
        });
        
        showToast('Admin level updated successfully', 'success');
        clearAdminForm();
        loadAdminUsersList();
        loadAllUsers(); // Refresh users list to show updated admin status
    } catch (error) {
        console.error('Failed to update admin level:', error);
        showToast('Failed to update admin level', 'error');
    }
}

function clearAdminForm() {
    document.getElementById('adminUserSelect').value = '';
    document.getElementById('adminLevelSelect').value = '';
}

// JSON View Functions
function viewUserCompactJson() {
    if (!lastUserCompactResponse) {
        showToast('No user compact data available', 'error');
        return;
    }
    
    const jsonContent = document.getElementById('jsonContent');
    const prettyJson = JSON.stringify(lastUserCompactResponse, null, 2);
    jsonContent.textContent = prettyJson;
    
    // Disable syntax highlighting to avoid the malformed HTML issue
    // highlightJson(jsonContent);
    
    showModal('jsonModal');
}

function highlightJson(element) {
    const text = element.textContent;
    
    // Use a completely different approach - parse the JSON structure
    let highlighted = text;
    
    // Handle boolean values first
    highlighted = highlighted.replace(/\b(true|false)\b/g, '<span class="boolean">$1</span>');
    
    // Handle null values
    highlighted = highlighted.replace(/\b(null)\b/g, '<span class="null">$1</span>');
    
    // Handle numbers
    highlighted = highlighted.replace(/\b(\d+)\b/g, '<span class="number">$1</span>');
    
    // Handle JSON keys by looking for the pattern: "key": value
    highlighted = highlighted.replace(/"([^"]+)":/g, function(match, key) {
        return '<span class="key">"' + key + '"</span>:';
    });
    
    // Handle string values by looking for quoted strings that are not keys
    highlighted = highlighted.replace(/"([^"]+)"/g, function(match, value) {
        // If this is already wrapped in a key span, don't wrap it again
        if (match.includes('<span class="key">')) {
            return match;
        }
        return '<span class="string">"' + value + '"</span>';
    });
    
    element.innerHTML = highlighted;
}

function copyJsonToClipboard() {
    if (!lastUserCompactResponse) {
        showToast('No JSON data to copy', 'error');
        return;
    }
    
    const jsonString = JSON.stringify(lastUserCompactResponse, null, 2);
    
    navigator.clipboard.writeText(jsonString).then(() => {
        showToast('JSON copied to clipboard', 'success');
    }).catch(err => {
        console.error('Failed to copy JSON:', err);
        showToast('Failed to copy JSON', 'error');
    });
}

function addContentVersionRow() {
    const versionsDiv = document.getElementById('contentVersions');
    if (!versionsDiv) return;
    const row = document.createElement('div');
    row.className = 'content-version-row';
    row.style.marginBottom = '10px';
    row.innerHTML = `
        <div class="version-row-fields">
            <input type="text" class="version-input" placeholder="Version (e.g., v1.0)" style="margin-right:8px;">
            <input type="text" class="version-desc-input" placeholder="Version Description" style="margin-right:8px; width: 260px;">
            <input type="text" class="version-changelog-input" placeholder="Change log" style="margin-right:8px; width: 260px;">
            <button type="button" class="btn btn-danger" onclick="this.parentElement.parentElement.remove()"><i class="fas fa-trash"></i></button>
        </div>
    `;
    versionsDiv.appendChild(row);
}

// Debug: Check if functions are defined at the end of script
console.log('Script loaded. Checking function definitions:');
console.log('window.testFunction:', typeof window.testFunction);
console.log('window.showViewResources:', typeof window.showViewResources);
console.log('window.showManageResources:', typeof window.showManageResources);

// Group Roles Management Functions
let currentGroupRoles = [];
let availableGroupRoles = [];

async function showManageRoles(groupId, groupName) {
    try {
        console.log('showManageRoles called with:', { groupId, groupName });
        
        // Set group info
        document.getElementById('groupRolesManagementGroupId').value = groupId;
        document.getElementById('groupRolesManagementGroupName').value = groupName;
        
        // Load roles for the group
        await loadGroupRoles(groupId);
        
        showModal('groupRolesManagementModal');
    } catch (error) {
        console.error('Error in showManageRoles:', error);
        showToast('Failed to load group roles', 'error');
    }
}

async function loadGroupRoles(groupId) {
    try {
        console.log('Loading roles for groupId:', groupId);
        const result = await apiCall(`/groups/${groupId}/roles`);
        
        availableGroupRoles = result.availableRoles || [];
        currentGroupRoles = result.currentRoles || [];
        
        console.log('Available roles:', availableGroupRoles);
        console.log('Current roles:', currentGroupRoles);
        
        displayAvailableRoles();
        displaySelectedRoles();
    } catch (error) {
        console.error('Error loading group roles:', error);
        showToast('Failed to load group roles', 'error');
    }
}

function displayAvailableRoles() {
    const container = document.getElementById('availableRolesList');
    
    if (!availableGroupRoles || availableGroupRoles.length === 0) {
        container.innerHTML = '<div class="empty-state"><p>No available roles</p></div>';
        return;
    }
    
    container.innerHTML = availableGroupRoles.map(role => `
        <div class="role-item" onclick="addRoleToGroup('${role.id}')">
            <div class="role-info">
                <strong>${role.name}</strong>
                <small>${role.description || 'No description'}</small>
            </div>
            <button class="btn btn-sm btn-primary" onclick="event.stopPropagation(); addRoleToGroup('${role.id}')">
                <i class="fas fa-plus"></i> Add
            </button>
        </div>
    `).join('');
}

function displaySelectedRoles() {
    const container = document.getElementById('selectedRolesList');
    
    if (!currentGroupRoles || currentGroupRoles.length === 0) {
        container.innerHTML = '<div class="empty-state"><p>No roles assigned</p></div>';
        return;
    }
    
    container.innerHTML = currentGroupRoles.map(role => `
        <div class="role-item selected">
            <div class="role-info">
                <strong>${role.name}</strong>
                <small>${role.description || 'No description'}</small>
                <span class="role-badge ${role.isCustomRole ? 'custom' : 'default'}">${role.isCustomRole ? 'Custom' : 'Default'}</span>
            </div>
            <button class="btn btn-sm btn-danger" onclick="removeRoleFromGroup('${role.id}')">
                <i class="fas fa-minus"></i> Remove
            </button>
        </div>
    `).join('');
}

function addRoleToGroup(roleId) {
    const role = availableGroupRoles.find(r => r.id === roleId);
    if (!role) return;
    
    // Remove from available
    availableGroupRoles = availableGroupRoles.filter(r => r.id !== roleId);
    
    // Add to current
    currentGroupRoles.push(role);
    
    // Update display
    displayAvailableRoles();
    displaySelectedRoles();
}

function removeRoleFromGroup(roleId) {
    const role = currentGroupRoles.find(r => r.id === roleId);
    if (!role) return;
    
    // Remove from current
    currentGroupRoles = currentGroupRoles.filter(r => r.id !== roleId);
    
    // Add back to available
    availableGroupRoles.push(role);
    
    // Update display
    displayAvailableRoles();
    displaySelectedRoles();
}

async function saveGroupRolesManagement() {
    try {
        const groupId = document.getElementById('groupRolesManagementGroupId').value;
        const roleIds = currentGroupRoles.map(role => role.id);
        
        console.log('Saving roles for group:', groupId, 'Role IDs:', roleIds);
        
        await apiCall(`/groups/${groupId}/roles`, {
            method: 'PUT',
            body: JSON.stringify({ roleIds: roleIds })
        });
        
        showToast('Group roles updated successfully', 'success');
        closeModal('groupRolesManagementModal');
        
        // Refresh the groups list to show updated roles
        loadGroups();
    } catch (error) {
        console.error('Error saving group roles:', error);
        showToast(error.message || 'Failed to save group roles', 'error');
    }
} 