# week 19 - Transmission Control Protocol

## User Story

As new user of the WWW in the mid 1990's I want
reliable transmission across the internet
so that other users can see my personal website
and read the text in the right order.

## Acceptance Criteria

Scenario: Server Startup

* Given: A network of two PC's one with and HTTP client and the other with a HTTP server connected with a BufferedConnection
* When: PC2 HTTP server is started
* Then: It create a TCPSocket bound to its local IP and port 80
* Then: it set to `listen()`awaiting incoming connections

Scenario: Handshake for new request

* Given: A network of two PC's one with and HTTP client and the other with a HTTP server connected with a BufferedConnection
* And: PC2 HTTP server is started
* When: PC1 requests a small webpage from PC2's IP address
* Then: PC1  HTTP Client creates a socket
* Then: the socket `connect` to PC2 IP address and port 80.
* Then: PC1 create a GET request
* Then: PC1 sends the request to the IPProtocol
* Then: The IPProtocol creates a `TransmissionControlBlock` and sets
  * `initialSeqNum` to a random sequence number `x`
  * `relSeqNum` to 0
  * `nextSeqNum` to 1
  * `state` to SYN_SENT
* Then: the block send a SYS message with seq-num `x` and ack-num `0`
* When: PC2 receive the SYN message
* Then: Its IPProtocol creates a `TransmissionControlBlock` and sets
  * `initialSeqNum` to a random number `y`
  * `relSeqNum` to 0
  * `remoteInitialSeqNum` to `x`
  * `remoteRelSeqNum` to 1 (has received one segmented the SYN)
  * `state` to SYN_RECEIVED
* Then: PC2's block responds with a SYS-ACK message with seq-num `y` and ack-num `x+1`
* When: PC1 receives the SYN-ACK it sets
  * `relSeqNum` to 1, as its successfully had an acknowledge number
  * `remoteInitialSeqNum` to `y`
  * `remoteRelSeqNum` to 1, has received one segmented the SYN-ACK
  * `state` to ESTABLISHED
* Then: the PC1's block responds with a ACK message with seq-num `x+1` and ack-num `y+1`
* When: PC2 receives the ACK it sets
  * `relSeqNum` to 1, as its SYN-ACK has been acknowledged
  * `state` to ESTABLISHED

The handshake sequence can be summarised as

| Client state | Server State | Out bound   | In bound      | CI | CR | SI | SR |
| ------------ | ------------ | ------------| --------------|----|----|----|----|
|              | Listening    |             |               |    |    |    |    |
| SYN_SENT     | Listening    | SYN x 0     |               |  x |  0 |    |    |
| SYN_SENT     | SYN_RECEIVED |             | SYN_ACK y x+1 |  x |  0 |  y |  0 |
| ESTABLISHED  | SYN_RECEIVED | ACK x+1 y+1 |               |  x |  1 |  y |  0 |
| ESTABLISHED  | ESTABLISHED  |             |               |  x |  1 |  y |  1 |

* CI is client's initial sequence number
* CR is client's relative sequence number
* SI is server's initial sequence number
* SR is server's relative sequence number

At the end of the sequence the client and server's view of each others sequence number should match.

Scenario: Sending the request

* Given: A network of two PC's one with and HTTP client and the other with a HTTP server connected with a BufferedConnection
* And: PC2 HTTP server is started
* When: PC1 requests a small webpage from PC2's IP address
* Then: PC1 creates a GET request header
* Then: PC1  HTTP Client creates a socket connected to PC2 IP address and port 80.
* Then: The TCP Handshake is completed.
* When: the next tick is received
* Then: an HTTP request is sent inside a TCP segment
* Then: PC2 receive the request
* Then: PC2 sends and ACK with the ack number increased by the length of the request
* And: The request is passed to the HTTP server through its listening socket
* Then: The HTTP server parses the request
* Then: The it generates an 200 OK responses
* Then: a new socket is created with `accept`
* Then: the response is sent through the socket
* Then: the response is queued by the TCP protocol using the next sequence number
* When: the next tick is received
* Then: then transmission control block, checks the messages against its current sequence number.
* When: They match a PSH TCPSegment is created and send to PC1
* Then: PC1 receive the TCPSegment
* Then: PC1 sends an ACK message with its updated sequence number
* And: The content is extracted and sent through the socket to the HTTP client
* When: The client has received a compete response matching the content length
* Then: It stores the page for later retrieval.

Scenario: Closing sequence

