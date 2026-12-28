package colesico.zacepco.casework.ui.restlet;

import colesico.framework.http.HttpMethod;
import colesico.framework.httprouter.RequestMethod;
import colesico.framework.httprouter.Route;
import colesico.framework.jjwt.WebJwt;
import colesico.framework.restlet.Restlet;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.service.BeanField;
import colesico.framework.telehttp.ParamName;
import colesico.framework.telehttp.ParamOrigin;
import colesico.framework.telehttp.origin.Origin;
import colesico.framework.telehttp.result.ValueResult;
import colesico.zacepco.casework.srv.model.InvestigationStatus;
import colesico.zacepco.casework.srv.model.dto.CreateInvestigationRequest;
import colesico.zacepco.casework.srv.model.Investigation;
import colesico.zacepco.casework.srv.service.InvestigationService;
import colesico.zacepco.casework.srv.service.ScriptService;
import colesico.zacepco.casework.ui.dto.InvestigationContext;
import colesico.zacepco.casework.ui.dto.InspectionResponse;
import colesico.zacepco.investigation.model.DetectiveFocus;
import colesico.zacepco.script.model.scriptdoc.PersonageSpec;
import colesico.zacepco.script.model.scriptdoc.TId;

@Restlet
@Route("./investigation")
public class InvestigationRestlet {

    private final InvestigationService investigationService;
    private final ScriptService scriptService;

    public InvestigationRestlet(InvestigationService investigationService, ScriptService scriptService) {
        this.investigationService = investigationService;
        this.scriptService = scriptService;
    }

    @Authentication(WebJwt.class)
    @Route("./personal")
    public Investigation findPersonalInvestigation(@ParamOrigin(Origin.QUERY) @ParamName("script") Long scriptId) {
        var invOpt = investigationService.findPersonalInvestigation(scriptId);
        return invOpt.orElse(null);
    }

    @RequestMethod(HttpMethod.POST)
    @Route("./new")
    @Authentication(WebJwt.class)
    public Investigation createInvestigation(@ParamOrigin(Origin.BODY) CreateInvestigationRequest request) {
        return investigationService.createInvestigation(request);
    }

    @RequestMethod(HttpMethod.DELETE)
    @Route("./:id")
    @Authentication(WebJwt.class)
    public boolean deleteInvestigation(@ParamOrigin(Origin.ROUTE) Long id) {
        return investigationService.deleteInvestigation(id);
    }

    @RequestMethod(HttpMethod.PUT)
    @Route("./:investigationId/status")
    @Authentication(WebJwt.class)
    public boolean updateInvestigationStatus(@ParamOrigin(Origin.ROUTE) Long investigationId, @ParamOrigin(Origin.QUERY) String status) {
        var st = InvestigationStatus.valueOf(status);
        return investigationService.updateInvestigationStatus(investigationId, st);
    }

    @Route("./:id/context")
    public ValueResult<InvestigationContext> findInvestigationContext(@ParamOrigin(Origin.ROUTE) Long id, @ParamOrigin(Origin.QUERY) Boolean answers) {
        var invOpt = investigationService.findInvestigationById(id);

        if (invOpt.isPresent()) {
            var inv = invOpt.get();
            var ctx = new InvestigationContext();
            ctx.investigation = inv;
            var scriptPackage = scriptService.scriptPackage(inv.scriptId);
            ctx.script = scriptPackage.scriptDocument().read();
            if (answers != null && answers) {
                ctx.answers = scriptPackage.answersDocument().read();
            }
            return ValueResult.value(ctx).build();
        } else {
            return ValueResult.empty(InvestigationContext.class).status(204).build();
        }
    }

    @Authentication(WebJwt.class)
    @Route("./:investigationId/search/:entityId")
    @RequestMethod(HttpMethod.PUT)
    public InspectionResponse searchEntity(
            @ParamOrigin(Origin.ROUTE) Long investigationId,
            @ParamOrigin(Origin.ROUTE) String entityId,
            @BeanField String focus,
            @BeanField Integer dice) {

        var detectiveFocus = DetectiveFocus.parse(focus);
        TId tId = TId.parse(entityId);
        var result = investigationService
                .search(investigationId, tId, detectiveFocus, dice);

        return new InspectionResponse(result);
    }

    @Authentication(WebJwt.class)
    @Route("./:investigationId/interrogation/:personageId")
    @RequestMethod(HttpMethod.PUT)
    public InspectionResponse interrogatePersonage(
            @ParamOrigin(Origin.ROUTE) Long investigationId,
            @ParamOrigin(Origin.ROUTE) String personageId,
            @BeanField String focus,
            @BeanField Integer dice) {

        var detectiveFocus = DetectiveFocus.parse(focus);
        PersonageSpec.Id tId = TId.parse(personageId);
        var result = investigationService
                .interrogate(investigationId, tId, detectiveFocus, dice);

        return new InspectionResponse(result);
    }

    @Authentication(WebJwt.class)
    @Route("./:investigationId/examination")
    @RequestMethod(HttpMethod.PUT)
    public InspectionResponse examination(
            @ParamOrigin(Origin.ROUTE) Long investigationId,
            @BeanField String focus,
            @BeanField Integer dice) {

        var detectiveFocus = DetectiveFocus.parse(focus);
        var result = investigationService
                .examine(investigationId, detectiveFocus, dice);

        return new InspectionResponse(result);
    }
}
