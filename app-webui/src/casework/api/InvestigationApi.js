import  * as restletUtils from "@core/assist/RestletUtils.js"; 

export async function createInvestigation(request){
	return await restletUtils.restletPost("/casework/api/investigation/new",request,{});
}

export async function deleteInvestigation(id){
	return await restletUtils.restletDelete(`/casework/api/investigation/${id}`);
}

export async function updateStatus(investigationId, status) {
    const params = { status };
    const url = `/casework/api/investigation/${investigationId}/status`;
    
    return restletUtils.restletPut(url, {}, params);
}

export async function findInvestigationContext(id, answers) {
  const params = answers !== undefined ? { answers } : {};
  return await restletUtils.restletGet(`/casework/api/investigation/${id}/context`, params);
}

export async function findPersonalInvestigation(scriptId) {
	const params = { script : scriptId }
    const url = `/casework/api/investigation/personal`;
    return restletUtils.restletGet(url, params);
}

export async function search(investigationId, entityId, detectiveFocus, d12) {
    const request = { focus: detectiveFocus, d12 };
    const url = `/casework/api/investigation/${investigationId}/search/${entityId}`;
    
    return restletUtils.restletPut(url, request);
}

export async function interrogate(investigationId, personageId, detectiveFocus, d12) {
    const request = { focus: detectiveFocus, d12 };
    const url = `/casework/api/investigation/${investigationId}/interrogation/${personageId}`;
    
    return restletUtils.restletPut(url, request);
}

export async function examine(investigationId, detectiveFocus, d12) {
    const request = { focus: detectiveFocus, d12 };
    const url = `/casework/api/investigation/${investigationId}/examination`;
    
    return restletUtils.restletPut(url, request);
}


