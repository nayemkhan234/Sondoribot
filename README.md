# ClawdBot — AI Assistant System

## Folder Structure

```
clawdbot/
│
├── docker-compose.yml              ← One command to start everything
│
├── backend/                        ← Python FastAPI backend
│   ├── requirements.txt
│   ├── .env.example                ← Copy to .env and fill in keys
│   ├── Dockerfile
│   │
│   ├── app/
│   │   ├── main.py                 ← FastAPI app entry point
│   │   │
│   │   ├── api/                    ← HTTP endpoints
│   │   │   ├── chat.py             ← /api/v1/chat/stream  (SSE streaming)
│   │   │   ├── tasks.py            ← /api/v1/tasks        (user-defined jobs)
│   │   │   ├── webhooks.py         ← /api/v1/webhooks     (Telegram/WhatsApp)
│   │   │   ├── health.py           ← /api/v1/health
│   │   │   └── deps.py             ← JWT auth dependency
│   │   │
│   │   ├── agents/
│   │   │   └── agent_loop.py       ← ★ CORE: think → plan → execute → reply
│   │   │
│   │   ├── models/
│   │   │   └── ai_router.py        ← ★ Smart model router (Claude/GPT/Gemini)
│   │   │
│   │   ├── tools/
│   │   │   └── registry.py         ← ★ All pluggable tools
│   │   │       ├─ web_search       (DuckDuckGo)
│   │   │       ├─ web_scrape       (BeautifulSoup)
│   │   │       ├─ file_read/write  (sandboxed)
│   │   │       ├─ code_exec        (Python subprocess)
│   │   │       └─ api_call         (generic HTTP)
│   │   │
│   │   ├── memory/
│   │   │   └── manager.py          ← Short-term (Redis) + Long-term (PostgreSQL)
│   │   │
│   │   ├── scheduler/
│   │   │   └── job_runner.py       ← APScheduler: daily news, user cron jobs
│   │   │
│   │   ├── bots/
│   │   │   ├── telegram_bot.py     ← Telegram interface
│   │   │   └── whatsapp_bot.py     ← WhatsApp (Twilio)
│   │   │
│   │   └── utils/
│   │       ├── database.py         ← asyncpg PostgreSQL helpers
│   │       ├── redis_client.py     ← Redis connection
│   │       └── logger.py           ← Loguru logging
│   │
│   └── migrations/
│       └── init.sql                ← DB schema (auto-runs in Docker)
│
└── android/                        ← Kotlin Android app
    └── app/src/main/java/com/clawdbot/
        ├── ui/
        │   ├── MainActivity.kt     ← Jetpack Compose chat UI
        │   └── viewmodel/
        │       └── ChatViewModel.kt ← MVVM ViewModel (StateFlow)
        ├── data/
        │   ├── repository/
        │   │   └── ChatRepository.kt ← SSE streaming via OkHttp
        │   ├── api/
        │   │   └── ClawdBotApiService.kt ← Retrofit interface
        │   └── model/
        │       └── ChatMessage.kt  ← Data class
        └── di/
            └── AppModule.kt        ← Hilt DI module
```

---

## Quick Start (5 minutes)

### Step 1 — Clone and configure
```bash
git clone https://github.com/yourname/clawdbot
cd clawdbot/backend
cp .env.example .env
# Edit .env and add your API keys
```

### Step 2 — Start everything with Docker
```bash
cd clawdbot
docker-compose up --build
```

### Step 3 — Verify the API is running
```bash
curl http://localhost:8000/api/v1/health
# → {"status": "ok", "models": ["claude", "gpt", "gemini"]}
```

### Step 4 — Chat via the API
```bash
curl -X POST http://localhost:8000/api/v1/chat/message \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <your_jwt_token>" \
  -d '{"message": "Search the web for AI news today and summarise it"}'
```

### Step 5 — Start Telegram bot
```bash
# Already running in Docker via telegram_bot service
# Or run standalone:
cd backend && python -m app.bots.telegram_bot
```

### Step 6 — Android app
```bash
cd android
# Open in Android Studio
# Set BASE_URL in app/build.gradle.kts to your server IP
# Run on device or emulator
```

---

## How to Add a New Tool

```python
# backend/app/tools/my_tool.py
from app.tools.registry import BaseTool

class CalendarTool(BaseTool):
    name        = "calendar"
    description = "Add event to Google Calendar. params: title(str), date(str)"

    async def execute(self, title: str, date: str) -> str:
        # ... your logic here
        return f"✅ Added '{title}' on {date}"

# Register it in registry.py or at startup:
from app.tools.registry import ToolRegistry
registry = ToolRegistry()
registry.register(CalendarTool())
```

---

## How to Add a User Automated Task

```bash
curl -X POST http://localhost:8000/api/v1/tasks \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Daily crypto update",
    "prompt": "Search for Bitcoin and Ethereum price today and give me a 3-line summary",
    "cron_expression": "0 9 * * *"
  }'
```

---

## Security Notes

- All file operations are sandboxed to `~/clawdbot_data/`
- Code execution runs in a subprocess with 10s timeout
- `requires_confirmation = True` tools will prompt user before executing
- JWT tokens expire after 24 hours
- Never commit your `.env` file
