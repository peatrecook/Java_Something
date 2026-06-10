# INTPROG Chat System (Java Swing)

Simple multi-client chat with a text-file server and standard Java Swing UI.

## Features

- Server accepts multiple clients (one thread per client)
- Login and registration (stored in `data/users.txt`)
- Send and receive messages (broadcast to all logged-in users)
- Restore previous messages from `data/messages.txt`
- **Clear History** button removes saved messages for all users (empties `data/messages.txt`)
- **Logout** returns to the login screen so you can sign in as another user

## Requirements

- Java JDK 17 or newer (JDK 21+ recommended for `switch` arrow syntax in server)

## How to run

1. **Start the server** (keep this window open):

   ```bat
   run-server.bat
   ```

   Or manually:

   ```bat
   compile.bat
   java -cp bin server.ChatServer
   ```

2. **Start one or more clients**:

   ```bat
   run-client.bat
   ```

3. Register a user, then login. Open a second client to test multi-user chat.

## Data files (text storage)

| File | Format |
|------|--------|
| `data/users.txt` | `username:password` (one per line) |
| `data/messages.txt` | `username\|message` (one per line) |

Files are created automatically in the project folder when the server starts.

## Project structure

```
src/
  client/      Swing GUI and network client
  server/      Multi-threaded chat server
  common/      Protocol constants
```

## System flowchart

### Overall architecture

```mermaid
flowchart LR
    subgraph clients [Clients - Java Swing]
        C1[Client 1]
        C2[Client 2]
        C3[Client N]
    end

    subgraph server [Server - ChatServer]
        SS[ServerSocket port 5000]
        H1[ClientHandler thread 1]
        H2[ClientHandler thread 2]
        HN[ClientHandler thread N]
        SS --> H1
        SS --> H2
        SS --> HN
    end

    subgraph storage [Text file storage]
        U[(data/users.txt)]
        M[(data/messages.txt)]
    end

    C1 <-->|TCP commands| H1
    C2 <-->|TCP commands| H2
    C3 <-->|TCP commands| HN
    H1 --> U
    H1 --> M
    H2 --> U
    H2 --> M
    HN --> U
    HN --> M
```

### Client application flow

```mermaid
flowchart TD
    Start([Start run-client.bat]) --> Login[Login screen - Kmeet]
    Login --> Connect{Connected to server?}
    Connect -->|No| ErrConn[Show connection error]
    ErrConn --> Login
    Connect -->|Yes| Choice{User action}

    Choice -->|Register| Reg[Send REGISTER command]
    Reg --> RegOK{Server OK?}
    RegOK -->|Yes| RegMsg[Show registered - login now]
    RegOK -->|No| RegFail[Show error e.g. username exists]
    RegMsg --> Login
    RegFail --> Login

    Choice -->|Login| Log[Send LOGIN command]
    Log --> LogOK{Valid user in users.txt?}
    LogOK -->|No| LogFail[Show invalid credentials]
    LogFail --> Login
    LogOK -->|Yes| Chat[Open Chat screen]

    Chat --> Hist[Server sends HISTORY from messages.txt]
    Hist --> Display[Display restored messages]
    Display --> ChatAction{User action on chat screen}

    ChatAction -->|Send message| Send[Send MSG command]
    Send --> Chat

    ChatAction -->|Clear History| Confirm{Confirm clear?}
    Confirm -->|No| ChatAction
    Confirm -->|Yes| Clear[Send CLEAR command]
    Clear --> Cleared[Server empties messages.txt and notifies all clients]
    Cleared --> ChatAction

    ChatAction -->|Logout| Out[Send LOGOUT command]
    Out --> BackLogin[Return to Login screen]
    BackLogin --> Choice

    ChatAction -->|Close window| End([Exit application])
```

### Server command flow

```mermaid
flowchart TD
    SStart([Server starts - run-server.bat]) --> Listen[Accept client connection]
    Listen --> Thread[Start ClientHandler thread]
    Thread --> Wait[Wait for command line]

    Wait --> Cmd{Command received}

    Cmd -->|REGISTER| R1[Read username and password]
    R1 --> R2{Username already in users.txt?}
    R2 -->|Yes| RF[Reply FAIL]
    R2 -->|No| R3[Append user to users.txt]
    R3 --> RO[Reply OK Registered]
    RF --> Wait
    RO --> Wait

    Cmd -->|LOGIN| L1[Validate user in users.txt]
    L1 --> L2{Password correct?}
    L2 -->|No| LF[Reply FAIL]
    L2 -->|Yes| L3[Mark client logged in]
    L3 --> L4[Send HISTORY from messages.txt]
    L4 --> L5[Send END_HISTORY]
    LF --> Wait
    L5 --> Wait

    Cmd -->|MSG| M1{Logged in?}
    M1 -->|No| MF[Reply FAIL Login required]
    M1 -->|Yes| M2[Append message to messages.txt]
    M2 --> M3[Broadcast MSG to all logged-in clients]
    MF --> Wait
    M3 --> Wait

    Cmd -->|CLEAR| C1{Logged in?}
    C1 -->|No| CF[Reply FAIL]
    C1 -->|Yes| C2[Empty messages.txt]
    C2 --> C3[Broadcast CLEARED to all clients]
    C3 --> C4[Reply OK History cleared]
    CF --> Wait
    C4 --> Wait

    Cmd -->|LOGOUT| O1[Mark client logged out]
    O1 --> O2[Reply OK Logged out]
    O2 --> Wait

    Cmd -->|Unknown| UN[Reply FAIL Unknown command]
    UN --> Wait

    Wait -->|Client disconnects| Remove[Remove handler from client list]
    Remove --> Listen
```
