module colesico.zacepco.validator {

    requires colesico.framework.ioc;
    requires colesico.framework.service;
    requires colesico.framework.validation;
    requires info.picocli;

    requires colesico.zacepco.script;

    exports colesico.zacepco.validator;
    exports colesico.zacepco.validator.cli;
    opens colesico.zacepco.validator.cli to info.picocli;
    exports colesico.zacepco.validator.t9n to colesico.framework.translation, colesico.framework.ioc;
    opens colesico.zacepco.validator.t9n;
}
