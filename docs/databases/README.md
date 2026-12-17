# Databases

A driver connects Cloudeko Data to one database. It gives the Cloudeko Database dialect that writes the SQL of the database, binds
and reads the values of its Vert.x client, and begins, ends and nests its transactions. Each driver module has one
driver:

| Database   | Minimum version | Module                      | Driver                  |
| ---------- | --------------- | --------------------------- | ----------------------- |
| PostgreSQL | 13              | `cloudeko-data-postgres`  | `new PostgresDriver()`  |
| MariaDB    | 11.4            | `cloudeko-data-mariadb`   | `new MariaDbDriver()`   |
| SQL Server | 2017            | `cloudeko-data-sqlserver` | `new SqlServerDriver()` |
| SQLite     | 3.44            | `cloudeko-data-sqlite`    | `new SqliteDriver()`    |

Add only the driver that you use, and give it to the builder of the database with a pool of its Vert.x client:

```java
Database database = Database.builder(pool, new MariaDbDriver()).extension(new ProtobufExtension()).build();
```

What each driver does with times, enums, returned rows and transactions is in
[Driver reference](driver-reference.md). The errors that differ by database are in
[Troubleshooting databases](troubleshooting-databases.md).

## Write a driver

A driver for another database implements `Driver`. It gives the Cloudeko Database dialect of the database, and overrides the
defaults that its client or its database needs, such as `bind`, `read`, `begin` or `duplicateKey`. Run the contract
tests of the test JAR of `cloudeko-data` against it: subclass `ContractSuite`, and give it a `TestDatabase`, whose
schema has the columns that Cloudeko Schema makes on the database.

## Related

- [Driver reference](driver-reference.md)
- [Transactions](../transactions/README.md)
- [Cloudeko Database dialects](https://github.com/cloudeko/cloudeko-database/blob/main/docs/dialects/README.md)
