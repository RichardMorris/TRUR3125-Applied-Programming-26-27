.:
total 32
-rwxrwxrwx 1 rich rich  2636 Dec  4 03:57 AbstractAddress.java
-rwxrwxrwx 1 rich rich   387 Dec 10 07:47 FileLoader.java
-rwxrwxrwx 1 rich rich  2983 Dec 13 14:44 GlobalWallClock.java
-rwxrwxrwx 1 rich rich  7102 Dec 29 10:21 Jns3Logger.java
-rwxrwxrwx 1 rich rich   549 Dec  7 05:11 Messages.java
drwxr-xr-x 1 rich rich  4096 Dec 29 10:21 application_layer
drwxrwxrwx 1 rich rich  4096 Dec 29 10:21 data_link_layer
drwxrwxrwx 1 rich rich  4096 Dec 29 10:21 generic_protocol
drwxrwxrwx 1 rich rich  4096 Dec 29 10:21 hardware
-rwxrwxrwx 1 rich rich  1971 Dec  7 05:11 messages.properties
drwxrwxrwx 1 rich rich  4096 Dec 29 10:21 network_layer
-rw-r--r-- 1 rich rich    90 Dec  4 04:35 package-info.java
drwxrwxrwx 1 rich rich  4096 Dec 29 10:21 physical_layer
drwxr-xr-x 1 rich rich  4096 Dec 29 10:21 transport_layer
-rw-r--r-- 1 rich rich     0 Dec 29 10:21 week20.ls
-rw-r--r-- 1 rich rich 11572 Dec 29 10:18 week21.ls

./application_layer:
total 8
-rwxrwxrwx 1 rich rich 5086 Dec 29 10:21 ChatApplication.java
drwxrwxrwx 1 rich rich 4096 Dec 29 10:21 dns
drwxrwxrwx 1 rich rich 4096 Dec 29 10:21 http
-rw-r--r-- 1 rich rich   87 Dec  4 04:35 package-info.java

./application_layer/dns:
total 72
-rwxrwxrwx 1 rich rich  1186 Dec  9 16:54 DNSLabel.java
-rwxrwxrwx 1 rich rich 28230 Dec 29 10:21 DNSMessage.java
-rwxrwxrwx 1 rich rich 16419 Dec 29 10:21 DNSProtocol.java
-rwxrwxrwx 1 rich rich  6742 Dec 29 10:21 DomainName.java
-rwxrwxrwx 1 rich rich  9970 Dec 29 10:21 ZoneTable.java
-rwxrwxrwx 1 rich rich    92 Dec 12 22:49 package-info.java

./application_layer/http:
total 20
-rwxrwxrwx 1 rich rich 6834 Dec 29 10:21 HTTPClient.java
-rwxrwxrwx 1 rich rich 8871 Dec 29 10:21 HTTPServer.java
-rwxrwxrwx 1 rich rich  101 Dec  7 05:11 package-info.java

./data_link_layer:
total 48
-rwxrwxrwx 1 rich rich 1144 Dec 29 10:21 BufferedFrameSender.java
-rwxrwxrwx 1 rich rich  453 Dec  4 04:46 ByteToFrameConverter.java
-rwxrwxrwx 1 rich rich  918 Dec 29 10:21 DefaultFrameHandler.java
-rwxrwxrwx 1 rich rich 6259 Dec  4 04:46 EthernetFrame.java
-rwxrwxrwx 1 rich rich 3470 Dec 29 10:21 EthernetProtocol.java
-rwxrwxrwx 1 rich rich 1738 Dec 29 10:21 FrameChecker.java
-rwxrwxrwx 1 rich rich  260 Dec 29 10:21 FrameDelegator.java
-rwxrwxrwx 1 rich rich  548 Dec 29 10:21 FrameHandler.java
-rwxrwxrwx 1 rich rich  296 Dec  4 04:43 FrameReceiver.java
-rwxrwxrwx 1 rich rich  286 Dec  4 04:41 FrameSender.java
-rw-r--r-- 1 rich rich 1541 Dec  4 04:35 MACAddress.java
-rwxrwxrwx 1 rich rich  178 Dec 29 10:21 MACAddressable.java
-rwxrwxrwx 1 rich rich 1045 Dec 29 10:21 MultiPortFrameReceiver.java
-rwxrwxrwx 1 rich rich 1619 Dec 29 10:21 MultiPortFrameSender.java
-rwxrwxrwx 1 rich rich 1583 Dec 29 10:21 MultiPortMapper.java
-rwxrwxrwx 1 rich rich 1053 Dec  4 04:44 PortMapper.java
drwxrwxrwx 1 rich rich 4096 Dec 29 10:21 arp
-rw-r--r-- 1 rich rich  254 Dec  4 04:35 package-info.java

