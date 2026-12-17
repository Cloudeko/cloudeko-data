package dev.cloudeko.data.sqlserver;

import dev.cloudeko.data.contract.ContractSuite;
import dev.cloudeko.data.contract.TestDatabase;

class SqlServerContractTest extends ContractSuite {

  private static final TestDatabase DATABASE = new SqlServerTestDatabase();

  @Override
  protected TestDatabase testDatabase() {
    return DATABASE;
  }
}
