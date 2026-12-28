package colesico.zacepco.identity.ui.assist;

import colesico.framework.security.authentication.AuthenticationResult;
import colesico.framework.security.authentication.AuthenticationResultHandler;
import colesico.framework.service.interception.InvocationContext;
import colesico.framework.telehttp.result.NavigationResult;
import colesico.zacepco.identity.ui.weblet.LoginWeblet;

public class AuthFailureRedirectHandler implements AuthenticationResultHandler {

    @Override
    public Object handleResult(AuthenticationResult result, InvocationContext context) {
        return switch (result) {
            case AuthenticationResult.Success _ -> context.proceed();
            case AuthenticationResult.Failure _ -> NavigationResult.redirect(LoginWeblet.class,"index");
            case AuthenticationResult.Stage _ -> null;
        };
    }
}
