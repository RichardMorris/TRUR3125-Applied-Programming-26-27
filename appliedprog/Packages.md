# Packages in Jns3

The Jns3 classes are divided into a number of packages:

* Core utilities used across the system
* Hardware devices
* Connections between devices
* A Generic protocol defining the structure used by the various protocols
* Each protocol has its own packages organised by layers in the protocol stack.
* A small package with the common socket mechanism used by TCP and UDP.
* A small package for visitors that can inspect nested containers.

## Hardware and general packages

### org.singsurf.jns3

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
* `OnesComplementNumber` represents one's complement numbers used in checksum calculations.

![org.singsurf.jns3 class diagram](diagrams/week21_jns3.png)

### Hardware org.singsurf.jns3.hardware

Represent various types of hardware.

Two interface define methods used to address devices.

* `AddressableDevice` for devices with a IP address and Mac address
* `PrefixDevice` Router and similar devices with separate public and private IP addresses and an IP prefix.

Three abstract base classes provide common functionality for most devices.

* `ProtocolDevice` used be devices implemented using a set of protocol.
* `RoutingDevice` routers and similar devices, with IP prefixes
* `MultiPortDevice` devices like switches and hubs with multiple ports but no protocol stack.

Concrete devices include:

* `PC` a pc, with a protocol stack, that can initiate request. It has a `terminal` to display output.
* `HomeRouter` a router, that can connect PC's to the internet.
* `ISP` an ISP, provides a DNS resolver functionality.
* `NameServer` can connect to the internet, and acts as a DNS name server.
* `TheInternet` a simple model of the whole internet. Devices can connect to it and traffic is sent based on their IP prefixes.
* `Hub` a level 1 multi-port device that direct traffic to all other ports.
* `Switch` a level 2 multi-port device that uses MAC address to forward traffic.
* `YRouter` a special purpose device that directs traffic down one or two route in a deterministic fashion based on the number of frames transmitted.
* `TickedYRouter` a version of the Y router that chooses the direction based on the clock tick.

One further class the `DeviceFactory` is used for creating and setting up devices. It can also create IP and Mac addresses according to given conditions.

![org.singsurf.jns3.hardware class diagram](diagrams/week21_hardware.png)

### Connections

Connections join two devices together. Various types of connection are used to simulate various type of network operations.

* `PhysicalConnection` base class for all connections. Provides the mechanism for linking connection to devices via their `PhysicalEndPoint` classes. Sub classes should implement the `public void send(byte[] frame)` method, and call `protected void receive(byte[] frame, boolean reversed)` to transmit the data to the device.
  * `VirtualEndPoint` an inner class allows two connections to be linked together.

Concrete subclasses include:

* `SimpleConnection` a direct connection.
* `LossyConnection` drops some frames.
* `CountingConnection` counts the number of frames that pass in either direction
* `CorruptedConnection` occasionally modifies a bit in a frame.
* `TickedLossyConnection` either transmits or drops frames depending on the tick count.

Some connections buffer their content until a tick is received.

* `BufferedConnection` buffers its content, releasing them on the next tick.
* `FILOBufferedConnection` buffers its content, releasing them on the next tick, but in reverse order.
* `DelayNConnection` buffers content, releasing them after *n* ticks.

Other connections limit when frames can be transmitted:

* `BlockingConnection` an interface defining `boolean blocked(boolean reversed)` method used by a `BufferedEndPoint`
* `ThrottledConnection` limits then number of frames that can be transmitted per clock tick.
* `HalfDuplexConnection` only allows frames to be transmitted in one direction per clock tick.

One final subclass `ThreadedConnection` illustrates the use of a connection in a multi-threaded environment.

![org.singsurf.jns3.connections class diagram](diagrams/week21_connections.png)

## Protocols

Each internet protocol and application is represented in a separate package. They all share common features 

### Generics org.singsurf.jns3.generic_protocol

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

## Physical layer  org.singsurf.jns3.physical_layer

