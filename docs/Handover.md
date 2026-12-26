# Handover guide

How to run RideLink and continue the frontend and AI work.

## What you need (Windows)

- JDK 17, Git, MySQL Server, and VS Code
- A free Groq API key from https://console.groq.com/keys (only for the AI features)

Maven is included in the project.

## First-time setup

1. Get the code:

   ```powershell
   git clone -b devops https://github.com/Maryam18406/ridelink-platform.git
   cd ridelink-platform
   ```

2. Open MySQL as root from this folder, then run the commands below with a password of your own:

   ```sql
   CREATE DATABASE ridelink;
   USE ridelink;
   SOURCE database/ridelink.sql;
   CREATE USER 'ridelink_app'@'localhost' IDENTIFIED BY 'your-password';
   GRANT SELECT, INSERT, UPDATE, DELETE ON ridelink.* TO 'ridelink_app'@'localhost';
   ```

3. Start the app in PowerShell:

   ```powershell
   cd backend
   $env:DB_PASSWORD = 'your-password'
   $env:AI_API_KEY = 'your-groq-key'
   .\mvnw.cmd spring-boot:run
   ```

4. Open http://localhost:8090

If Maven uses the wrong Java, set `JAVA_HOME` to the JDK 17 folder. Only one copy can use port 8090.

**With Docker instead:** copy `.env.example` to `.env`, fill it in, and run `docker compose up --build`.

## Where things are

| To change | Open |
|---|---|
| Columns or form fields on a management page | `static/js/modules.js` |
| How the management pages work | `static/js/records.js`, `templates/records.html` |
| Menu and shared page header | `templates/fragments.html` |
| Dashboard | `templates/dashboard.html`, `static/js/dashboard.js` |
| AI page | `templates/assistant.html`, `static/js/assistant.js` |
| AI requests, provider, and privacy rules | `service/AiService.java` |
| AI instructions | `resources/prompts` (the app uses the `few-shot` files) |
| Prompt log and evaluation | `docs/ai` |
| Pipeline | `.github/workflows/ci.yml` |

Restart the app after any change.

## AI settings

| Variable | Default |
|---|---|
| `AI_API_KEY` | None. Without it, every page works except the AI answers |
| `AI_BASE_URL` | `https://api.groq.com/openai/v1` |
| `AI_MODEL` | `openai/gpt-oss-120b` |

After changing a prompt, test it in both English and Arabic, each in a new chat. See round 3 in the prompt log for why.

## Not done yet

- Registration and login, so anyone who can open the app can see and change everything
- The other open requirements listed in `docs/devops/scrum-plan.md`

Never commit passwords or API keys.
