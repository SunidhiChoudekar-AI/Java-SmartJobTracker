# Code Directory Structure & Technical Architecture

This document provides a detailed map of the project's codebase, explaining the purpose of each module and the flow of data.

## 1. Global Project Map
```text
SmartJobTracker/
├── frontend/               # Client-Side Presentation Layer
│   └── index.html          # UI Structure, CSS Styles, & JS Logic
├── src/
│   └── main/
│       ├── java/           # Backend Business Logic (Java 17)
│       │   └── com/jobtracker/
│       │       ├── App.java            # System Entry Point & Server Orchestration
│       │       ├── StaticFileHandler.java # MIME-type based file server
│       │       ├── controller/         # API Request Handlers (REST)
│       │       ├── dao/                # Persistence Logic (SQL)
│       │       ├── model/              # Domain Entities (POJOs)
│       │       ├── scraper/            # Web Automation Engine (Selenium)
│       │       └── util/               # Cross-cutting Utilities
│       └── resources/     # External Configuration (if any)
├── target/                 # Build Artifacts (Bytecode & Fat JAR)
├── pom.xml                 # Maven Project Object Model (Dependencies)
├── run.sh / run.bat        # Bootstrapping Scripts
└── jobtracker.db           # SQLite Relational Database File
```

---

## 2. Component Deep-Dive

### 2.1 The Controller Layer (`/controller`)
The controllers act as the **Interface** between the HTTP requests and the internal business logic.
- **`AuthController`**: Manages the identity lifecycle (Registration $\rightarrow$ Login $\rightarrow$ Token Generation $\rightarrow$ Logout).
- **`ApplicationController`**: Implements the CRUD logic for job tracking, including a specialized `PATCH` handler for status updates.
- **`ProfileController`**: Bridges the User Profile UI and the Scraper's configuration.
- **`JobScraperController`**: Manages the state machine of the scraping process (Start $\rightarrow$ Poll Status $\rightarrow$ Fetch Results).

### 2.2 The DAO Layer (`/dao`)
This layer abstracts the complexity of SQL queries using the **DAO Pattern**.
- **`DatabaseManager`**: A Singleton that handles the JDBC connection and executes the `CREATE TABLE` scripts during bootstrap.
- **`UserDAO` / `ApplicationDAO`**: Contain optimized SQL queries for filtering, updating, and retrieving user-specific data.

### 2.3 The Model Layer (`/model`)
POJOs (Plain Old Java Objects) that define the system's data contracts.
- **`User`**: Identity details.
- **`Application`**: Tracking details (Company, Role, Status, URL).
- **`UserProfile`**: Scraper parameters (Skills, Locations).
- **`ScrapedJob`**: Temporary data object for external job listings.

### 2.4 The Scraper Engine (`/scraper`)
A specialized module using the **Page Object Model (POM)** philosophy to interact with external websites.
- **`JobScraper`**: The orchestrator that decides which site to scrape based on criteria.
- **`AdzunaJobScraper`**: A concrete implementation that uses Selenium to navigate Adzuna's DOM and extract job data.

### 2.5 The Utility Suite (`/util`)
- **`JsonUtil`**: A custom-built, lightweight JSON serializer to avoid the overhead of large libraries like Jackson.
- **`SessionManager`**: An in-memory token store using `ConcurrentHashMap` for thread-safe session tracking.
- **`PasswordUtil`**: Provides cryptographic hashing using the **SHA-256** algorithm.

---

## 3. Data Flow Analysis

### 3.1 Request-Response Lifecycle
`Client Request` $\rightarrow$ `HttpServer` $\rightarrow$ `Controller` $\rightarrow$ `DAO` $\rightarrow$ `SQLite DB` $\rightarrow$ `DAO` $\rightarrow$ `Controller` $\rightarrow$ `JsonUtil` $\rightarrow$ `HTTP Response`.

### 3.2 Scraper Execution Cycle
`User Trigger` $\rightarrow$ `JobScraperController` $\rightarrow$ `JobScraper` $\rightarrow$ `Selenium/Chrome` $\rightarrow$ `External Site DOM` $\rightarrow$ `ScrapedJob Model` $\rightarrow$ `ScrapedJobDAO` $\rightarrow$ `SQLite DB`.
