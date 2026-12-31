# Design Patterns

Several Design Patterns have been used
in the design of this simulator.

## Creational Patterns

1. **Factory Method**, used by the DeviceFactory to create and initialise many types of device.
2. **Static factories**, use in many protocols to create messages of various types
3. **Abstract Factory**, the `SocketFactory`
is a generic version of the abstract factory pattern, with the UDP and TCP protocols providing concrete implementations.
4. **Singleton** The `Jns3Logger` and `GlobalWallClock` are singletons.
5. **Prototype** `IPPacket` has three `clone` methods that create modified copies of a packet.

## Structural patterns

1. **Facade**, PCs and other devices are facades to the protocol stack. Each Protocol class is a Facade to the classes that implement the protocol.
2. **Bridge** The various `ProtocolDevice` class provide a set of Abstractions to devices that can send and receive messages and offer service. The various protocols provide implementations for these methods.
3. **Composite** protocols work as a tree structure

## Behavioural patterns

1. **Strategy** The `PhysicalConnection`
defines the strategy for transmitting bytes
using the `send` methods with many concrete implementations.
2. **Template Method** `ProtocolDelegator` provides a framework for delegating the processing of messages.
3. **Observer** The Global wall clock sends `onTick()` messages to many listeners.
4. **Visitor** `ProtocolVisitor` is a generic version of the visitor pattern.
5. **Iterator** The One's complement numbers provide iterators for generating tables of numbers.
6. **Command** transmitted messages can be view as a rather complex Command pattern
7. **Mediator** `DeviceFactory` and `ProtocolDevice` serves as a mediator for setting logging levels on devices.
8. **Chain of Responsibility** The `IPProtocol` used to use this for delegation and now uses a two step chain for handling incoming packets: first decrementing the ttl and then passing the message to the delegator.

## Other patterns

1. **Port and Adapter** Protocols are and example of the Port and Adapter or Hexagonal Architecture. Lower level protocol provide port to which adapters provided by higher level protocols can be registered.
