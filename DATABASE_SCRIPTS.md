# Database Schema & Persistence Scripts

The Smart Job Tracker utilizes **SQLite**, a lightweight, serverless relational database. The persistence layer is managed via the `DatabaseManager` class, which ensures the schema is initialized on application startup.

## 1. Entity-Relationship (ER) Overview
The database consists of four primary tables linked by `user_id` foreign keys to ensure data isolation between multiple users.

### 1.1 Data Dictionary

#### Table: `users`
Stores the core identity and authentication data.
| Column | Type | Constraint | Description |
| :--- | :--- | :--- | :--- |
| `id` | INTEGER | PK, AUTOINC | Unique user identifier. |
| `name` | TEXT | NOT NULL | Full name of the user. |
| `email` | TEXT | UNIQUE, NOT NULL | User's email (used for login). |
| `password` | TEXT | NOT NULL | SHA-256 hashed password. |
| `created_at` | TEXT | DEFAULT now() | Timestamp of account creation. |

#### Table: `user_profiles`
Stores the configuration used by the Selenium scraper.
| Column | Type | Constraint | Description |
| :--- | :--- | :--- | :--- |
| `id` | INTEGER | PK, AUTOINC | Profile identifier. |
| `user_id` | INTEGER | FK $\rightarrow$ `users` | Link to the account. |
| `experience_level`| TEXT | DEFAULT 'Fresher' | Experience bracket. |
| `skills` | TEXT | - | Comma-separated skill list. |
| `preferred_roles` | TEXT | - | Target job titles. |
| `preferred_locations`| TEXT | - | Preferred cities/regions. |

#### Table: `applications`
The primary tracking table for the user's job search.
| Column | Type | Constraint | Description |
| :--- | :--- | :--- | :--- |
| `id` | INTEGER | PK, AUTOINC | Application identifier. |
| `user_id` | INTEGER | FK $\rightarrow$ `users` | Link to the account. |
| `company` | TEXT | NOT NULL | Name of the organization. |
| `role` | TEXT | NOT NULL | Position applied for. |
| `status` | TEXT | DEFAULT 'Applied' | Pipeline stage (Interviewing, etc). |
| `job_url` | TEXT | - | Link to the job posting. |
| `updated_at` | TEXT | DEFAULT now() | Last modification timestamp. |

#### Table: `scraped_jobs`
A temporary buffer for jobs discovered by the automation engine.
| Column | Type | Constraint | Description |
| :--- | :--- | :--- | :--- |
| `id` | INTEGER | PK, AUTOINC | Scraped record identifier. |
| `user_id` | INTEGER | FK $\rightarrow$ `users` | Link to the account. |
| `title` | TEXT | - | Job title from the web. |
| `company` | TEXT | - | Company name from the web. |
| `source` | TEXT | - | Source site (e.g., 'Adzuna'). |
| `job_url` | TEXT | - | Direct link to the job. |

---

## 2. SQL Initialization Script
The following script is executed by the `DatabaseManager` during the bootstrap phase:

```sql
-- User Account Table
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    password TEXT NOT NULL,
    created_at TEXT DEFAULT (datetime('now'))
);

-- Scraper Configuration Table
CREATE TABLE IF NOT EXISTS user_profiles (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    experience_level TEXT DEFAULT 'Fresher',
    skills TEXT DEFAULT '',
    preferred_roles TEXT DEFAULT '',
    preferred_locations TEXT DEFAULT '',
    FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Job Application Tracker Table
CREATE TABLE IF NOT EXISTS applications (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    company TEXT NOT NULL,
    role TEXT NOT NULL,
    type TEXT DEFAULT 'Internship',
    status TEXT DEFAULT 'Applied',
    applied_date TEXT,
    deadline TEXT,
    notes TEXT,
    job_url TEXT,
    location TEXT,
    created_at TEXT DEFAULT (datetime('now')),
    updated_at TEXT DEFAULT (datetime('now')),
    FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Temporary Scraped Results Table
CREATE TABLE IF NOT EXISTS scraped_jobs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    title TEXT,
    company TEXT,
    location TEXT,
    description TEXT,
    job_url TEXT,
    source TEXT,
    salary TEXT,
    scraped_at TEXT DEFAULT (datetime('now')),
    FOREIGN KEY (user_id) REFERENCES users(id)
);
```

---

## 3. Performance Tuning & Maintenance

### 3.1 Write-Ahead Logging (WAL)
To prevent database locking during heavy scraping operations (where the system may write dozens of jobs per second), the application enables **WAL Mode**:
```sql
PRAGMA journal_mode=WAL;
```
This allows multiple readers and one writer to operate concurrently without blocking.

### 3.2 Relational Integrity
Foreign key constraints are explicitly enabled to prevent orphaned records in the `applications` and `scraped_jobs` tables:
```sql
PRAGMA foreign_keys=ON;
```

### 3.3 Data Analysis Query (Example)
To analyze the conversion rate of applications to interviews:
```sql
SELECT 
    (SELECT COUNT(*) FROM applications WHERE status = 'Interviewing') * 100.0 / 
    (SELECT COUNT(*) FROM applications) as conversion_rate;
```
