module colesico.zacepco.casework.srv {

    requires jakarta.inject;
    requires colesico.framework.config;
    requires colesico.zacepco.filestore;
    requires transitive colesico.zacepco.core.srv;
    requires colesico.zacepco.identity.srv;
    requires transitive colesico.zacepco.script;
    requires colesico.zacepco.pnp;
    requires transitive colesico.zacepco.investigation;

    requires com.esotericsoftware.kryo;


    exports colesico.zacepco.casework.srv.ioc;
    exports colesico.zacepco.casework.srv.model;
    exports colesico.zacepco.casework.srv.model.dto;
    exports colesico.zacepco.casework.srv.dao;
    exports colesico.zacepco.casework.srv.service;

}