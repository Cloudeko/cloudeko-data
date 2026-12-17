package dev.cloudeko.data.sqlserver;

import dev.cloudeko.database.statement.Clause;
import dev.cloudeko.database.statement.StatementWriter;
import java.util.List;

/**
 * Reads the keys of the inserted rows from the table variable, as the last rows of the batch:
 * {@code ; SELECT [id] FROM @data_keys}.
 *
 * @param columns the columns of the key
 */
record SelectKeys(List<KeyColumn> columns) implements Clause {

  @Override
  public void render(StatementWriter sql) {
    sql.append("; SELECT ").names(columns.stream().map(KeyColumn::name).toList()).append(" FROM @data_keys");
  }
}
