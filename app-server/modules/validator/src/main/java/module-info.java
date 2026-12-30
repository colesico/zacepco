module colesico.zacepco.validator {

    requires colesico.framework.service;
    requires colesico.framework.validation;

    requires colesico.zacepco.script;

    exports colesico.zacepco.validator;
    exports colesico.zacepco.validator.t9n to colesico.framework.translation, colesico.framework.ioc;
    opens colesico.zacepco.validator.t9n;
}
