package colesico.zacepco.core.ui.ioc;

import colesico.framework.ioc.production.Classed;
import colesico.framework.ioc.production.Produce;
import colesico.framework.ioc.production.Producer;
import colesico.framework.restlet.RestletWriter;
import colesico.zacepco.core.ui.teleapi.AuthFailureRedirectHandler;
import colesico.zacepco.core.ui.teleapi.CustomJsonExceptionWriter;
import jakarta.inject.Singleton;

@Producer
@Produce(CustomJsonExceptionWriter.class)
@Produce(AuthFailureRedirectHandler.class)
public class CommonProducer {

    @Singleton
    @Classed(Exception.class)
    public RestletWriter exceptionWriter(CustomJsonExceptionWriter impl) {
        return impl;
    }
}
