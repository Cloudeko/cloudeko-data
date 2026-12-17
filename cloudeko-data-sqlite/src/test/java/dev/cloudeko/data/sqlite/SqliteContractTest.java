package dev.cloudeko.data.sqlite;

import dev.cloudeko.data.contract.ContractSuite;
import dev.cloudeko.data.contract.TestDatabase;

class SqliteContractTest extends ContractSuite {

  private static final TestDatabase DATABASE = new SqliteTestDatabase();

  @Override
  protected TestDatabase testDatabase() {
    return DATABASE;
  }
}
