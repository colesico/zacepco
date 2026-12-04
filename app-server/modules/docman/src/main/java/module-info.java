module colesico.zacepco.docman {

    requires transitive colesico.zacepco.core.ui;
    requires colesico.zacepco.core.srv;

    opens colesico.zacepco.docman.ui.t9n;
    opens colesico.zacepco.docman.ui.tmpl;
    opens colesico.zacepco.docman.ui.tmpl.inc;
    opens colesico.zacepco.docman.ui.webpub.app.css;

}