* Given: A network of two PC's one with and HTTP client and the other with a HTTP server connected with a BufferedConnection
* And: PC1 has sent a GET request
* And: PC2 has acknowledged the get request
* And: PC2 has sent a 200 OK response
* When: PC1 has received a complete response, matching the content-length
  * Then: PC1's HTTPClient, calls `close` on the socket.
  * Then: PC1 TCB sets it's state to FIN_WAIT1
  * Then: PC1 send a FIN message to PC2
* When: PC2 TCB received the FIN
  * Then: PC2 TCB's state is set to CLOSE_WAIT
  * Then: the matching socket is set to CLOSING
* When: PC2 HTTP server receives the next tick
  * Then: The socket is found to be closing
  * Then: The socket is removed from the servers list
  * Then: close() is called on the socket
  * Then: PC2's TCPProtocol `close(TCPSocket)` method unlinks the socket.
  * Then: The socket's state is set to CLOSED
  * Then: PC2 send a FIN-ACK message.
* When: PC1's TCB receives the FIN-ACK
  * Then: The TCB's state is set to TIME_WAIT
  * Then: The last ACK is sent to PC2
  * Then: `finished()` is called on PC1's TCPProtocol
  * Then: The socket is removed from the protocol's bindings
  * Then: The socket's state is set to CLOSED.
  * Then: The TCB is removed from the protocol
* When: PC1's HTTP client receives a tick
  * Then: it removes the closed socket from it list
* When: PC2 receives the last ACK
  * Then: the TCB is removed from the IP protocol.
*Finally:
  * The page has been received by PC's HTTP client
  * The socket has been removed from the HTTP client
  * The socket has been removed from the PC1's IPProtocol
  * The TCB has been removed from PC1's IProtocol
  * The socket has been removed from the HTTP Server
  * The socket has been removed from the PC2's IPProtocol
  * The TCB has been removed from PC2's IProtocol

Scenario: Large web page request, with a window size roughly three times the max fragment size

* Given: A network of two PC's one with and HTTP client and the other with a HTTP server connected with a BufferedConnection, and a window size of 2048
* When: PC1 request a large page
  * Then: PC2 receives the request
  * Then: PC2 replies with a 200 OK response of about 6000 bytes
  * Then: Then message is split into segments
  * Then: The first segment is sent with PSH-ACK
  * Then: PC2's IP Protocol breaks the segment into fragments and sends them
* When: PC1's IP Protocol receives the fragments and reassembles the first segment
  * Then: PC1's TCB sends an ACK for the first segment.
  * Then: PC1's HTTP client receives the first part of the response, and stores it.
* When: PC2's TCB receives the ACK
  * Then: It sends the next segment
* When: PC1's HTTP client receive a complete message
  * Then: It checks the size of the body against the Content-length
  * Then: It starts the shut down procedure.

Scenario: large webpage, through a network that delays some frames

* Given: A network of two PC's with two TickedYRouter linked with a simple connection and a buffered connection.
* When: PC1 requests a large page
* Then: PC2 receives the request and replies with a large message broken into segments
* Then: Segments are received in order, although some may be delayed.

## Specification

1. The Transmission Control Protocol is transport layer protocol
    * Its protocol number is 0x06
    * It provides reliable, ordered, and error-checked delivery of a stream of octets (bytes) between applications running on hosts communicating via an IP network.

2. A `TCPSegment` is contained inside an `IPPacket`
    * Its header contains
        * Source Port: 2 bytes
        * Destination Port: 2 bytes
        * Sequence Number: 4 bytes
        * Acknowledgement Number: 4 bytes
        * Data Offset: 4 bits, size of header in 4 byte words, minimum value 5.
        * Reserved: 4 bits, unused 0.
        * Flags: 8 bit
            * CWR, Congestion window reduced: unused, 0
            * ECN, ECN-Echo: unused, 0
            * URG, Urgent: unused 0
            * ACK, Acknowledgment field is significant: 0 for initial SYN, 1 for subsequent packages.
            * PSH, Push function: set after handshake when data is transmitted.
            * RST, Reset connection: unused? 0
            * SYN, Synchronize sequence numbers: set in first and second stage in handshake
            * FIN, Finished transmission.
        * Window: 2 byte, preferred size for receiving machine, unused
        * Checksum: 2 byte, (sender MUST set it and receiver MUST check it)
        * Urgent Pointer: 2 byte unused
        * Options: variable size, unused
    * The checksum is calculate using a pseudo-header
        * Source IP: 4 bytes
        * Dest IP: 4 bytes
        * Zero's: 1 bytes
        * Protocol number: 1 byte
        * TCP length: 2 bytes

    ![TCP Segments](diagrams/week19_segments.png)

