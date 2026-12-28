package colesico.zacepco.docman.ui.weblet;


import colesico.framework.httprouter.Route;
import colesico.framework.jjwt.WebJwt;
import colesico.framework.resource.ResourceResolver;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.weblet.Weblet;
import colesico.framework.weblet.result.ViewResult;

@Weblet
@Route("./")
public class DocmanWeblet {

    private final ResourceResolver resourceResolver;

    public DocmanWeblet(ResourceResolver resourceResolver) {
        this.resourceResolver = resourceResolver;
    }

    @Route("*")
    @Authentication(WebJwt.class)
    public ViewResult get(String routeSuffix) {
        routeSuffix = routeSuffix.replace(".", "");
        String docPath = resourceResolver.resolve("$docman/ui/t9n/docs/" + routeSuffix + ".html");
        return ViewResult
                .view("$docman/ui/tmpl/Document")
                .model(docPath)
                .build();
    }

}
