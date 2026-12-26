package db.migration;

import com.shop.productcommand.domain.SearchText;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Fills the new search columns of the old rows. In Java, because SQL cannot remove the accents of letters. */
public class V7__fill_fast_review_search extends BaseJavaMigration {

    private static final int ROWS_PER_BATCH = 500;

    @Override
    public void migrate(Context context) throws SQLException {
        try (Statement select = context.getConnection().createStatement();
             ResultSet rows = select.executeQuery("""
                     select r.id, r.text, p.name, p.sku
                     from reviews r join products p on p.id = r.product_id""");
             PreparedStatement update = context.getConnection().prepareStatement(
                     "update reviews set search_text = ?, product_text = ? where id = ?")) {
            int waiting = 0;
            while (rows.next()) {
                update.setBytes(1, SearchText.of(rows.getString("text")));
                update.setBytes(2, SearchText.of(rows.getString("name"), rows.getString("sku")));
                update.setLong(3, rows.getLong("id"));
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
