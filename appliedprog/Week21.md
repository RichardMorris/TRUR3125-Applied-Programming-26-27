# Milestone 1 : TCP/IP release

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
    * Main readme has a link to this week.
    * Coverage report is run
      * Unused methods reviewed and removed
        * Simple getters excluded
        * Error reporting code are excluded
      * Coverage in the 90+ % range.
      * JavaDoc is added for each new class
        * Public and protected methods should have JavaDoc
        * Simple getters need not have JavaDoc
        * The @since tag should be used.
        * Links to RFC's should be included.
      * JavaDoc should complete without error.

## Overview documentation

Includes outline of the main packages and their purpose.

## Complete system

Include a second example for TCP: a `discuss` program for point to point reliable chats `InputStream` an `OutputStream`.