./data_link_layer/arp:
total 24
-rwxrwxrwx 1 rich rich 5336 Dec 29 10:21 ARPController.java
-rwxrwxrwx 1 rich rich 1361 Dec 29 10:21 ARPForwarder.java
-rwxrwxrwx 1 rich rich 4827 Dec  4 04:46 ARPMessage.java
-rwxrwxrwx 1 rich rich 3316 Dec 29 10:21 ARPProtocol.java
-rwxrwxrwx 1 rich rich  157 Dec  4 04:44 package-info.java

./generic_protocol:
total 44
-rwxrwxrwx 1 rich rich  617 Dec  4 04:41 ByteConverter.java
-rwxrwxrwx 1 rich rich 1350 Dec 29 10:21 HandlerStatus.java
-rwxrwxrwx 1 rich rich 1896 Dec 29 10:21 LowerAdapter.java
-rwxrwxrwx 1 rich rich  409 Dec  4 04:44 LowerPhysicalAdapter.java
-rwxrwxrwx 1 rich rich 1407 Dec 29 10:21 LowerSocketAdapter.java
-rwxrwxrwx 1 rich rich  241 Dec 29 10:21 Protocol.java
-rwxrwxrwx 1 rich rich  852 Dec  4 04:46 ProtocolContainer.java
-rwxrwxrwx 1 rich rich 1476 Dec 29 10:21 ProtocolDelegator.java
-rwxrwxrwx 1 rich rich  748 Dec  4 04:41 ProtocolExtractor.java
-rwxrwxrwx 1 rich rich  502 Dec 29 10:21 ProtocolHandler.java
-rwxrwxrwx 1 rich rich  372 Dec  4 04:41 ProtocolReceiver.java
-rwxrwxrwx 1 rich rich  361 Dec  4 04:41 ProtocolSender.java
-rwxrwxrwx 1 rich rich 1417 Dec 29 10:21 ProtocolSocket.java
-rwxrwxrwx 1 rich rich 1856 Dec 29 10:21 ProtocolVisitor.java
-rwxrwxrwx 1 rich rich  425 Dec 29 10:21 SocketFactory.java
-rwxrwxrwx 1 rich rich  287 Dec  4 04:44 UpperPhysicalPort.java
-rwxrwxrwx 1 rich rich  898 Dec 29 10:21 UpperPort.java
-rwxrwxrwx 1 rich rich  780 Dec 29 10:21 UpperSocketPort.java
-rwxrwxrwx 1 rich rich  135 Dec  4 04:40 package-info.java
drwxrwxrwx 1 rich rich 4096 Dec 29 10:21 visitors

./generic_protocol/visitors:
total 20
-rwxrwxrwx 1 rich rich 2577 Dec 29 10:21 AbstractVisitor.java
-rwxrwxrwx 1 rich rich 7900 Dec 29 10:21 ToStringVisitor.java
-rwxrwxrwx 1 rich rich 5490 Dec 29 10:21 ValidityChecker.java
-rwxrwxrwx 1 rich rich   93 Dec  7 05:11 package-info.java

./hardware:
total 84
-rwxrwxrwx 1 rich rich   946 Dec 29 10:21 AddressableDevice.java
-rwxrwxrwx 1 rich rich 12295 Dec 29 10:21 DeviceFactory.java
-rwxrwxrwx 1 rich rich  1389 Dec 19 13:49 HomeRouter.java
-rw-r--r-- 1 rich rich   672 Dec  4 04:35 Hub.java
-rwxrwxrwx 1 rich rich  1033 Dec  7 12:35 ISP.java
-rwxrwxrwx 1 rich rich  1391 Dec 29 10:21 MultiPortDevice.java
-rwxrwxrwx 1 rich rich  1086 Dec 19 16:14 NameServer.java
-rwxrwxrwx 1 rich rich   174 Dec 29 10:21 NamedDevice.java
-rwxrwxrwx 1 rich rich  1713 Dec 29 10:21 PC.java
-rwxrwxrwx 1 rich rich  5464 Dec 29 10:21 PassthroughRouter.java
-rwxrwxrwx 1 rich rich  1493 Dec 29 10:21 Port.java
-rwxrwxrwx 1 rich rich   476 Dec 26 21:06 PrefixDevice.java
-rwxrwxrwx 1 rich rich  5803 Dec 29 10:21 ProtocolDevice.java
-rwxrwxrwx 1 rich rich  2099 Dec 29 10:21 RoutingDevice.java
-rwxrwxrwx 1 rich rich  2359 Dec 29 10:21 Switch.java
-rw-r--r-- 1 rich rich   179 Dec  4 04:35 Terminal.java
-rwxrwxrwx 1 rich rich  1093 Dec  4 04:44 TheInternet.java
-rwxrwxrwx 1 rich rich  1952 Dec 29 10:21 TickedYRouter.java
-rwxrwxrwx 1 rich rich  1598 Dec 29 10:21 YRouter.java
-rw-r--r-- 1 rich rich    91 Dec  4 04:35 package-info.java

