# Milestone 1 : TCP/IP release

With a public milestone release, we want to have a reasonably stable API,
with compete documentation, and fix issues


## User Stories

As a Wikipedia web master I want to use range blocks to restrict access
to the beta cluster so that the site is protected from attacks. (Moved to week 21)

As a Wikipedia developer I want to have a fixed IP address for my PC
so that I can access the page `http://en.wikipedia.beta.wmcloud.org/wiki/Main_Page`
without the request being blocked.  (Moved to week 21)



Common setup:

1. PC1 connected to HomeRouter1
2. PC2 connected to HomeRouter1
3. HomeRouter1 connected to ISP1
4. ISP1 with static IP 78.144.1.1 and DNS recursor 78.144.1.2
5. TheInternet with IP 195.66.226.16 and Root Name Server 195.66.226.2
6. .org TLD nameserver 199.19.56.1
7. wikipedia.org name server

* 78.144.1.1 - Talk-Talk ISP (ae50-ner001.thw.as13285.net)
* 185.15.59.240 - en.wikipedia.org
* 185.15.56.36  - meta.wikimedia.beta.wmcloud.org
* 89.240.225.42 - Assigned Fixed IP (not the real one!)


Scenario: allocation of a fixed IP

* Given: A PC connected to a HomeRouter connected to an ISP.
* When: The HomeRouter is switched on
* Then: it uses DHCP to query the ISP for its public IP address.
* Then: the ISP DHCP server replies with `89.240.225.42` the allocated fixed IP address.
* Then: The HomeRouter stores the address as the public IP for all outbound traffic

## Definitions of Done

See [Week18] for where the DoD is updated.

1. Final DoD

    * All tests pass
    * The's Weeks documentation is complete
      * Has a User Story
      * Has an acceptance criteria
      * Has a specification section
      * Has design notes or comments on week
      * If necessary has a packet layout diagram
      * Has a class diagram with new classes introduced this week.
      * No markdown/spelling warnings
      * A reference section
      * Up to date class diagram for each package.
    * Main readme has a link to this week.
    * Coverage report is run
      * Unused methods reviewed and removed
        * Simple getters excluded
        * Error reporting code are excluded
      * Coverage in the 95+ % range.
      * JavaDoc is added for each new class
        * Public and protected methods should have JavaDoc
        * Simple getters need not have JavaDoc
        * The @since tag should be used.
        * Links to RFC's should be included.
      * JavaDoc should complete without error.

Refactoring aims:

* Reduce number of stake frames use to send and receive messages.
* Eliminate classes and interfaces which add little value
* Address several issues.
  * Simplification of Ethernet Protocol. #41
  * Convert UDP to use a similar system to TCP #35
  * Configuring logging sensitivity. #22
  * DNS enhancement #37
  * Routers use socket for transmission #36
  * UDP checksums #33
  * Generic inference #19
* Have two examples applications for TCP identifying common functionality
* [Rectification of names](https://en.wikipedia.org/wiki/Rectification_of_names)

  > When Confucius was asked what he would do if he was a governor, he said he would "rectify the names" to make words correspond to reality.

## Overview documentation

Includes outline of the main packages and their purpose.

## Complete system

Include a second example for TCP: a `discuss` program for point to point reliable chats `InputStream` an `OutputStream`.

## Major changes

1. Split `connections` into their own package
2. Separates One's complement table generators an octal dump from the logger into a new `Jns3Util` class.
3. Move `dhcp` package from transport layer to application layer
4. Combine `BufferedFrameSender.java` and `MultiPortFrameSender` into a single class `MultiBufferFrameSender`, reducing out bound stake frames by one.
5. Simplify the `HandlerStatus` now an enum inside `ProtocolHandler`. Handlers report errors themselves via it's protocol.
6. Rework logging. 
    * `Protocol` now has default methods `logError(String message)` etc. which adds the protocols name
    * Components call the Protocol logging method.
    * Logging sensitivity for each protocol can be configures using a `setLogLevel` method.
    * Logging for a particular protocol can be set with 
    `setLogLevel(Class<T> cl, LogLevel level)`
    * Logging for all devices can be set via the `DeviceFactory`
    * Static `LOG_MESSAGES` fields have been dropped.
7. The `DeviceFactory` maintains a list of all devices created.
8. Protocols register themselves with the device on construction. The `Protocol` base class constructor has an extra `ProtocolDevice` field to achieve this.
9. `BlockingEndPoint` now records its port number, eliminating the need for an anonymous class, and reducing the number of inbound stake frames by one.
10. `ProtocolSocket`, `SocketFactory`, `SocketMessage` moved to the `transport_layer` class.
11. UDP reworked to use the same socket mechanism as TCP.
12. All type of socket now transmit `SocketMessage`
and `PolledSocket` is no longer generic.
13. Functionality for sockets pulled up to `PolledSocket`
14. ProtocolVisitor moved to the `generic_protocol/visitors` package.
15. `PassthroughRouter` dropped, no longer used.
16. `TickedYRouter` now a sub-class of `YRouter`.
17. Drop `NamedDevice`, `IPAddressable` and `MACAddressable` interfaces.
18. `AddressableDevice` now has three methods `getName()`, `getIPAddress()`, `getMACAddress()`
19. Drop `finalise()` from upper port.
20. Add type parameter `S` for the type of socket to `UpperSocketPort` and `LowerSocketAdapter`.
21. Drop `name` field and getter from sockets.
22. Drop setters from sockets.
23. Rename `DatagramSocket` to `UDPSocket`
24. Create a `PacketDelegator` class
25. Move `OnesComplementNumber` to `jns3` package.
26. Replace setters for `IPPacket` with clone methods.
27. Drop the inner class `TaggedQueue` from `EthernetPacketSender`
28. Move factory methods for ICMP to the Protocol.
29. ICMP error messages use the maximum amount of data.
30. ICMP to-short and param problems factories.
31. better handling of ICMP in `ToStringVisitor`
32. Drop setters for `TCPSegment` flags.
33. UDP Datagram now has all fields final. Replace `toIPPacket()` with `UDPDatagram cloneWithNewIPs(srcIP, destIP)` and packet constructor, so checksum is not altered.
34. Each `TransmissionControlBlock` has it's own window size.
