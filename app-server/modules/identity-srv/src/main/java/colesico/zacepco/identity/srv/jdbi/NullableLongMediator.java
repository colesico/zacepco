package colesico.zacepco.identity.srv.jdbi;

import colesico.framework.jdbirec.FieldMediator;
import colesico.framework.jdbirec.RecordKitApi;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Workaround for the SQLite JDBC bug with nullable fields:
 * ResultSet.getObject(name, Long.class) throws "Bad value for type Long" on NULL.
 */
public class NullableLongMediator implements FieldMediator<Long> {

    @Override
    public Long importField(String columnName, ResultSet rs) throws SQLException {
        Object value = rs.getObject(columnName);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(value.toString());
    }

    @Override
    public void exportField(Long value, String columnName, RecordKitApi.FieldReceiver fr) {
        fr.set(columnName, value);
    }
}
