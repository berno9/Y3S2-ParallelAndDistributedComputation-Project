# Distributed Chat System

This is a Java-based distributed chat system with SSL connections, fault tolerance, virtual threads, and AI-assisted chat rooms.

## Features

- **User Authentication**: Register and login with username and password
- **Chat Rooms**: Join existing rooms or create new ones
- **AI Chat Rooms**: Create rooms with an AI bot that responds to messages
- **Fault Tolerance**: Automatic reconnection with token-based authentication
- **Java Virtual Threads**: Efficient threading model for client and server

## Requirements

- Java SE 21 or newer (for virtual threads support)
- Ollama (optional, for AI chat rooms)

## Installation

1. Clone this repository (just assign2)
2. Compile the project:
```
javac -d out src/**/*.java
```

```out/``` is the directory for compiled Java classes.

## Generate SSL Certificate

Before running the secure server, you need to generate an SSL certificate. Use the following command:

```
keytool -genkeypair -alias chatserver -keyalg RSA -keysize 2048 \
        -validity 365 -keystore server.jks \
        -storepass chatserver123 -keypass chatserver123 \
        -dname "CN=localhost, OU=ChatServer, O=YourOrg, L=YourCity, ST=YourState, C=US"
```

This creates a server.jks keystore file with:

1. Alias: chatserver
2. Password: chatserver123
3. Validity: 365 days
4. Common Name: localhost (for local testing)

## Running the Server

Start the server with:

```
java -cp out server.TCPServer
```

This starts a server with the default parameters, which are the port (8888), the keystore path ("server.jks") 
and the keystore password ("chatserver123"). You can also specify them in these ways:

```
java server.SecureTCPServer 9999

java server.SecureTCPServer 8888 /path/to/my-keystore.jks mypass
```

You may want to look for SSL session information in the console output.

By default, the server creates test users:
- Username: `alice`, Password: `password1`
- Username: `bob`, Password: `password2`
- Username: `charlie`, Password: `password3`

## Running the Client

Start the client by specifying the server address and port:

```
java -cp out client.TCPClient localhost 8888
```

## Ollama Setup (Optional, for AI Rooms)

To enable AI chat rooms, install and run Ollama:

1. Install Ollama from [https://ollama.ai/](https://ollama.ai/)
2. Start the Ollama server
3. Pull a model:
```
ollama pull llama3.2
```

The server will automatically detect if Ollama is available and enable AI rooms.

## Client Commands

- `/join <room-name>` - Join a chat room
- `/create_ai <room-name> <prompt>` - Create an AI room with a prompt
- `/leave` - Leave the current room
- `/list` - List available rooms
- `/exit` - Exit the chat client
- `/help` - Display help message
- Just type a message to send it to the current room

## Project Structure

- `authentication/` - User authentication and token management
- `chat_room/` - Chat room implementation
- `client/` - Client application
- `server/` - Server implementation
- `common/` - Shared protocol and utilities
- `ai/` - AI service integration with Ollama
- `security/` - SSL Contexts management and Certificate generation

## Implementation Details

### Fault Tolerance

The system uses token-based authentication for resuming sessions after connection failures. If a client connection is disrupted, the client will automatically attempt to reconnect to the server and resume the session, rejoining any active chat room.

### Concurrency

- Java Virtual Threads are used throughout the application for efficient concurrency
- Custom locking mechanisms using `java.util.concurrent.locks` ensure thread safety
- Thread-safe collections are implemented manually without relying on `java.util.concurrent`

### AI Chat Rooms

AI chat rooms connect to a local Ollama LLM instance and provide AI-generated responses to messages. The entire conversation context is sent to the model with each message, allowing for contextual responses.

### Security Features

#### Strong Encryption

1. Only TLS 1.2 and TLS 1.3 protocols enabled
2. Weak cipher suites filtered out (no NULL, EXPORT, DES, MD5, RC4, etc.)
3. 2048-bit RSA keys

#### Secure Configuration

1. Server socket configured with secure protocols and cipher suites
2. Client socket configured with matching security settings
3. SSL handshake validation

#### Development vs Production

1. Development: Uses trust-all certificate manager for self-signed certificates
2. Production: Should use proper certificate validation

#### Connection Security

1. All authentication (login/register) encrypted
2. All chat messages encrypted
3. Token exchange encrypted
4. Room operations encrypted