./network_layer:
total 88
-rwxrwxrwx 1 rich rich  1219 Dec 29 10:21 ARPUpdater.java
-rwxrwxrwx 1 rich rich  1027 Dec 29 10:21 DefaultPacketHandler.java
-rwxrwxrwx 1 rich rich  6962 Dec 29 10:21 EthernetPacketSender.java
-rwxrwxrwx 1 rich rich  1527 Dec  7 05:11 IPAddress.java
-rwxrwxrwx 1 rich rich   158 Dec 29 10:21 IPAddressable.java
-rwxrwxrwx 1 rich rich  4900 Dec 29 10:21 IPFragmentHandler.java
-rwxrwxrwx 1 rich rich  1608 Dec 29 10:21 IPFrameHandler.java
-rwxrwxrwx 1 rich rich 11878 Dec  7 05:11 IPPacket.java
-rwxrwxrwx 1 rich rich   743 Dec  4 04:46 IPPacketExtractor.java
-rwxrwxrwx 1 rich rich  3180 Dec 13 23:24 IPPrefix.java
-rwxrwxrwx 1 rich rich  5299 Dec 29 10:21 IPProtocol.java
-rwxrwxrwx 1 rich rich  1285 Dec 29 10:21 LanForwarder.java
-rwxrwxrwx 1 rich rich 10298 Dec  4 03:57 OnesComplementNumber.java
-rwxrwxrwx 1 rich rich  2463 Dec  7 05:11 PacketFragmentor.java
-rwxrwxrwx 1 rich rich   227 Dec  4 04:44 PacketHandler.java
-rwxrwxrwx 1 rich rich   264 Dec  4 04:41 PacketReceiver.java
-rwxrwxrwx 1 rich rich   253 Dec  4 04:41 PacketSender.java
-rwxrwxrwx 1 rich rich  1582 Dec 13 23:30 SubnetMask.java
-rwxrwxrwx 1 rich rich  1163 Dec 29 10:21 TTLDecrementor.java
drwxrwxrwx 1 rich rich  4096 Dec 29 10:21 icmp
-rwxrwxrwx 1 rich rich   285 Dec  4 04:44 package-info.java
drwxrwxrwx 1 rich rich  4096 Dec 29 10:21 routing

./network_layer/icmp:
total 36
-rwxrwxrwx 1 rich rich 8592 Dec  7 05:11 ICMPMessage.java
-rwxrwxrwx 1 rich rich  239 Dec  4 04:41 ICMPMessageHandler.java
-rwxrwxrwx 1 rich rich  621 Dec 29 10:21 ICMPMessageLogger.java
-rwxrwxrwx 1 rich rich 1198 Dec 29 10:21 ICMPPacketReceiver.java
-rwxrwxrwx 1 rich rich 2599 Dec 29 10:21 ICMPProtocol.java
-rwxrwxrwx 1 rich rich 7744 Dec 29 10:21 PingController.java
-rwxrwxrwx 1 rich rich 2052 Dec 29 10:21 PingRequestHandler.java
-rw-r--r-- 1 rich rich  389 Dec  4 04:35 package-info.java

./network_layer/routing:
total 16
-rwxrwxrwx 1 rich rich  807 Dec  4 04:44 NATTable.java
-rwxrwxrwx 1 rich rich 2196 Dec 29 10:21 RoutingHandler.java
-rwxrwxrwx 1 rich rich 5679 Dec 29 10:21 RoutingProtocol.java
-rwxrwxrwx 1 rich rich  138 Dec  7 05:11 package-info.java

