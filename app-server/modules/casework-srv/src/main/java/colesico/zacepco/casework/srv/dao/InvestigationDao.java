package colesico.zacepco.casework.srv.dao;

import colesico.framework.jdbirec.RecordView;
import colesico.framework.service.Service;
import colesico.framework.transaction.Transactional;
import colesico.zacepco.casework.srv.model.Investigation;
import colesico.zacepco.casework.srv.model.InvestigationStatus;
import colesico.zacepco.investigation.model.state.InvestigationState;
import jakarta.inject.Named;
import jakarta.inject.Provider;
import org.jdbi.v3.core.Handle;

import java.util.Optional;

import static colesico.zacepco.casework.srv.dao.InvestigationRK.VIEW_STATE;

@Service
@Transactional
public class InvestigationDao {

    /**
     * Jdbi Handle
     */
    private final Provider<Handle> handle;

    private final InvestigationRK investigationFullRk;
    private final InvestigationRK investigationBriefRk;
    private final InvestigationRK investigationStateRk;

    public InvestigationDao(Provider<Handle> handle,
                            @Named(RecordView.VIEW_FULL) InvestigationRK investigationFullRk,
                            @Named(RecordView.VIEW_BRIEF) InvestigationRK investigationBriefRk,
                            @Named(VIEW_STATE) InvestigationRK investigationStateRk) {

        this.handle = handle;
        this.investigationFullRk = investigationFullRk;
        this.investigationBriefRk = investigationBriefRk;
        this.investigationStateRk = investigationStateRk;
    }

    public Investigation createInvestigation(Investigation inv) {
        String sql = investigationFullRk.sql("insert into @table (@columns) values (@values)");

        Long id = handle.get()
                .createUpdate(sql)
                .bindMap(investigationFullRk.map(inv))
                .executeAndReturnGeneratedKeys("id")
                .mapTo(Long.class)
                .one();

        inv.setId(id);

        return inv;
    }

    public Optional<Investigation> findInvestigationById(Long id) {
        String sql = investigationFullRk.sql("select @columns from @table where id = :id");
        return handle.get().createQuery(sql).bind("id", id).map(investigationFullRk.mapper()).findOne();
    }

    public Optional<Investigation> findPersonalInvestigation(Long userId, Long scriptId) {
        String sql = investigationFullRk.sql("select @columns from @table where user_id = :userId and script_id = :scriptId");
        return handle.get()
                .createQuery(sql)
                .bind("userId", userId)
                .bind("scriptId", scriptId)
                .map(investigationFullRk.mapper())
                .findOne();
    }

    public boolean updateInvestigationState(Long id, InvestigationState state) {
        Investigation investigation = new Investigation();
        investigation.state = state;
        String sql = investigationStateRk.sql("update @table set @updates where id = :id");
        int cnt = handle.get()
                .createUpdate(sql)
                .bind("id", id)
                .bindMap(investigationStateRk.map(investigation))
                .execute();
        return cnt > 0;
    }

    public boolean updateInvestigationStatus(Long id, InvestigationStatus status) {
        String sql = investigationFullRk.sql("update @table set status = :status, updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now') where id = :id");
        int cnt = handle.get()
                .createUpdate(sql)
                .bind("id", id)
                .bind("status", status.name())
                .execute();
        return cnt > 0;
    }

    public boolean deleteInvestigation(Long id) {
        String sql = investigationFullRk.sql("delete from @table where id = :id");
        int cnt = handle.get()
                .createUpdate(sql)
                .bind("id", id)
                .execute();
        return cnt > 0;
    }
}