The bottom physical layer of the protocol stack. Handles communication via connections.

* `PhysicalProtocol`, protocol for this level, an `UpperPhysicalPort`
* `ByteReceiver` interface for classes that can receive an array of bytes representing a frame.
* `ByteSender` interface for classes that can send an array of bytes representing a frame.
* `BlockingByteSender` interface for end points that can be blocked. Provided to the data-link layer via the `LowerPhysicalAdapter`.
* `MultiPortByteReceiver` interface for byte receivers index by port number. Implementations are provided by the data-link layer via the `LowerPhysicalAdapter`.
* `PhysicalEndPoint` abstract base class for end points that can send and receive frames via `PhysicalConnections`
* `BufferedEndPoint` concrete end point that buffers output if necessary. Used by hubs and switches.
* `BlockingEndPoint` concrete end point that can be blocked. The end point used by this protocol,

![org.singsurf.jns3.physical_layer class diagram](diagrams/week21_physical.png)

## Ethernet Protocol org.singsurf.jns3.data_link_layer

The Ethernet Protocol sits at layer two in the stack, data is transmitted using Ethernet frames, and directed using MAC addresses.

* `EthernetProtocol` protocol for this layer
* `EthernetFrame` container for this layer
* `MACAddress` 6 byte hardware address
* `FrameReceiver` interface for classes that receive frames
* `MultiPortFrameReceiver` receives arrays of bytes from the physical layer, converts them to Ethernet frames, and sends them to the frame delegator.
* `FrameDelegator` directs frames to frame handlers.
* `FrameHandler` interface defining handlers for ethernet frames.
* `FrameChecker` frame handler that checks the validity of ethernet frames.
* `DefaultFrameHandler` a handler that can be used by test code as the last frame checked, logs any frames received.
* `FrameSender` and interface passed to by higher level protocol to send frames.
* `MultiBufferFrameSender` the standard frame sender. It uses the port mapper to find the ports to send the frame to, and buffers output if the end point is blocked.
* `PortMapper` interface defining how to map ports to MAC addresses
* `MultiPortMapper` concrete port mapper
* `ByteToFrameConverter` converts Ethernet frames to and from arrays of bytes.

![org.singsurf.jns3.data_link_layer class diagram](diagrams/week21_ethernet.png)

### ARP org.singsurf.jns3.data_link_layer.arp

Models the Address Resolution Protocol which maps IP address to MAC Addresses.

* `ARPProtocol` a `LowerAdapter<EthernetFrame>`
* `ARPMessage` message format used by this protocol
* `ARPController` generates and handles ARP requests and responses.
* `ARPForwarder` used by routers to forward ARP messages.

![org.singsurf.jns3.data_link_layer.arp class diagram](diagrams/week21_arp.png)

### IP org.singsurf.jns3.network_layer

Models the Internet Protocol

* `IPProtocol` a `LowerAdapter<EthernetFrame>`, `UpperPort<IPPacket>`
* `IPPacket` message format used by this protocol
* `IPAddress` and IP address "138.253.39.2"
* `SubnetMask` a mask "255.255.255.0"
* `IPPrefix` an IP prefix "192.168.0.0/24"
* `PacketReceiver` interface for receiving packets
* `PacketDelegator` delegator for IP packets
* `PacketHandler` interface for packet handlers
* `PacketSender` interface for packet senders

* `IPFrameHandler` handles incoming ethernet frames
* `ARPUpdater` updates the ARP table
* `TTLDecrementor`  decrements the TTL of a packet
* `IPFragmentHandler` handles fragmented packet
  * `FragmentCollector` inner class to collect fragments together
* `EthernetPacketSender` sends packets, fragmenting if necessary
* `PacketFragmentor` fragments out bound packets if necessary.
* `IPPacketExtractor` extracts IP packets from ethernet frames.
* `TerminalPacketLogger` a handler that can be used to log packets.

![org.singsurf.jns3.network_layer class diagram](diagrams/week21_ip.png)

