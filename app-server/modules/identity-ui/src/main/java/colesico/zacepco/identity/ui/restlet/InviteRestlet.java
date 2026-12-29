package colesico.zacepco.identity.ui.restlet;

import colesico.framework.http.HttpMethod;
import colesico.framework.httprouter.RequestMethod;
import colesico.framework.httprouter.Route;
import colesico.framework.restlet.Restlet;
import colesico.framework.telehttp.ParamOrigin;
import colesico.framework.telehttp.origin.Origin;
import colesico.zacepco.identity.srv.service.InviteService;
import colesico.zacepco.identity.ui.dto.InviteVerifyRequest;
import colesico.zacepco.identity.ui.dto.InviteVerifyResponse;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

@Restlet
@Route("./signup/invite")
public class InviteRestlet {

    private final InviteService inviteService;

    public InviteRestlet(InviteService inviteService) {
        this.inviteService = inviteService;
    }

    @Route("./challenge")
    public JsonElement challenge() {
        return JsonParser.parseString(inviteService.createInviteChallenge());
    }

    @RequestMethod(HttpMethod.POST)
    @Route("./verify")
    public InviteVerifyResponse verify(@ParamOrigin(Origin.BODY) InviteVerifyRequest request) {
        var response = new InviteVerifyResponse();
        if (request == null || request.payload == null || request.payload.isBlank()) {
            return response;
        }

        var inviteCode = inviteService.verifyInviteChallenge(request.payload);
        response.verified = inviteCode.isPresent();
        response.inviteCode = inviteCode.orElse(null);
        return response;
    }
}
