package colesico.zacepco.core.ui.teleapi;

import colesico.framework.security.authentication.AuthenticationResult;
import colesico.framework.security.authentication.AuthenticationResultHandler;
import colesico.framework.service.interception.InvocationContext;
import colesico.framework.telehttp.result.NavigationResult;

public class AuthFailureRedirectHandler implements AuthenticationResultHandler {

    @Override
    public Object handleResult(AuthenticationResult result, InvocationContext context) {
        return switch (result) {
            case AuthenticationResult.Success _ -> context.proceed();
            case AuthenticationResult.Failure _ -> NavigationResult.redirect("/identity/login");
            case AuthenticationResult.Stage _ -> null;
        };
    }
}
