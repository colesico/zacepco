package colesico.zacepco.identity.srv.dao;

import colesico.framework.service.Service;
import colesico.framework.transaction.Transactional;
import colesico.zacepco.identity.srv.model.Invite;
import jakarta.inject.Provider;
import org.jdbi.v3.core.Handle;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class InviteDao {

    private final Provider<Handle> handle;
    private final InviteRk inviteRk;

    public InviteDao(Provider<Handle> handle, InviteRk inviteRk) {
        this.handle = handle;
        this.inviteRk = inviteRk;
    }

    public Invite createInvite(Invite invite) {

        String query = "insert into @table ( @columns ) values ( @values )";

        Long id = handle.get().createUpdate(inviteRk.sql(query))
                .bindMap(inviteRk.map(invite))
                .executeAndReturnGeneratedKeys("id")
                .mapTo(Long.class)
                .one();

        invite.setId(id);

        return invite;

    }

    public boolean updateInvite(Invite invite) {
        String query = "update @table set @updates where id = :id";

        int cnt = handle.get().createUpdate(inviteRk.sql(query))
                .bindMap(inviteRk.map(invite))
                .bind("id", invite.getId())
                .execute();

        return cnt > 0;
    }

    public boolean existsByCodeHash(String codeHash) {
        return handle.get()
                .createQuery("select count(*) from invites where code_hash = :codeHash")
                .bind("codeHash", codeHash)
                .mapTo(Integer.class)
                .one() > 0;
    }

    public Optional<Invite> findOpenInvite(String codeHash) {

        String query = """
                select @record from @table
                where
                    code_hash = :codeHash
                    and invitee_id is null
                    and expired_at >= strftime('%Y-%m-%dT%H:%M:%fZ', 'now');
                """;

        return handle.get()
                .select(inviteRk.sql(query))
                .bind("codeHash", codeHash)
                .map(inviteRk.mapper())
                .findOne();

    }

    public List<Invite> findAvailableInvites(Long userId) {

        String query = """
                select @record from @table
                where
                   user_id = :userId
                   and invitee_id is null
                """;

        return handle.get()
                .select(inviteRk.sql(query))
                .bind("userId", userId)
                .map(inviteRk.mapper())
                .list();
    }

}
