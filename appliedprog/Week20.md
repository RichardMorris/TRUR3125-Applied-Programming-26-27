# DNS and a restricted webserver

## User Story

As a Wikipedia web master I want to use range blocks to restrict access
to the beta cluster so that the site is protected from attacks.

As a Wikipedia developer I want to have a fixed IP address for my PC
so that I can access the page `http://en.wikipedia.beta.wmcloud.org/wiki/Main_Page`
without the request being blocked.

As a regular user of the internet I want to access the wikipedia page
`https://en.wikipedia.org/wiki/Domain_Name_System` from any IP address

## Acceptance Criteria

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

Scenario: DNS lookup to router

* Given: A PC connected to a HomeRouter
* And: the router has a table entry for wikipedia
* When: PC1 requests the IP for en.wikipedia.org
* Then: PC1 creates a DNSMessage with the query
* Then: The pc create a socket with a private local port, and remote port 53
* Then: router receives the query
* When: the host name is known
* Then: the router constructs an answer.
* Then: the router sends the answer using address from question
* Then: the pc receives the answer and stores the host name and IP in its cache

Scenario: DNS lookup to ISP

* Given: A PC connected to a HomeRouter to an ISP
* And: the ISP has a table entry for en.wikipedia.org
* When: PC1 requests the IP for en.wikipedia.org
* Then: router receives the query
* When: the host name is unknown
* Then: the router forward the query to the ISP using a new connected socket
* Then: the ISP receives the query
* Then: the ISP constructs an answer.
* Then: the router sends the answer using address from question
* Then: the pc receives the answer and stores the host name and IP in its cache

Scenario: DNS lookup for unknown domain

* Given: a PC connected to a HomeRouter connected to an ISP 78.144.1.1 - Talk-Talk ISP (ae50-ner001.thw.as13285.net)
* And: A Root Name Sever at `a.root-servers.net` `198.41.0.4`
  * `authority: org 172800 NS v0n3.pir-ns.org`
  * `additional: v0n3.pir-ns.org 172800 A 199.19.57.1`
* And: A Top Level Domain Name server for `*.org` at `v0n3.pir-ns.org`  `199.19.57.1`
  * `authority: wikipedia.org 3600 NS ns1.wikimedia.org`
  * `additional: ns1.wikimedia.org 3600 A 208.80.153.231`
* And: An Authoritative Name server for `*.wikipedia.org`, `*.wmcloud.org`, `*.wikimedia.org` at `ns1.wikimedia.org` `208.80.153.231` with records
  * `answer: en.wikipedia.org 86400 CNAME dyna.wikimedia.org`
  * `answer: dyna.wikimedia.org 180 A 185.15.59.224`
  * `answer: meta.wikimedia.beta.wmcloud.org 3600 A 185.15.56.36`
* And: the ISP and all nameservers connected to TheInternet.
* When: PC1 requests the IP for `en.wikipedia.org`
* Then: PC1 sends the request to the HomeRouter
* Then: The HomeRouter forwards the request to the ISP
* Then: The ISP sends a request to the Root Name Server
* Then: The Root server replies with
  * `authority: org 172800 NS v0n3.pir-ns.org`
  * `additional: v0n3.pir-ns.org 172800 A 199.19.57.1`
* When: The ISP receives reply
* Then: The ISP sends a request to the TLD server
* Then: The server replies with
  * `authority: wikipedia.org 3600 NS ns1.wikimedia.org`
  * `additional: ns1.wikimedia.org 3600 A 208.80.153.231`
* When: The ISP receives reply
* Then: The ISP sends a request to the authoritative server
* Then: The server replies with
  * `answer: en.wikipedia.org 86400 CNAME dyna.wikimedia.org`
* When: The ISP receives reply
* Then: The ISP sends a request for `dyna.wikimedia.org` to the authoritative server
* Then: The server replies with an authoritative answer
  * `answer: dyna.wikimedia.org 180 A 185.15.59.224`
* When: The ISP receives reply
* Then: It forward the reply to the HomeRouter
* Then: The HomeRouter forwards the reply to the PC
* When: The PC receives the reply, it stores the reply in their cache
* And: ISP and HomeRouter also store results they have receives

## Zone Files

Root Zone

