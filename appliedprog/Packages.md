# Packages in Jns3

## org.singsurf.jns3

Various utility classes used across the system.

* `Jns3Logger` is responsible for logging messages
  * `LogItem` is an individual item
  * `LogLevel` is the level of the item.
* `Jns3Util` various utility functions
  * Generates a large message with the ones complement table
  * static methods for hexadecimal dumps.
* `GlobalWallClock` our model of time
  * `TickListener` interface for classes that are notified of events.
* `Messages` reads properties from the `messages.properties` file.
* `AbstractAddress` base class for `IPAddress` and `MACAddress`
* `FileLoader` interface for loading files

![org.singsurf.jns3 class diagram](diagrams/week21_jns3.png)

## org.singsurf.jns3.generic_protocol

A set of interfaces defining the functionality of the various protocols.

* `ProtocolContainer` defines method for each type of frame, packet or message.
* `Protocol` base class for all protocols.

Protocols are also defined by upper ports they provide to higher level protocols and the lower adapters registered with lower level protocols. These come in three classes: physical, default and socket, depending on how the protocols interact.

* `UpperPhysicalPort` provided by a physical protocol
* `LowerPhysicalAdapter` uses by the ethernet protocol
* `UpperPort<T>` provided by a ethernet and IP protocols
* `LowerAdapter<T>` uses by protocols whose messages are encapsulated in ethernet frames or IP packets.
* `UpperSocketPort<T>` use by the UDP and TCP protocols that provide a `SocketFactory` to applications.
* `LowerSocketAdapter<T>` use by applications that communicate via sockets.

Several interfaces define common functionality of a protocol

* `ByteConverter<T>` convert a container to/from an array of bytes
* `ProtocolExtractor<L,H>` extract a higher level container `H`, from a lower level type `L`.
* `ProtocolReceiver<T>` receive a container of type `T`
* `ProtocolSender<T>` send a container of type `T`

A common task for many protocols is delegating the inbound traffic to a handler

* `ProtocolDelegator<T>` performs the delegation
* `ProtocolHandler<T>` attempt to handle a message, defines a method
  * `HandlerStatus handle(T)` which returns either
    * `HandlerStatus.COMPLETED` stops further processing
    * `HandlerStatus.CONTINUE` allow further processing
    * `HandlerStatus.invalid(String)` reports an error message

The delegator maintains an ordered list of handles which are tried in turn. Handlers for a higher level protocol are added via a Port-Adapter interfaces.

![org.singsurf.jns3.generic_protocol class diagram](diagrams/week21_generics.png)

## Visitors: org.singsurf.jns3.generic_protocol.visitors

A small package for visitor that can work with nested containers.

* `ProtocolVisitor<R>` an interface defining the method common to all visitors, each with a return type of `R`.
* `AbstractVisitor<R>` base class for implementations
* `ToStringVisitor` produces a string representation of a container and all its encapsulated containers.
* `ValidityChecker` check the validity of a container.
  * `Level` specifies the maximum depth to be checked.

Both visitors use the `R accept(ProtocolVisitor<R> visitor, T container)` method of a protocol, defined by the `LowerAdapter` and `LowerSocketAdapter` classes.

![org.singsurf.jns3.generic_protocol class diagram](diagrams/week21_visitors.png)

## Sockets: org.singsurf.jns3.transport_layer

Sockets are use by the UDP and TCP protocols to communicate with application layer protocols. The common functionality is include in this package.

* `SocketFactory<S>` creates sockets of type `S`.
* `ProtocolSocket`, an interface defines methods for setting socket parameters, and sending and receiving messages through a socket.
* `PolledSocket`, an abstract base class for socket that maintains an queue for inbound messages, that can be queried with the `poll` method.
* `SocketMessage` the datatype used to send messages through the socket.
* `PortAddr` a simple record for holding a port-ip address pair.
* `AddressQuartet` holds the four parameters of a socket.

UDP and TCP use their own types of socket and corresponding socket factories. For inbound messages the two protocols classes extract the contents from a `UDPDatagram` or `TCPSegment`,find the socket to delegate to based on the port and ip address, and sends a `SocketMessage` through the socket. The application can then either receive the message directly,
or poll the socket on every clock tick.

![org.singsurf.jns3.transport_layer class diagram](diagrams/week21_transport.png)

## Connections

![org.singsurf.jns3.connections class diagram](diagrams/week21_connections.png)

