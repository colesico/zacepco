package colesico.zacepco.casework.ui.restlet;

import colesico.framework.http.HttpFile;
import colesico.framework.http.HttpMethod;
import colesico.framework.httprouter.RequestMethod;
import colesico.framework.httprouter.Route;
import colesico.framework.jjwt.WebJwt;
import colesico.framework.restlet.Restlet;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.telehttp.ParamName;
import colesico.zacepco.casework.srv.model.Script;
import colesico.zacepco.casework.srv.service.ScriptService;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;

import java.util.List;

@Restlet
@Route("./script")
public class ScriptRestlet {
    private final ScriptService scriptService;

    public ScriptRestlet(ScriptService scriptService) {
        this.scriptService = scriptService;
    }

    @RequestMethod(HttpMethod.POST)
    @Route("./")
    @Authentication(WebJwt.class)
    public Script createScript(@ParamName("script") HttpFile scriptFile) {
        return scriptService.createScript(scriptFile.inputStream());
    }

    @Route("./")
    public List<Script> listScripts(Integer limit, Long offset) {
        return scriptService.listScripts(limit, offset);
    }

    @Route("./can-create")
    @Authentication(WebJwt.class)
    public boolean canCreateScript() {
        return scriptService.canCreateScript();
    }

    @Route("./:scriptId/document")
    public ScriptDocument scriptDocument(Long scriptId) {
        var scriptPackage = scriptService.scriptPackage(scriptId);
        var scriptDoc = scriptPackage.scriptDocument().read();
        return scriptDoc;
    }

}