```zone
$ORIGIN .
#                   TTL     CLS TYP primary-NS          email nstld@ver...      serial-num rfrsh retry expire minttl
.                    86400  IN  SOA a.root-servers.net. nstld.verisign-grs.com. 2026120902  1800   900 604800 86400
.                   518400  IN  NS  a.root-servers.net.
a.root-servers.net. 518400  IN  A   198.41.0.4
org.                172800  IN  NS  v0n0.pir-ns.org.
v0n3.pir-ns.org.    172800  IN  A   199.19.57.1
```

Search for *.org NS only matches org

.org TLD zone

```zone
$ORIGIN org.
org.                3600    IN  SOA v0n0.pir-ns.org. hostmaster.donuts.email. 1796882233 7200 900 1209600 3600
org.                172800  IN  NS  v0n0.pir-ns.org.
v0n3.pir-ns.org.    172800  IN  A   199.19.57.1
wikipedia.org.      3600    IN  NS  ns0.wikimedia.org.
wikimedia.org.      3600    IN  NS  ns0.wikimedia.org.
wmcloud.org.        3600    IN  NS  ns0.wikimedia.org.
ns0.wikimedia.org.  3600    IN  A   208.80.154.238
```

Search for wikipedia.org NS only match wikipedia.org.

wikimedia.org zone of authority

```zone
$ORIGIN wikimedia.org.
wikimedia.org.      600     IN  SOA   ns0.wikimedia.org. hostmaster.wikimedia.org. 2026120914 43200 7200 1209600 600
ns0.wikimedia.org.  3600    IN  A   208.80.154.238
wikimedia.org.      3600    IN  NS  ns0.wikimedia.org.
dyna.wikimedia.org  180     IN  A     185.15.59.224`
$ORIGIN wikipedia.org.
wikipedia.org.      3600    IN  NS  ns0.wikimedia.org.
en.wikipedia.org.   86400   IN  CNAME dyna.wikimedia.org.
$ORIGIN wmcloud.org.
wmcloud.org.        3600    IN  NS  ns0.wikimedia.org.
meta.wikimedia.beta.wmcloud.org. 3600 IN A 185.15.56.36`
```

## Specification

1. A `DNSLabel` represents part of an address like `en`, `wikipedia`, `org`
    * `toBytes()` returns
        * A 1 byte length
        * The bytes of the String

2. A `DomainName` is address like `en.wikipedia.org`
    * It can be constructed using the static method `fromString(String)`.
    * Each label must
        * Start with a upper or lowercase letter
        * Ends with an upper or lowercase letter or digit
        * Contains upper or lowercase letter or digit or hyphen.
    * `fromString(String)` returns null and logs an error if
        * The string is >= 255 bytes
        * If it does not match `[A-Za-z.-]*`
        * Any label does not match
    * It has a regexp pattern
        * `[a-zA-Z]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(\\.[a-zA-Z]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*`
        * i.e. PART or PART DOT PART or PART DOT PART DOT PART etc. `<<PART>>(\\.<<PART>>)*`
        * each PART starts with a letter `[a-zA-Z]`
        * is optionally followed by `(...)?`
        * between 0 and 61 letters numbers or underscores `[a-zA-Z0-9-]{0,61}`
        * ends with a letter or number `[a-zA-Z0-9]`
    * It has a list of `DNSLabel` objects, with the TLD last.

3. A `DNSMessage` is a `ProtocolContainer`
    * `Transaction ID`: 2 bytes, random generated
    * `Flags`: 2 bytes:
        * `QR`: 1 bit, 0 for query, 1 for response
        * `OPCODE`: 4 bits, QUERY (standard query, 0), IQUERY (inverse query, 1), or STATUS (server status request, 2).
        * `AA`: 1 bit, whether this is an Authoritative Answer
        * `TC`: 1 bit, whether response is truncated, 0.
        * `RD`: 1 bit, Recursion Desired
        * `RA`: 1 bit, Recursion Available
        * `Z`: 1 bit, 0. Reserved for future use
        * `AD`: 1 bit, Authentic Data
        * `CD`: 1 bit, Checking Disabled
        * `RCODE`: 4 bits, Response code, can be NOERROR (0), FORMERR (1, Format error), SERVFAIL (2), NXDOMAIN (3, Nonexistent domain)
    * `numQst`: 2 bytes, Number of Questions.
    * `numAns`: 2 byte, Number of Answers.
    * `numAuth`: 2 byte, Number of Authority Resource Records.
    * `numAdd`: 2 byte, Number of Additional Resource Records.
    * 1 or more `Question` records
    * 0 or more `Answer` records - each is a `Response` object
    * 0 or more `Authority` records - each is a `Response` object
    * 0 or more `Additional` records - each is a `Response` object

