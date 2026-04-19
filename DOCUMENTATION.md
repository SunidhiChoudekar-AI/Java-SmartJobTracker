# Technical Documentation: Smart Job & Internship Tracker

## 1. Executive Summary
The **Smart Job & Internship Tracker** is a sophisticated full-stack Java application engineered to optimize the job search lifecycle. It transcends basic tracking by integrating a **Dynamic Job Discovery Engine** powered by Selenium WebDriver. The system allows users to manage application pipelines while leveraging an automated scraper that aligns external job listings with the user's specific professional profile and historical application data.

---

## 2. System Architecture & Design Patterns

### 2.1 Architectural Pattern
The system utilizes a **Layered Architecture (N-Tier)** to ensure strict separation of concerns:
- **Presentation Layer**: A Single Page Application (SPA) consuming a RESTful API.
- **Controller Layer**: Implements the **Front Controller Pattern** using Java's `HttpServer`, handling request routing, authentication validation, and response serialization.
- **Data Access Layer (DAO)**: Implements the **Data Access Object Pattern** to encapsulate all SQL logic, ensuring that the business logic is decoupled from the database schema.
- **Persistence Layer**: A relational SQLite database utilizing **WAL (Write-Ahead Logging)** for enhanced concurrent read/write performance.

### 2.2 Design Patterns Employed
- **Singleton Pattern**: Used in `DatabaseManager` and `SessionManager` to ensure a single point of control for database connections and session state.
- **DAO Pattern**: Decouples the entity objects from the persistence logic.
- **Strategy Pattern (Implicit)**: The scraper architecture allows for different scraping strategies (e.g., `AdzunaJobScraper`) to be plugged into the main `JobScraper` engine.

### 2.3 Technology Stack Analysis
| Component | Technology | Rationale |
| :--- | :--- | :--- |
| **Backend** | Java 17 (JDK) | Long-term support (LTS) and robust concurrency utilities. |
| **HTTP Server** | `com.sun.net.httpserver` | Zero-dependency, lightweight server ideal for embedded applications. |
| **Database** | SQLite | Serverless, file-based storage reducing deployment overhead. |
| **Automation** | Selenium 4.25 | Industry-standard for browser automation and DOM manipulation. |
| **Build Tool** | Apache Maven | Standardized dependency management and lifecycle automation. |
| **Frontend** | HTML5/CSS3/JS | Vanilla implementation to maximize performance and minimize bundle size. |

---

## 3. Deep Dive: Technical Implementations

### 3.1 The Dynamic Discovery Engine (Scraper)
The scraper uses an asynchronous execution model to prevent blocking the main server thread. It employs **Headless Chrome** to extract data from complex DOM structures.

**Technical Workflow:**
1. **Context Extraction**: Retrieves user skills and preferred roles from `user_profiles`.
2. **Keyword Synthesis**: Combines profile data with the most frequent roles from the `applications` table to build a search query.
3. **DOM Navigation**: Uses CSS Selectors to target specific job attributes (Title, Company, Salary).
4. **Data Normalization**: Cleans and maps scraped raw text into `ScrapedJob` model objects.

**Core Scraper Implementation Snippet:**
```java
// Example of dynamic element extraction using CSS Selectors
private String getText(WebElement parent, String cssSelectors) {
    for (String selector : cssSelectors.split(",")) {
        try {
            WebElement el = parent.findElement(By.cssSelector(selector.trim()));
            String text = el.getText().trim();
            if (!text.isEmpty()) return text;
        } catch (NoSuchElementException ignored) {}
    }
    return null;
}
```

### 3.2 Custom JSON Serialization Engine
To maintain a zero-dependency footprint, the project implements a custom `JsonUtil` for serialization and parsing.

**Serialization Logic:**
The engine uses a `StringBuilder` to recursively traverse Maps and Lists, applying string escaping to prevent JSON injection and ensure valid format.

```java
public static String toJson(Map<<StringString, Object> map) {
    StringBuilder sb = new StringBuilder("{");
    boolean first = true;
    for (Map.Entry<<StringString, Object> e : map.entrySet()) {
        if (!first) sb.append(",");
        sb.append(escape(e.getKey())).append(":").append(valueToJson(e.getValue()));
        first = false;
    }
    sb.append("}");
    return sb.toString();
}
```

### 3.3 Security & Session Management
- **Authentication**: Implements **SHA-256 hashing** for passwords.
- **Session Control**: Uses a `ConcurrentHashMap` in `SessionManager` to store UUID-based tokens.
- **Authorization**: Every sensitive API request is intercepted by the controller to validate the `Authorization: Bearer <<tokentoken>` header.

---

## 4. API Specifications (REST)

### 4.1 Application Lifecycle Management
| Endpoint | Method | Technical Detail | Purpose |
| :--- | :--- | :--- | :--- |
| `/api/applications` | `GET` | Returns `JSON Array` | Retrieves all applications for the authenticated user. |
| `/api/applications` | `POST` | Validates required fields | Creates a new application entry. |
| `/api/applications/{id}/status` | `PATCH` | Partial update | Updates only the `status` column in the DB. |

### 4.2 Scraper Orchestration
| Endpoint | Method | Action |
| :--- | :--- | :--- |
| `/api/scraper/start` | `POST` | Triggers async Selenium process. |
| `/api/scraper/status` | `GET` | Returns current state (`Running`, `Completed`, `Error`). |
| `/api/scraper/results` | `GET` | Streams results from `scraped_jobs` table. |