./physical_layer:
total 56
-rwxrwxrwx 1 rich rich  185 Dec  4 04:44 BlockingByteSender.java
-rwxrwxrwx 1 rich rich  214 Dec 29 10:21 BlockingConnection.java
-rwxrwxrwx 1 rich rich 1139 Dec 29 10:21 BlockingEndPoint.java
-rwxrwxrwx 1 rich rich 1129 Dec 29 10:21 BufferedConnection.java
-rwxrwxrwx 1 rich rich 1491 Dec 29 10:21 BufferedEndPoint.java
-rwxrwxrwx 1 rich rich  285 Dec  4 04:44 ByteReceiver.java
-rwxrwxrwx 1 rich rich  166 Dec  4 04:44 ByteSender.java
-rwxrwxrwx 1 rich rich 1057 Dec 29 10:21 CorruptedConnection.java
-rwxrwxrwx 1 rich rich  865 Dec 29 10:21 CountingConnection.java
-rwxrwxrwx 1 rich rich 2634 Dec 29 10:21 DelayNConnection.java
-rwxrwxrwx 1 rich rich 1198 Dec 29 10:21 FILOBufferedConnection.java
-rwxrwxrwx 1 rich rich 1365 Dec 29 10:21 HalfDuplexConnection.java
-rwxrwxrwx 1 rich rich  515 Dec 29 10:21 LossyConnection.java
-rwxrwxrwx 1 rich rich  202 Dec 29 10:21 MultiPortByteReceiver.java
-rwxrwxrwx 1 rich rich 2652 Dec 29 10:21 PhysicalConnection.java
-rwxrwxrwx 1 rich rich 1070 Dec 29 10:21 PhysicalEndPoint.java
-rwxrwxrwx 1 rich rich 1653 Dec 29 10:21 PhysicalProtocol.java
-rwxrwxrwx 1 rich rich  449 Dec 29 10:21 SimpleConnection.java
-rwxrwxrwx 1 rich rich 2274 Dec 29 10:21 ThreadedConnection.java
-rwxrwxrwx 1 rich rich 1512 Dec 29 10:21 ThrottledConnection.java
-rwxrwxrwx 1 rich rich 1559 Dec 29 10:21 TickedLossyConnection.java
-rwxrwxrwx 1 rich rich  168 Dec  4 04:44 package-info.java

./transport_layer:
total 8
-rwxrwxrwx 1 rich rich  700 Dec  7 05:11 AddressQuartet.java
-rwxrwxrwx 1 rich rich 4058 Dec 29 10:21 PolledSocket.java
-rwxrwxrwx 1 rich rich  150 Dec  7 05:11 PortAddr.java
drwxrwxrwx 1 rich rich 4096 Dec 29 10:21 dhcp
-rw-r--r-- 1 rich rich   87 Dec  4 04:35 package-info.java
drwxrwxrwx 1 rich rich 4096 Dec 29 10:21 tcp
drwxr-xr-x 1 rich rich 4096 Dec 29 10:21 udp

./transport_layer/dhcp:
total 44
-rwxrwxrwx 1 rich rich  1788 Dec 29 10:21 AckHandler.java
-rwxrwxrwx 1 rich rich 17161 Dec 29 10:21 DHCPMessage.java
-rwxrwxrwx 1 rich rich  5745 Dec 29 10:21 DHCPProtocol.java
-rwxrwxrwx 1 rich rich  2623 Dec 29 10:21 DiscoverHandler.java
-rwxrwxrwx 1 rich rich  3120 Dec 29 10:21 OfferHandler.java
-rwxrwxrwx 1 rich rich  2779 Dec 29 10:21 RequestHandler.java
-rwxrwxrwx 1 rich rich   284 Dec 29 10:21 package-info.java

./transport_layer/tcp:
total 64
-rwxrwxrwx 1 rich rich  3587 Dec 29 10:21 SegmentReceiver.java
-rwxrwxrwx 1 rich rich  2034 Dec 29 10:21 SocketMessage.java
-rwxrwxrwx 1 rich rich   736 Dec 29 10:21 TCPPacketHandler.java
-rwxrwxrwx 1 rich rich  9439 Dec 29 10:21 TCPProtocol.java
-rwxrwxrwx 1 rich rich  9673 Dec 24 19:49 TCPSegment.java
-rwxrwxrwx 1 rich rich  5773 Dec 29 10:21 TCPSocket.java
-rwxrwxrwx 1 rich rich   695 Dec 29 10:21 TCPSocketFactory.java
-rwxrwxrwx 1 rich rich 14527 Dec 29 10:21 TransmissionControlBlock.java
-rwxrwxrwx 1 rich rich    99 Dec  7 05:11 package-info.java

./transport_layer/udp:
total 32
-rwxrwxrwx 1 rich rich 3138 Dec 29 10:21 DatagramSocket.java
-rwxrwxrwx 1 rich rich 5681 Dec 29 10:21 UDPController.java
-rwxrwxrwx 1 rich rich 9762 Dec 19 21:02 UDPDatagram.java
-rwxrwxrwx 1 rich rich 3403 Dec 29 10:21 UDPProtocol.java
-rwxrwxrwx 1 rich rich  803 Dec 29 10:21 UDPSocketFactory.java
-rwxrwxrwx 1 rich rich  161 Dec  4 04:44 package-info.java
