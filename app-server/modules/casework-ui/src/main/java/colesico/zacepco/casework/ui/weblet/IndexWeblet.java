package colesico.zacepco.casework.ui.weblet;

import colesico.framework.httprouter.Route;
import colesico.framework.jjwt.WebJwt;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.weblet.Weblet;
import colesico.framework.weblet.result.ViewResult;

@Weblet
@Route("./")
public class IndexWeblet {

    static final String INDEX_VIEW = "$casework/ui/tmpl/JsApp";

    @Authentication(WebJwt.class)
    public ViewResult index() {
        return ViewResult.view(INDEX_VIEW).build();
    }
}
