import  * as restletUtils from "@core/assist/RestletUtils.js"; 

export async function listScripts(limit, offset){
	return await restletUtils.restletGet("/casework/api/script",{limit,offset});
}

export async function canCreateScript(){
	return await restletUtils.restletGet("/casework/api/script/can-create");
}

export async function createScript(file){
	const formData = new FormData();
	formData.append('script', file);
	
	return await restletUtils.restletPost("/casework/api/script",formData,{});
}

export async function scriptDocument(scriptId){
	return await restletUtils.restletGet("/casework/api/script/"+scriptId+"/document");
}