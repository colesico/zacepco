package colesico.zacepco.casework.srv.jdbi;

import colesico.framework.jdbirec.mediators.EnumTextMediator;
import colesico.zacepco.casework.srv.model.ScriptStatus;

public class ScriptStatusMediator extends EnumTextMediator<ScriptStatus> {

    @Override
    protected ScriptStatus valueOf(String name) {
        return ScriptStatus.valueOf(name);
    }

}
