package colesico.zacepco.main.ui.weblet;

import colesico.framework.httprouter.Route;
import colesico.framework.jjwt.WebJwt;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.weblet.Weblet;
import colesico.framework.weblet.result.ViewResult;
import colesico.zacepco.casework.srv.service.ScriptService;
import colesico.zacepco.main.ui.model.IndexViewModel;

@Weblet
@Route("/")
public class IndexWeblet {

    private final ScriptService scriptService;

    public IndexWeblet(ScriptService scriptService) {
        this.scriptService = scriptService;
    }

    @Authentication(WebJwt.class)
    public ViewResult index() {
        var vm = new IndexViewModel();
        vm.setScripts(scriptService.listScripts(6, 0));
        vm.setCanCreate(scriptService.canCreateScript());
        return ViewResult.view("$main/ui/tmpl/Index.html").model(vm).build();
    }

    /**
     * For docker healthcheck
     */
    public String status() {
        return "OK";
    }

}
