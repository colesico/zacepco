package colesico.zacepco.docman.ui.weblet;


import colesico.framework.assist.StringUtils;
import colesico.framework.httprouter.Route;
import colesico.framework.resource.ResourceResolver;
import colesico.framework.service.PlainMethod;
import colesico.framework.weblet.Weblet;
import colesico.framework.weblet.result.ViewResult;

@Weblet
@Route("./")
public class DocmanWeblet {

    @Route("*")
    public ViewResult get(String routeSuffix) {
        routeSuffix = StringUtils.replace(routeSuffix,".","");
        String docPath = "$docman/ui/t9n/docs/"+routeSuffix+".html";
        return ViewResult
                .view("$docman/ui/tmpl/Document")
                .model(docPath)
                .build();
    }

}
