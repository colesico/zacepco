package colesico.zacepco.identity.ui.weblet;

import colesico.framework.http.HttpMethod;
import colesico.framework.httprouter.RequestMethod;
import colesico.framework.httprouter.Route;
import colesico.framework.jjwt.WebJwt;
import colesico.framework.security.Identity;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.security.authentication.AuthenticationOptions;
import colesico.zacepco.core.ui.teleapi.AuthFailureRedirectHandler;
import colesico.framework.service.ParamsBean;
import colesico.framework.teleapi.TeleResult;
import colesico.framework.telehttp.result.NavigationResult;
import colesico.framework.weblet.Weblet;
import colesico.framework.weblet.result.ViewResult;
import colesico.zacepco.core.ui.model.Notice;
import colesico.zacepco.identity.srv.service.AuthService;
import colesico.zacepco.identity.ui.dto.ChangePasswordForm;
import colesico.zacepco.identity.ui.t9n.ChangePasswordMessages;
import jakarta.inject.Provider;

@Weblet
@Route("./password")
@Authentication(WebJwt.class)
@AuthenticationOptions(
        strategy = AuthenticationOptions.Strategy.IF_NECESSARY,
        resultHandler = AuthFailureRedirectHandler.class
)
public class ChangePasswordWeblet {

    static final String PASSWORD_VIEW = "$identity/ui/tmpl/ChangePassword";

    private final AuthService authService;
    private final Provider<Identity> identity;
    private final ChangePasswordMessages messages;

    public ChangePasswordWeblet(AuthService authService, Provider<Identity> identity, ChangePasswordMessages messages) {
        this.authService = authService;
        this.identity = identity;
        this.messages = messages;
    }

    public TeleResult index() {
        return ViewResult.view(PASSWORD_VIEW).build();
    }

    @RequestMethod(HttpMethod.POST)
    public TeleResult change(@ParamsBean ChangePasswordForm form) {
        var currentIdentity = identity.get();

        if (form.getOldPassword() == null || form.getOldPassword().isBlank()
                || form.getNewPassword() == null || form.getNewPassword().isBlank()) {
            form.setNotice(Notice.error(messages.passwordRequired()));
            return ViewResult.view(PASSWORD_VIEW).model(form).build();
        }

        if (authService.changePassword(currentIdentity.longId(), form.getOldPassword(), form.getNewPassword())) {
            form.setOldPassword(null);
            form.setNewPassword(null);
            form.setNotice(Notice.success(messages.passwordChanged()));
        } else {
            form.setNotice(Notice.error(messages.incorrectOldPassword()));
        }

        return ViewResult.view(PASSWORD_VIEW).model(form).build();
    }
}
