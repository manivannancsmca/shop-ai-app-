package db.migration;

import com.shop.governance.domain.SearchText;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Fills the new search columns of the old rows. In Java, because SQL cannot remove the accents of letters. */
public class V9__fill_fast_search extends BaseJavaMigration {

    private static final int ROWS_PER_BATCH = 500;

    @Override
    public void migrate(Context context) throws SQLException {
        fill(context, "guardrail_blocks", "question, blocked_answer");
        fill(context, "picked_answers", "question, answer");
        fill(context, "tool_calls", "tool, customer_id, trace_id");
    }

    private static void fill(Context context, String table, String columns) throws SQLException {
        try (Statement select = context.getConnection().createStatement();
             ResultSet rows = select.executeQuery("select event_id, " + columns + " from " + table);
             PreparedStatement update = context.getConnection().prepareStatement(
                     "update " + table + " set search_text = ? where event_id = ?")) {
            String[] texts = new String[columns.split(",").length];
            int waiting = 0;
            while (rows.next()) {
                for (int i = 0; i < texts.length; i++) {
                    texts[i] = rows.getString(i + 2); // number 1 is the id
                }
                update.setBytes(1, SearchText.of(texts));
                update.setString(2, rows.getString(1));
                update.addBatch();
                if (++waiting == ROWS_PER_BATCH) {
                    update.executeBatch();
                    waiting = 0;
                }
            }
            update.executeBatch();
        }
    }
}
