package dev.cloudeko.data.protobuf;

import static dev.cloudeko.database.filter.Filter.eq;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.google.protobuf.BoolValue;
import com.google.protobuf.ByteString;
import com.google.protobuf.BytesValue;
import com.google.protobuf.DescriptorProtos.FileDescriptorProto;
import com.google.protobuf.Descriptors.Descriptor;
import com.google.protobuf.Descriptors.DescriptorValidationException;
import com.google.protobuf.Descriptors.FileDescriptor;
import com.google.protobuf.DoubleValue;
import com.google.protobuf.DynamicMessage;
import com.google.protobuf.ExtensionRegistry;
import com.google.protobuf.FloatValue;
import com.google.protobuf.Int32Value;
import com.google.protobuf.Int64Value;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.StringValue;
import com.google.protobuf.Timestamp;
import com.google.protobuf.UInt32Value;
import com.google.protobuf.UInt64Value;
import dev.cloudeko.data.Database;
import dev.cloudeko.data.Table;
import dev.cloudeko.data.protobuf.shop.Address;
import dev.cloudeko.data.protobuf.shop.Reading;
import dev.cloudeko.data.protobuf.shop.State;
import dev.cloudeko.data.sqlite.SqliteDriver;
import dev.cloudeko.schema.protobuf.OptionsProto;
import io.vertx.core.Vertx;
import io.vertx.jdbcclient.JDBCConnectOptions;
import io.vertx.jdbcclient.JDBCPool;
import io.vertx.sqlclient.Pool;
import io.vertx.sqlclient.PoolOptions;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DynamicMessageTest {

  private static final Duration TIMEOUT = Duration.ofSeconds(10);

  private static final Reading READING = Reading.newBuilder().setId(1)
      .setReadTime(Timestamp.newBuilder().setSeconds(1_767_261_600L).setNanos(123_456_000))
      .setValid(BoolValue.of(true)).setChannel(Int32Value.of(-7)).setPulses(UInt32Value.of(-1))
      .setTotal(Int64Value.of(1L << 40)).setEnergy(UInt64Value.of(12)).setVoltage(FloatValue.of(1.5f))
      .setCurrent(DoubleValue.of(2.25)).setUnit(StringValue.of("kWh"))
      .setFrame(BytesValue.of(ByteString.copyFromUtf8("frame"))).setState(State.OPEN)
      .setAddress(Address.newBuilder().setCity("Brno")).addTags("roof").build();

  private final Descriptor descriptor = rebuild(Reading.getDescriptor().getFile()).findMessageTypeByName("Reading");
  private Vertx vertx;
  private Pool pool;
  private Table<Reading> generated;
  private Table<DynamicMessage> dynamic;

  @BeforeAll
  void open() throws Exception {
    Path file = Files.createTempFile("cloudeko-data-dynamic", ".db");
    file.toFile().deleteOnExit();
    vertx = Vertx.vertx();
    pool = JDBCPool.pool(vertx, new JDBCConnectOptions().setJdbcUrl("jdbc:sqlite:" + file),
        new PoolOptions().setMaxSize(1));
    pool.query("CREATE TABLE readings (id INTEGER PRIMARY KEY, read_time TEXT, valid INTEGER, channel INTEGER,"
        + " pulses INTEGER, total INTEGER, energy INTEGER, voltage REAL, current REAL, unit TEXT, frame BLOB,"
        + " state TEXT NOT NULL, address TEXT, tags TEXT)").execute().await(TIMEOUT);
    Database database = Database.builder(pool, new SqliteDriver()).extension(new ProtobufExtension()).build();
    generated = database.table(Reading.getDefaultInstance());
    dynamic = database.table(new ProtobufExtension().model(DynamicMessage.getDefaultInstance(descriptor)).orElseThrow());
  }

  @AfterAll
  void close() throws TimeoutException {
    pool.close().await(TIMEOUT);
    vertx.close().await(TIMEOUT);
  }

  @BeforeEach
  void empty() throws TimeoutException {
    pool.query("DELETE FROM readings").execute().await(TIMEOUT);
  }

  private static FileDescriptor rebuild(FileDescriptor file) {
    ExtensionRegistry registry = ExtensionRegistry.newInstance();
    OptionsProto.registerAllExtensions(registry);
    try {
      return FileDescriptor.buildFrom(FileDescriptorProto.parseFrom(file.toProto().toByteString(), registry),
          file.getDependencies().stream().map(DynamicMessageTest::rebuild).toArray(FileDescriptor[]::new));
    } catch (DescriptorValidationException | InvalidProtocolBufferException failed) {
      throw new IllegalStateException(failed);
    }
  }

  private DynamicMessage dynamic(Message message) throws InvalidProtocolBufferException {
    return DynamicMessage.parseFrom(descriptor, message.toByteString());
  }

  @Test
  @DisplayName("Writes and reads every well-known type of a message without a generated class")
  void everyKind() throws Exception {
    DynamicMessage reading = dynamic(READING);

    DynamicMessage created = dynamic.insert(reading).await(TIMEOUT);

    assertThat(created).isEqualTo(reading);
    assertThat(dynamic.find(1L).await(TIMEOUT)).contains(reading);
  }

  @Test
  @DisplayName("Stores the same values for a message with a generated class and one without")
  void sameColumns() throws Exception {
    dynamic.insert(dynamic(READING)).await(TIMEOUT);

    assertThat(generated.find(1L).await(TIMEOUT)).contains(READING);
  }

  @Test
  @DisplayName("Leaves an unset well-known type null")
  void unset() throws Exception {
    DynamicMessage reading = dynamic(Reading.newBuilder().setId(2).setState(State.PAID).build());

    dynamic.insert(reading).await(TIMEOUT);

    assertThat(dynamic.find(2L).await(TIMEOUT)).contains(reading);
    assertThat(generated.find(2L).await(TIMEOUT).orElseThrow().hasReadTime()).isFalse();
  }

  @Test
  @DisplayName("Writes a message again after it was read")
  void writeAgain() throws Exception {
    dynamic.insert(dynamic(READING)).await(TIMEOUT);
    DynamicMessage found = dynamic.find(1L).await(TIMEOUT).orElseThrow();

    dynamic.update(found.toBuilder().setField(descriptor.findFieldByName("tags"), List.of("cellar")).build(), "tags")
        .await(TIMEOUT);

    assertThat(generated.find(1L).await(TIMEOUT)).contains(READING.toBuilder().clearTags().addTags("cellar").build());
  }

  static Stream<Arguments> values() {
    return Stream.of(arguments("read_time", READING.getReadTime()), arguments("pulses", READING.getPulses()),
        arguments("total", READING.getTotal()), arguments("unit", READING.getUnit()));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("values")
  @DisplayName("Filters by the generated class of a well-known type, and by a dynamic message")
  void filter(String field, Message value) throws Exception {
    dynamic.insert(dynamic(READING)).await(TIMEOUT);
    Object own = dynamic(READING).getField(descriptor.findFieldByName(field));

    assertThat(dynamic.count(dynamic.query().where(eq(field, value))).await(TIMEOUT)).isEqualTo(1L);
    assertThat(dynamic.count(dynamic.query().where(eq(field, own))).await(TIMEOUT)).isEqualTo(1L);
  }

  @Test
  @DisplayName("Refuses a message of another type in place of a well-known type")
  void refuseOtherMessage() {
    Address address = Address.newBuilder().setCity("Brno").build();

    assertThatThrownBy(() -> dynamic.count(dynamic.query().where(eq("read_time", address))).await(TIMEOUT))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("is a shop.v1.Address, not a google.protobuf.Timestamp");
  }
}
