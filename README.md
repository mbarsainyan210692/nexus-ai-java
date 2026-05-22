# Nexus AI — Enterprise Chat

A full-stack AI chat application with a **Java 17 + Spring Boot 3** backend and a **React** frontend.

## Architecture

```
┌─────────────┐     REST /api/*      ┌──────────────────────┐     HTTPS      ┌─────────────────┐
│  React UI   │ ──────────────────▶  │  Spring Boot 3 API   │ ─────────────▶ │  Anthropic API  │
│  (Vite)     │                      │  (Java 17)           │                │  Claude Sonnet  │
└─────────────┘                      └──────────┬───────────┘                └─────────────────┘
                                                │
                                                │ Session history
                                                ▼
                                      ┌─────────────────┐
                                      │  Redis          │
                                      │  (TTL sessions) │
                                      └─────────────────┘
```

## Backend highlights

- `ChatController` — REST endpoints (create/get/delete session, send message)
- `ChatService` — business logic, Anthropic API integration via WebClient
- `RedisSessionStore` — conversation history with configurable TTL + message cap
- `GlobalExceptionHandler` — structured JSON error responses
- `ChatServiceTest` — unit tests with Mockito

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/chat/sessions` | Create a new session |
| GET | `/api/chat/sessions/:id` | Get session history |
| DELETE | `/api/chat/sessions/:id` | Delete session |
| POST | `/api/chat/sessions/:id/messages` | Send a message |

## Quick Start

### Prerequisites
- Java 17+
- Node 18+
- Docker (for Redis)

### 1. Clone & configure
```bash
git clone https://github.com/YOUR_USERNAME/nexus-ai.git
cd nexus-ai
export ANTHROPIC_API_KEY=sk-ant-...
```

### 2. Start Redis
```bash
docker run -p 6379:6379 redis:alpine
```

### 3. Start the backend
```bash
cd backend
./mvnw spring-boot:run
# Runs on http://localhost:8080
```

### 4. Start the frontend
```bash
cd frontend
npm install
npm run dev
# Runs on http://localhost:5173
```

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 17, Spring Boot 3, Spring WebFlux (WebClient) |
| Session store | Redis via Spring Data Redis + Lettuce |
| Frontend | React 18, Vite |
| AI | Anthropic Claude API |

## License

MIT
