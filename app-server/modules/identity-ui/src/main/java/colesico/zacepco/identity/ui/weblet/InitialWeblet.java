package colesico.zacepco.identity.ui.weblet;

import colesico.framework.httprouter.Route;
import colesico.framework.teleapi.TeleResult;
import colesico.framework.telehttp.result.NavigationResult;
import colesico.framework.weblet.Weblet;
import colesico.zacepco.identity.srv.service.InitialService;

@Weblet
@Route("./")
public class InitialWeblet {

    private final InitialService initialService;

    public InitialWeblet(InitialService initialService) {
        this.initialService = initialService;
    }

    public TeleResult index() {
        return NavigationResult.redirect(LoginWeblet.class, "index");
    }
}
