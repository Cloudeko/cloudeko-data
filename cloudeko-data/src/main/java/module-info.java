module dev.cloudeko.data {
  requires transitive dev.cloudeko.database;
  requires transitive io.vertx.core;
  requires transitive io.vertx.sql.client;

  exports dev.cloudeko.data;

  provides io.vertx.core.spi.VertxServiceProvider with dev.cloudeko.data.TransactionLocal;
}
