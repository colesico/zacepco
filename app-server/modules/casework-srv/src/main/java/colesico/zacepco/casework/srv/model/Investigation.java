package colesico.zacepco.casework.srv.model;

import colesico.framework.jdbirec.Column;
import colesico.framework.jdbirec.Record;
import colesico.framework.jdbirec.RecordView;
import colesico.framework.jdbirec.TagFilter;
import colesico.framework.jdbirec.mediators.DateTextMediator;
import colesico.zacepco.casework.srv.jdbi.InvestigationStateMediator;
import colesico.zacepco.casework.srv.jdbi.InvestigationStatusMediator;
import colesico.zacepco.investigation.model.state.InvestigationState;

import java.util.Date;

import static colesico.framework.jdbirec.RecordView.*;
import static colesico.framework.jdbirec.TagFilter.*;
import static colesico.zacepco.casework.srv.dao.InvestigationRK.TAG_SATE;
import static colesico.zacepco.casework.srv.dao.InvestigationRK.VIEW_STATE;

/**
 * Represents investigation by script
 */
@Record(table = "investigations",
        views = {
                @RecordView(name = VIEW_STATE, tagFilter = @TagFilter(anyOf = {TAG_SATE})),
                @RecordView(name = VIEW_FULL, tagFilter = @TagFilter(anyOf = {TAG_FULL, TF_NO_TAGS})),
                @RecordView(name = VIEW_BRIEF, tagFilter = @TagFilter(anyOf = {TAG_BRIEF, TF_NO_TAGS}))
        }
)
public class Investigation {


    /**
     * Investigation id
     */
    @Column
    public Long id;

    /**
     * Script id
     *
     * @see Script#id
     */
    @Column
    public Long scriptId;

    /**
     * User (owner) who created investigation and can manage it
     */
    @Column
    public Long userId;

    @Column(mediator = InvestigationStatusMediator.class)
    public InvestigationStatus status;

    /**
     * When case investigation was created
     */
    @Column(mediator = DateTextMediator.class)
    public Date createdAt;

    /**
     * When the investigation status was last updated
     */
    @Column(mediator = DateTextMediator.class)
    public Date updatedAt;

    @Column(mediator = InvestigationStateMediator.class, tags = {TAG_FULL, TAG_SATE})
    public InvestigationState state;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public InvestigationStatus getStatus() {
        return status;
    }

    public void setStatus(InvestigationStatus status) {
        this.status = status;
    }

    public Long getScriptId() {
        return scriptId;
    }

    public void setScriptId(Long scriptId) {
        this.scriptId = scriptId;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    public InvestigationState getState() {
        return state;
    }

    public void setState(InvestigationState state) {
        this.state = state;
    }
}
