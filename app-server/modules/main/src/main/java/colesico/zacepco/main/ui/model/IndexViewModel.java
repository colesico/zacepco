package colesico.zacepco.main.ui.model;

import colesico.zacepco.casework.srv.model.Script;

import java.util.List;

public class IndexViewModel {

    private List<Script> scripts;
    private boolean canCreate;

    public List<Script> getScripts() {
        return scripts;
    }

    public void setScripts(List<Script> scripts) {
        this.scripts = scripts;
    }

    public boolean isCanCreate() {
        return canCreate;
    }

    public void setCanCreate(boolean canCreate) {
        this.canCreate = canCreate;
    }
}
