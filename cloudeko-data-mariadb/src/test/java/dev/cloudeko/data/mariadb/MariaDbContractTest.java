package dev.cloudeko.data.mariadb;

import dev.cloudeko.data.contract.ContractSuite;
import dev.cloudeko.data.contract.TestDatabase;

class MariaDbContractTest extends ContractSuite {

  private static final TestDatabase DATABASE = new MariaDbTestDatabase();

  @Override
  protected TestDatabase testDatabase() {
    return DATABASE;
  }
}
