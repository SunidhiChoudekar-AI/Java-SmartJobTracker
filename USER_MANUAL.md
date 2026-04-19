# User Manual: Smart Job & Internship Tracker

## 1. User Onboarding & Authentication

### 1.1 Account Creation
1. Access the application via the provided URL (default: `http://localhost:8080`).
2. Navigate to the **Register** section.
3. Provide a valid email and a secure password. 
   - *Technical Note: Your password is encrypted using SHA-256 before being stored in the database.*

### 1.2 Secure Login
1. Enter your credentials on the Login page.
2. Upon successful authentication, the server issues a **Session Token**.
3. This token is stored in your browser and attached to every request to ensure your data remains private and secure.

---

## 2. Professional Profile Optimization
The "Intelligence" of the Job Finder depends entirely on the quality of your profile.

### 2.1 Configuring the Profile
Go to the **My Profile** tab and configure the following:
- **Experience Level**: (e.g., Fresher, Intermediate, Senior). This determines whether the scraper looks for "Internships" or "Full-time" roles.
- **Skill Set**: Enter comma-separated values (e.g., `Java, Spring Boot, AWS, Docker`).
- **Target Roles**: Define the positions you are targeting (e.g., `Backend Engineer, DevOps Specialist`).
- **Geographic Preferences**: Specify cities or "Remote" to filter job locations.

---

## 3. Application Pipeline Management

### 3.1 Tracking Your Progress
The **Applications** module acts as your central command center:
- **Adding Entries**: Manually add jobs you've applied for to keep a record of the company, role, and date.
- **Status Workflow**: Move your applications through the hiring funnel:
  `Applied` $\rightarrow$ `Interviewing` $\rightarrow$ `Offered` $\rightarrow$ `Rejected`.
- **Deadlines**: Set deadlines to ensure you don't miss follow-up windows.

---

## 4. Mastering the Job Finder (AI Scraper)

### 4.1 How to Discover Jobs
1. Navigate to the **Job Finder** tab.
2. Click **Find Jobs**.
3. The system will now:
   - Analyze your profile and past successful applications.
   - Launch a headless browser.
   - Query portals like Adzuna and others using optimized search strings.
   - Filter out duplicates and irrelevant listings.
4. Once the status changes to **"Completed"**, browse the filtered results.

### 4.2 Converting Findings to Applications
If a scraped job matches your interests:
1. Click the **Track** button on the job card.
2. The system automatically creates a new record in your **Applications** list with the job URL and company name pre-filled.

---

## 5. Data Insights & Analytics
The **Dashboard** provides a high-level overview of your career trajectory:
- **Conversion Metrics**: See your overall application-to-interview ratio.
- **Status Distribution**: The doughnut chart visualizes where most of your applications currently stand.
- **Monthly Velocity**: The bar chart tracks how active you are in your job search over time.