### Routing org.singsurf.jns3.network_layer.routing

Adds functionality for routing IP packets used by `RoutingDevice` classes.

* `RoutingProtocol` protocol that handles addressing using IP prefixes
* `RoutingHandler` forwards packets between the LAN and the WAN.
* `LanForwarder` forward packets addressed to the Local Area Network, 
* `NATTable` translates between public and private IP addresses.

![org.singsurf.jns3.network_layer.routing class diagram](diagrams/week21_routing.png)

### ICMP org.singsurf.jns3.network_layer.routing

Represents the Internet Control Message Protocol, providing error reporting and ping functionality.

* `ICMPProtocol` protocol for ICMP, provides the ping and traceroute commands, and factory methods for creating error messages.
* `ICMPMessage` container for ICMP messages
* `ICMPPacketReceiver` handles incoming IP packets and extracts the ICMP messages.
* `ICMPMessageHandler` interface of handles of ICMP messages
* `PingController` creates ping requests and handles replies and error messages
* `PingRequestHandler` handles ping request
* `ICMPMessageLogger` optional logger for ICMP messages.

![org.singsurf.jns3.network_layer.icmp class diagram](diagrams/week21_icmp.png)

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

### UDP

Models the User Datagram Protocol. Applications use a `UDPSocket` to send and receive messages.

* `UDPProtocol` protocol for this package, a `LowerAdapter<IPPacket>`, and `UpperSocketPort<UDPSocket,UDPDatagram>`.
* `UDPDatagram` container with two port numbers, used for transmission across the network.
  * `PseudoHeader` hold the IP address from the enclosing packet. Not sent in transmission.
* `UDPController` performs most of the logic for this class. Redirects inbound traffic to a socket based on port number/ip addresses.
* `UDPSocketFactory` provided to applications, allowing them to create sockets.
* `UDPSocket` applications and send and receive `SocketMessage` through the socket.

![org.singsurf.jns3.transport_layer.udp class diagram](diagrams/week21_udp.png)

### TCP

Models the Transmission Control Protocol, that ensures
reliable transmission.

* `TCPProtocol` protocol for this package, a `LowerAdapter<IPPacket>`, and `UpperSocketPort<UDPSocket,UDPDatagram>`.
* `TCPSegment` contain for sending data across the network. Has two port numbers and field for managing transmission.
  * `PseudoHeader` contains the IP addresses from enclusing packet.
* `TCPPacketHandler` handles incoming packets extracts the `TCPSegment`, and passes it the `SegmentReceiver`
* `SegmentReceiver` processes the segment and send it to the 
appropriate method in a `TransmissionControlBlock`
* `TransmissionControlBlock` manages the handshaking for TCP.
  * `State` state of handshaking sequence
  * `WaitingMessage` holds details for a message awaiting transmission
  * `SentMessage` details of last sent message, used for retransmission
* `TCPSocket` Used by applications to sends and received messages from the `TransmissionControlBlock`
  * `State` state of the socket.
* `TCPSocketFactory` creates `TCPSocket`

![org.singsurf.jns3.transport_layer.tcp class diagram](diagrams/week21_tcp.png)

## Applications

Applications use either the UDP or TCP protocols to send and receive messages through sockets.



## Visitors: org.singsurf.jns3.generic_protocol.visitors

A small package for visitor that can work with nested containers.

* `ProtocolVisitor<R>` an interface defining the method common to all visitors, each with a return type of `R`.
* `AbstractVisitor<R>` base class for implementations
* `ToStringVisitor` produces a string representation of a container and all its encapsulated containers.
* `ValidityChecker` check the validity of a container.
  * `Level` specifies the maximum depth to be checked.

Both visitors use the `R accept(ProtocolVisitor<R> visitor, T container)` method of a protocol, defined by the `LowerAdapter` and `LowerSocketAdapter` classes.

![org.singsurf.jns3.generic_protocol class diagram](diagrams/week21_visitors.png)
