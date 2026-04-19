# Deployment & Engineering Guide

This document provides the technical specifications for deploying the Smart Job Tracker in various environments.

## 1. System Requirements

### 1.1 Hardware & Software Dependencies
| Dependency | Minimum Version | Purpose |
| :--- | :--- | :--- |
| **Java JDK** | 17+ | Runtime environment and compiler. |
| **Apache Maven** | 3.8+ | Dependency resolution and build automation. |
| **Google Chrome** | Latest Stable | Required for Selenium WebDriver execution. |
| **Operating System** | Win 10+, Ubuntu 20.04+, macOS | Compatible with all major desktop OS. |

---

## 2. Deployment Workflows

### 2.1 Rapid Deployment (Developer Mode)
For quick testing and local development, use the provided shell scripts which handle the build and execution sequence.

**Windows Environment:**
```cmd
# Open Command Prompt in root directory
run.bat
```

**Unix-like Environment (Linux/macOS):**
```bash
# Ensure script has execution permissions
chmod +x run.sh
./run.sh
```

### 2.2 Production-Grade Deployment (Manual)
To deploy as a standalone service, follow the "Fat JAR" build process.

1. **Clean and Package**:
   Compile the source code and bundle all dependencies (SQLite JDBC, Selenium, etc.) into a single executable JAR.
   ```bash
   mvn clean package
   ```
2. **Execution**:
   Run the application using the Java Runtime Environment (JRE).
   ```bash
   java -jar target/smart-job-tracker-1.0.jar
   ```

---

## 3. Technical Configuration

### 3.1 Port Management & Networking
The application implements a **Dynamic Port Resolution** mechanism. If the default port (`8080`) is occupied, the server will scan for the next available port in the range `8080-8180`.

**Manual Port Override:**
To force the application to use a specific port, set the `PORT` environment variable:
- **Linux/macOS**: `export PORT=9000`
- **Windows**: `set PORT=9000`

### 3.2 Scraper Configuration (Headless Mode)
The Selenium engine is configured to run in **Headless Mode**. This means no browser window will open during the scraping process, reducing CPU and RAM overhead. 

**Key Configuration Parameters:**
- `MAX_PAGES`: Limits the depth of the scrape to prevent IP blocking.
- `PAGE_LOAD_WAIT_S`: Ensures the DOM is fully rendered before extraction.

---

## 4. Maintenance & Troubleshooting

### 4.1 Database Lifecycle
The system uses **SQLite**. The database file `jobtracker.db` is created automatically on the first launch. 
- **To Back Up**: Simply copy the `jobtracker.db` file to a secure location.
- **To Reset**: Delete the `jobtracker.db` file and restart the server to initialize a fresh schema.

### 4.2 Common Failure Vectors
| Issue | Probable Cause | Resolution |
| :--- | :--- | :--- |
| **Scraper Error** | Chrome Version Mismatch | Update Google Chrome to the latest version. |
| **401 Unauthorized** | Token Expiration | Re-login to generate a new session token. |
| **Port Conflict** | Another service on 8080 | Check console output for the automatically assigned alternative port. |