3. An `HTTP GET Request` is an ASCII text encapsulated in a TCPDatagram.
    * The src port is 12345, the dest port is 80
    * The content is

        ```text
        GET /index.html HTTP/0.1
        User-Agent: HTTPClient/0.1
        Accept: text/html
        ```

4. An `HTTP Response` is is an ASCII text encapsulated in (multiple) TCP Datagrams.
    * The src port is 80, the dest port is an assigned private port.
    * The content is

        ```text
        HTTP/0.1 200 OK
        Date: Fri, 20 Nov 2026 12:55:02 GMT
        Server: HTTPServer/0.1
        Transfer-Encoding: chunked
        Content-Type: text/html; charset=ASCII
        
        <html>
        <head>
        <title>Home Page</title>
        </head>
        <body>
        ...
        </body>
        </html>
        ```

    * Lines endings are Windows style `\r\n`.

5. The `TCPProtocol`
    * Is an `LowerAdapter<IPPacket>`
    * It is an `UpperSocketPort<TCPDatagram>`
    * It has a `TCPPacketHandler` which
        * that matches incoming packets
        * extract an `TCPDatagram`
        * passes it to an internal set of `ProtocolHandler<TCPDatagram>`.
    * There is a receiver-state associated with each source IP: Close, Listen, SynRec, Established, CloseWait, LastAck.
    * There is a sender-state for each dest IP: Closed, SynSent, Established, FinWait1, FinWait2, TimeWait.
    * Has a `startSyn` method of the sender
        * Changes sender-state to `SynSent`,
        * Calculate it's sequence number
        * Sends a SYN message
    * `SYNHandler` handles the first step in the handshake by the receive
        * Changes receiver-state to `SynRec`
        * Calculates the acknowledge number.
        * Sends a SYN/ACK message
    * `SYN_ACKHandler` handles the second step of the handshake.
        * Changes sender-state to `Established`
        * Sends an ACK message.
        * Chunks the data
        * Stores the chunks and its the total length
        * Queues chunks for later sending, one chunk sent per tick.
    * `ACKHandler` handles the third step in handshake.
        * Changes receiver-state to `Established`
    * `PushSender` on tick, sends the next chunk.
        * Has ACK field set,
    * `PUSHHandler` handles incoming data with the PUSH,ACK flags.

6. An `HTTPServer` is a `LowerSocketAdapter<TCPDatagram>`
    * It has a handler that checks the message is a GET requests.

7. A `TCPSocket` follows the pattern uses by Berkley Sockets [socket(7) man page](https://man7.org/linux/man-pages/man7/socket.7.html).
    * They are created using the `TCPSocketFactory`, equivalent to creating Socket with `socket(AF_INET, SOCK_STREAM,  IPPROTO_TCP)`. They can be configured in various ways
    * For out going connections
        * `connect(IPAddress remoteIP, short remotePort)` set the socket to connect to a remote port and address, they are assigned a local private port.
        * Private addresses are in the range 49152 to 65535.
    * For servers waiting for connections from unknown remote machines.
        * `bind(IPAddress localIP, short localPort)` assign local address.
        * `listen()` puts the socket in listening state
        * `accept(IPAddress remoteIP, short remotePort)` creates a new socket for communication with the remote machine.

Summary of socket creation.

1. Creation of server socket on PC2 with IP 192.168.0.1
2. Creation of client socket on PC1 with IP 192.168.0.2
3. Creation of private socket on PC2 to reply to PC1

| No | Dev | Method       | Local IP | Local Port | Remote IP | Remote Port |
|----|-----|--------------|----------|------------|-----------|-------------|
|  1 | PC2 | createSocket |          |            |           |             |
|  1 | PC2 | bind         | 192...2  |         80 |           |             |
|  1 | PC2 | listen       | 192...2  |         80 | 0...0     |           0 |
|  2 | PC1 | createSocket |          |            |           |             |
|  2 | PC1 | connect      | 192...1  |      49152 | 192...2   |          80 |
|  3 | PC2 | accept       | 192...2  |         80 | 192...1   |       49152 |

## Class Diagram

![class diagram](diagrams/week19.png)
