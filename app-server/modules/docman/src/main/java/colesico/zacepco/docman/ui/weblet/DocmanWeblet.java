package colesico.zacepco.docman.ui.weblet;


import colesico.framework.assist.StringUtils;
import colesico.framework.httprouter.Route;
import colesico.framework.service.PlainMethod;
import colesico.framework.weblet.Weblet;
import colesico.framework.weblet.result.ViewResult;

@Weblet
@Route("./")
public class DocmanWeblet {

    @PlainMethod
    @Route("*")
    public ViewResult get(String routeSuffix) {
        routeSuffix = StringUtils.replace(routeSuffix,".","");
        String docPath = "$docman/ui/tmpl/inc/"+routeSuffix+".html";
        return ViewResult
                .view("$docman/ui/tmpl/Document")
                .model(docPath)
                .build();
    }

}
