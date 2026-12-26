package db.migration;

import com.shop.productcommand.domain.SearchText;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Fills the word index for the old rows. */
public class V10__fill_word_index extends BaseJavaMigration {

    private static final int ROWS_PER_STEP = 500;
    private static final int HITS_PER_INSERT = 5000;

    private final Map<String, Long> wordIds = new HashMap<>();

    @Override
    public void migrate(Context context) throws SQLException {
        fill(context.getConnection(), "select id, search_text from reviews where true", "id", "review_words", "review_hits");
        // Only the products with a review. The text is the same in all reviews of a product
        fill(context.getConnection(), """
                select p.id, (select r.product_text from reviews r where r.product_id = p.id limit 1)
                from products p where exists (select 1 from reviews r where r.product_id = p.id)""", "p.id", "review_words", "review_product_hits");
    }

    /** Reads step by step, because all texts together could be too big for the memory. */
    private void fill(Connection connection, String select, String number, String wordTable, String hitTable) throws SQLException {
        long last = 0;
        int rowsInStep;
        do {
            rowsInStep = 0;
            List<String> hits = new ArrayList<>();
            try (PreparedStatement rows = connection.prepareStatement(
                    select + " and " + number + " > ? order by " + number + " limit " + ROWS_PER_STEP);
                 PreparedStatement newWord = connection.prepareStatement("insert into " + wordTable + " (id, word) values (?, ?)")) {
                rows.setLong(1, last);
                try (ResultSet row = rows.executeQuery()) {
                    while (row.next()) {
                        rowsInStep++;
                        last = row.getLong(1);
                        for (byte[] word : SearchText.toWords(row.getBytes(2))) {
                            String key = new String(word, StandardCharsets.ISO_8859_1); // one letter for each byte
                            Long id = wordIds.get(key);
                            if (id == null) {
                                id = wordIds.size() + 1L;
                                wordIds.put(key, id);
                                newWord.setLong(1, id);
                                newWord.setBytes(2, word);
                                newWord.addBatch();
                            }
                            hits.add("(" + id + "," + last + ")");
                        }
                    }
                }
                newWord.executeBatch();
            }
            insert(connection, hitTable, hits);
        } while (rowsInStep == ROWS_PER_STEP);
    }

    private static void insert(Connection connection, String hitTable, List<String> hits) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            for (int i = 0; i < hits.size(); i += HITS_PER_INSERT) {
                statement.execute("insert ignore into " + hitTable + " (word_id, row_no) values "
                        + String.join(",", hits.subList(i, Math.min(i + HITS_PER_INSERT, hits.size()))));
            }
        }
    }
}
