package dev.cloudeko.data.postgres;

import dev.cloudeko.data.contract.ContractSuite;
import dev.cloudeko.data.contract.TestDatabase;

class PostgresContractTest extends ContractSuite {

  private static final TestDatabase DATABASE = new PostgresTestDatabase();

  @Override
  protected TestDatabase testDatabase() {
    return DATABASE;
  }
}
