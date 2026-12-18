module colesico.zacepco.main {

    requires transitive colesico.framework.fusionhttp;
    requires transitive colesico.zacepco.core.ui;
    requires colesico.zacepco.core.srv;

    requires org.slf4j;
    requires colesico.zacepco.identity.ui;
    requires colesico.zacepco.filestore;
    requires colesico.zacepco.casework.srv;
    requires colesico.zacepco.docman;

    exports colesico.zacepco.main.ui.weblet;
    exports colesico.zacepco.main.ui.model;
    exports colesico.zacepco.main.ui.config to colesico.framework.config, colesico.framework.ioc;

    opens colesico.zacepco.main.ui.tmpl;
    opens colesico.zacepco.main.ui.t9n;
}