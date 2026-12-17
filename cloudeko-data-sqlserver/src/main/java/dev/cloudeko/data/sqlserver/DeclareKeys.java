package dev.cloudeko.data.sqlserver;

import dev.cloudeko.database.statement.Clause;
import dev.cloudeko.database.statement.StatementWriter;
import java.util.List;

/**
 * Declares the table variable that holds the keys of the rows of an insert: {@code DECLARE @data_keys TABLE (...);}.
 *
 * @param columns the columns of the key
 */
record DeclareKeys(List<KeyColumn> columns) implements Clause {

  @Override
  public void render(StatementWriter sql) {
    sql.append("DECLARE @data_keys TABLE (");
    for (int i = 0; i < columns.size(); i++) {
      sql.append(i == 0 ? "" : ", ").name(columns.get(i).name()).append(" " + columns.get(i).type());
    }
    sql.append(");");
  }
}