4. A `Question` has
    * A `DomainName`
    * A `type` 2 byte: one of `A(1)`, `NS(2)`, `CNAME(5)`
    * A `class` 2 byte: always `CLASS_IN(1)`
5. An `Response` has
    * A `DomainName`
    * A `type` 2 byte: one of `A(1)`, `NS(2)`, `CNAME(5)`
    * A `class` 2 byte: always `CLASS_IN(1)`
    * A `ttl` 4 byte: time to live in seconds
    * An `rdlength()` methods returning the length of the response data
    * An `byte[] rdbyte()` method returning the length of the response data
    * An `IPAddress ip()` method returning the response data as an IP Address, only for A records, null otherwise.
    * An `DomainName rname()` method return the response as a domain name, only for CNAME ans NS records, null otherwise.

![dns message](diagrams/week20_dns_message.png)

## Reworking UDP

The previous version of the UDP protocol didn't have an implementation compatible with the Berkley socket API: the `bind` method used the remote port/address rather than local port and addresses. UDP has two kinds of sockets: connected and unconnected. Connected sockets have 4 parameters: local IP, local port, remote IP, remote port. They can use either use a specified local IP/port if `bind` is called before `connect` or have an ephemeral private port assigned. Unconnected sockets have just two parameter: the local IP, local port, these are used by servers to listen to any incoming traffic. The local address can be set to the any address 0.0.0.0 to receive traffic sent to broadcast addresses 255.255.255.255 (local network) or 192.168.1.255 (broadcast for the 192.168.1.0/24 network).

Summary of UDP Socket usage

1. Private Chat Socket (only accepts matching quartet)
2. Public Chat Socket (matches anything on port 42)
3. DNS client with private port (accepts responses with matching quartet)
4. DNS server (matches inbound traffic, responses send using datagram info)
5. DHCP client

| No | Dev | App  | Method       | Local IP | Local Port | Remote IP | Remote Port |
|----|-----|------|--------------|----------|------------|-----------|-------------|
|  1 | PC1 | CHAT | createSocket |          |            |           |             |
|  1 | PC1 | CHAT | bind         | 192...1  |         41 |           |             |
|  1 | PC1 | CHAT | connect      | 192...1  |         41 | 192...2   |          41 |
|  2 | PC1 | CHAT | createSocket |          |            |           |             |
|  2 | PC1 | CHAT | bind         |   0...0  |         42 |           |             |
|  3 | PC1 | DNS  | createSocket |          |            |           |             |
|  3 | PC1 | DNS  | connect      | 192...1  |      54321 | 192...2   |          53 |
|  4 | HR1 | DNS  | createSocket |          |            |           |             |
|  4 | HR1 | DNS  | bind         |   0...0  |         53 |           |             |
|  5 | PC1 | DHCP | createSocket |          |            |           |             |
|  2 | PC1 | DHCP | bind         |   0...0  |         68 |           |             |
|  5 | PC1 | DHCP | connect      |   0...0  |         68 | 255...255 |          67 |
|  6 | HR1 | DHCP | createSocket |          |            |           |             |
|  6 | HR1 | DHCP | bind         |   0...0  |         67 |           |             |

Bind(socket)

1. Add the socket to bindings

Lookup procedure

1. Finds the table for the local port from DestPort of datagram
2. Loop through sockets bound to port
3. Test local IP matches, either exactly or the wild card
4. If remote IP set, check IP and port match

## References

* [Beej's Guide to Network Programming](https://beej.us/guide/bgnet/html/split/index.html)
* [Everything you ever wanted to know about UDP sockets but were afraid to ask, part 1](https://blog.cloudflare.com/everything-you-ever-wanted-to-know-about-udp-sockets-but-were-afraid-to-ask-part-1/)
Marek Majkowski, Cloudflare 2021
* [text](https://developerhelp.microchip.com/xwiki/bin/view/applications/tcp-ip/communication-example/)
* [djbdns](https://cr.yp.to/djbdns.html) a linux set of command line tools for dns queries.
D. J. Bernstein.
* [RFC section for Zone Files](https://www.rfc-editor.org/info/rfc1035/#section-5)
