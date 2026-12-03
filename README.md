# JobRadar

A minimalist, CLI-inspired job recommendation and email alert platform for India-located tech companies and startups, built entirely with **Java 21 & Spring Boot** serving a clean static frontend (`index.html`, `style.css`, `app.js`).

## Tech Stack
- **Backend**: Java 21, Spring Boot 3.4.5 (`spring-boot-starter-web`, `spring-boot-starter-mail`, `spring-boot-starter-validation`)
- **Frontend**: Plain HTML, CSS, and Vanilla JavaScript (`src/main/resources/static/`)
- **Build & Run**: Maven (`pom.xml`) + `Dockerfile` for cloud deployment

## Run Locally in VS Code

1. Ensure **Java (JDK 21+)** and **Maven** are installed, and `JAVA_HOME` points to your JDK folder.
2. Open the project folder in VS Code (`File > Open Folder...`).
3. *(Optional, for sending real emails)* Set your SMTP credentials as environment variables (or in VS Code terminal before running):
   ```powershell
   $env:SMTP_USER="your-email@gmail.com"
   $env:SMTP_PASS="your-gmail-app-password"
   ```
4. Start the Spring Boot server:
   ```powershell
   mvn spring-boot:run
   ```
5. Open **`http://localhost:8080`** in your browser.

## Deploy (Render / Railway / Koyeb)
1. Push this repository to GitHub.
2. Create a new **Web Service** on **Render**, **Railway**, or **Koyeb** connected to your GitHub repo (it automatically detects the `Dockerfile`).
3. Add environment variables in the dashboard (`SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`, `SMTP_USER`, `SMTP_PASS`, `SMTP_FROM`).
