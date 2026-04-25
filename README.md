# Smart Job & Internship Tracker Enhancements

A full-stack Java web application to track job/internship applications with a built-in Selenium-powered job scraper.

---

## Tech Stack

| Layer     | Technology                          |
|-----------|-------------------------------------|
| Backend   | Java 17, `com.sun.net.httpserver`   |
| Database  | SQLite (via `sqlite-jdbc`)          |
| Scraper   | Selenium WebDriver + WebDriverManager |
| Frontend  | HTML, CSS, Vanilla JS, Chart.js     |

---

## Features

- **Register / Login** — secure auth with SHA-256 password hashing and session tokens
- **Dashboard** — stat cards, doughnut chart (status distribution), bar chart (monthly), recent applications table
- **Applications** — add, edit, delete, filter by status/type, search by company/role, deadline warnings
- **My Profile** — set experience level, skills, preferred roles and locations (used by scraper)
- **Job Finder** — Selenium scraper that searches Internshala & TimesJobs using keywords from your profile and past applications; "Track" button to instantly add a scraped job

---

## Prerequisites

| Requirement | Version  | Notes                             |
|-------------|----------|-----------------------------------|
| Java JDK    | 17+      | `java --version` to check         |
| Apache Maven| 3.8+     | `mvn --version` to check          |
| Google Chrome | Latest | Must be installed on your machine |

> **ChromeDriver** is automatically downloaded and managed by **WebDriverManager** — you don't need to install it manually.

---

## Quick Start

### Linux / macOS
```bash
cd SmartJobTracker
chmod +x run.sh
./run.sh
```

### Powershell
Create an App Password from Google Account Settings and follow the commands below.
```cmd
cd SmartJobTracker
$env:GMAIL_USERNAME="senderaccount@gmail.com"
$env:GMAIL_APP_PASSWORD="sender-account-app-password"
.\run.bat
```

Then open **http://localhost:8080** in your browser.

---

## Manual Build & Run

```bash
# Build fat JAR
mvn clean package

# Run
java -jar target/smart-job-tracker-1.0.jar
```

---

## Project Structure

```
SmartJobTracker/
├── frontend/
│   └── index.html                   ← Single-page frontend
├── src/main/java/com/jobtracker/
│   ├── App.java                     ← Main entry point
│   ├── StaticFileHandler.java       ← Serves frontend files
│   ├── controller/
│   │   ├── AuthController.java      ← /api/auth/*
│   │   ├── ApplicationController.java ← /api/applications/*
│   │   ├── ProfileController.java   ← /api/profile
│   │   └── JobScraperController.java  ← /api/scraper/*
│   ├── dao/
│   │   ├── DatabaseManager.java     ← SQLite init & connection
│   │   ├── UserDAO.java
│   │   ├── ApplicationDAO.java
│   │   ├── ProfileDAO.java
│   │   └── ScrapedJobDAO.java
│   ├── model/
│   │   ├── User.java
│   │   ├── Application.java
│   │   ├── UserProfile.java
│   │   └── ScrapedJob.java
│   ├── scraper/
│   │   └── JobScraper.java          ← Selenium scraper logic
│   └── util/
│       ├── JsonUtil.java            ← Lightweight JSON builder/parser
│       ├── SessionManager.java      ← In-memory token sessions
│       ├── PasswordUtil.java        ← SHA-256 hashing
│       └── BaseHandler.java        ← Shared HTTP handler utilities
├── pom.xml
├── run.sh
└── run.bat
```

---

## API Reference

### Auth
| Method | Endpoint              | Description       |
|--------|-----------------------|-------------------|
| POST   | /api/auth/register    | Register new user |
| POST   | /api/auth/login       | Login             |
| POST   | /api/auth/logout      | Logout            |

### Applications *(requires Authorization header)*
| Method | Endpoint                          | Description      |
|--------|-----------------------------------|------------------|
| GET    | /api/applications                 | List all         |
| POST   | /api/applications                 | Create           |
| GET    | /api/applications/{id}            | Get one          |
| PUT    | /api/applications/{id}            | Update           |
| DELETE | /api/applications/{id}            | Delete           |
| PATCH  | /api/applications/{id}/status     | Update status    |

### Profile *(requires Authorization header)*
| Method | Endpoint     | Description         |
|--------|--------------|---------------------|
| GET    | /api/profile | Get profile         |
| PUT    | /api/profile | Save/update profile |

### Scraper *(requires Authorization header)*
| Method | Endpoint                | Description                  |
|--------|-------------------------|------------------------------|
| POST   | /api/scraper/start      | Start scraping (async)       |
| GET    | /api/scraper/status     | Poll scraping status          |
| GET    | /api/scraper/results    | Get scraped job listings      |
| DELETE | /api/scraper/clear      | Clear scraped results         |

---

## How the Scraper Works

1. Reads your **profile** (skills, roles, locations, experience level)
2. Reads your **past applications** and finds the most frequently applied-to roles
3. Builds a **keyword list** from both sources
4. Launches **headless Chrome** via Selenium
5. Scrapes **Internshala** (internships or jobs based on experience level)
6. Scrapes **TimesJobs** (filtered by keywords + location)
7. Saves unique results to the SQLite database
8. Results appear in the **Job Finder** tab

> The scraper runs asynchronously — click "Find Jobs" and it will notify you when done (usually 30–90 seconds).

---

## Troubleshooting

**Server won't start on port 8080**
> Change the port in `App.java`: `new InetSocketAddress(8081)`

**Scraper fails / no results**
> - Ensure Google Chrome is installed
> - Check your internet connection
> - Websites may have changed their HTML structure — check the console logs

**"Connection error" on login**
> Make sure the Java server is running before opening the browser

---

## Notes for Mini Project Submission

- No Spring Boot — uses only the built-in `com.sun.net.httpserver` (Java SE)
- No external JSON library — custom lightweight `JsonUtil` parser/builder
- SQLite database stored as `jobtracker.db` in the working directory
- Sessions stored in memory (restarting server logs everyone out)
