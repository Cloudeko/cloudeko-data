module dev.cloudeko.data.protobuf {
  requires transitive dev.cloudeko.data;
  requires transitive com.google.protobuf;
  requires dev.cloudeko.schema.protobuf;
  requires com.google.protobuf.util;

  exports dev.cloudeko.data.protobuf;
}
