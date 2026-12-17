module dev.cloudeko.data.sqlite {
  requires transitive dev.cloudeko.data;
  requires transitive dev.cloudeko.database.sqlite;
  requires java.sql;

  exports dev.cloudeko.data.sqlite;
}
