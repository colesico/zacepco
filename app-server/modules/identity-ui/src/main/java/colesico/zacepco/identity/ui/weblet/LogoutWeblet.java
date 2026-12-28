package colesico.zacepco.identity.ui.weblet;

import colesico.framework.httprouter.Route;
import colesico.framework.jjwt.WebJwt;
import colesico.framework.security.SecurityManager;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.teleapi.TeleResult;
import colesico.framework.telehttp.result.NavigationResult;
import colesico.framework.weblet.Weblet;

@Weblet
@Route("./logout")
public class LogoutWeblet {

    private final SecurityManager securityManager;

    public LogoutWeblet(SecurityManager securityManager) {
        this.securityManager = securityManager;
    }

    @Authentication(WebJwt.class)
    public TeleResult index() {
        securityManager.logout();
        return NavigationResult.redirect("/");
    }
}
