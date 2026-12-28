package colesico.zacepco.identity.ui.ioc;

import colesico.framework.ioc.production.Produce;
import colesico.framework.ioc.production.Producer;
import colesico.zacepco.identity.ui.assist.AuthFailureRedirectHandler;

@Producer
@Produce(AuthFailureRedirectHandler.class)
public class IdentityUiProducer {
}
