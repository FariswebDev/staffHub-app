# StaffHub - Employee Management System

A university project built with Java 17, Spring Boot 3.3, Spring Data JPA (Hibernate), Thymeleaf, HTML/CSS/JavaScript and an H2 file database.

> One admin login protects the whole site (no separate employee/manager roles).
> Default: username `admin`, password `admin123`. Change them with the environment variables `ADMIN_USERNAME` and `ADMIN_PASSWORD`.
> On first start with an empty database, sample departments, employees, attendance and leave requests are created automatically (turn off with `DEMO_DATA=false`).

## Modules
1. **Dashboard** - active employees, departments, staff on leave today, overall attendance %, present/absent split, recent records, quick actions
2. **Employees** - add, edit, delete; search by name, employee ID or email; filter by department. Fields: employee ID, name, email, phone, job title, department, monthly salary, hire date, status
3. **Departments** - add, edit, delete (a department that still has employees cannot be deleted)
4. **Mark Attendance** - pick a date (and optionally a department), mark Present/Absent, save, edit later (no duplicates)
5. **Attendance History** - filter by date, department and status
6. **Leave Requests** - create a request, then approve or reject it; filter by status
7. **Reports** - attendance % per employee with a low-attendance flag (default below 75%), department summary (headcount, total and average salary, attendance %), total monthly payroll
8. **Fingerprint Check-in** (`/scan`) - first scan of the day = check-in, a later scan (at least 1 minute after) = check-out; times appear in Attendance History. Includes an on-screen simulator and a log of recent scans
9. **Payroll** (`/payroll`) - generate a month for all active employees, see present/absent days, deduction for unexcused absences, bonus / other deduction (adjustable while Pending), mark as Paid (locks it), printable payslip

### How the fingerprint feature works (be honest in your presentation)
This app does **not** read fingerprints itself. A scanner device matches the finger and sends only an ID (e.g. `FP-1001`); the app looks up the employee with that ID and records the time. Each employee has an optional **Fingerprint ID** in the employee form.
- **Simulator**: on the Check-in page, click an employee's name to act like their finger was scanned (hide it with `SCANNER_SIMULATOR=false`).
- **Real device / gateway**: `POST /api/scan` with header `X-Device-Key: <key>` and JSON `{"fingerprintId":"FP-1001"}`. Switched off until you set `DEVICE_API_KEY`. Not tested with physical hardware.
- A USB scanner that "types" the ID like a keyboard also works with the ID box on the page.

### How payroll is calculated
Working days = Monday-Friday in the month. Daily rate = salary / working days. Deduction = daily rate x unexcused absent days (an absence covered by an approved leave request is excused). Net pay = salary - deduction + bonus - other deduction. Only days with a saved attendance record are counted.

## Requirements
- JDK 17 (check: `java -version`)
- Maven 3.x on your PATH (check: `mvn -version`)
- Internet on the first build (Maven downloads libraries once)

## Run it (Windows, PowerShell or the VS Code terminal)
1. Extract the ZIP so that `pom.xml` sits directly inside your project folder, for example
   `D:\code\final project\StaffHub\pom.xml`.
2. In VS Code: **File > Open Folder** and choose that `StaffHub` folder.
3. Open a terminal (**Terminal > New Terminal**) and make sure it is in that folder:
   ```
   cd "D:\code\final project\StaffHub"
   dir
   ```
   You must see `pom.xml` in the list.
4. Build and start:
   ```
   mvn clean spring-boot:run
   ```
   The first run downloads libraries (a few minutes). Wait for a line like
   `Started StaffHubApplication in ... seconds`.
5. Open Chrome at **http://localhost:8080** and sign in (`admin` / `admin123`).
6. Stop the app with **Ctrl + C** in the terminal.

## Suggested first use
If sample data was created you can start exploring straight away. To start from scratch instead:
1. Departments > Add Department
2. Employees > Add Employee (choose the department)
3. Mark Attendance > choose a date > Load employees > Save
4. Leave Requests > New Request, then Approve or Reject it
5. Check History, Reports and the Dashboard

## Where the data is stored
In the `data` folder next to `pom.xml` (`data\staffhub.mv.db`). It survives restarts.
To start with a fresh database (sample data is created again): stop the app, delete the `data` folder, start again.
**If you ran an older version, delete the `data` folder once** so the sample data is recreated with fingerprint IDs (FP-1001...) and check-in times.

Optional database viewer (disabled by default): start with `$env:H2_CONSOLE="true"; mvn spring-boot:run`, then open http://localhost:8080/h2-console
JDBC URL `jdbc:h2:file:./data/staffhub`, user `sa`, empty password.

## Troubleshooting
- **"there is no POM in this directory"**: you are in the wrong folder. `cd` into the `StaffHub` folder that contains `pom.xml`.
- **Port 8080 already in use**: run on another port, then open http://localhost:8081
  ```
  mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
  ```
  Or find and stop the program using 8080: `netstat -ano | findstr :8080`, then `taskkill /PID <number> /F`.
- **`mvn` is not recognized**: add `D:\code\maven\bin` to your PATH, then open a new terminal.
- **Wrong Java version**: `java -version` and `mvn -version` must both show 17.
- **"Could not resolve dependencies"**: check your internet connection and run the command again.
- **Database file locked**: another copy of the app is still running - stop it first.

## Project structure
```
pom.xml                          Maven build + dependencies
src/main/java/com/staffhub/
  StaffHubApplication.java       starts the app
  entity/                        Department, Employee, AttendanceRecord, LeaveRequest + status enums (database tables)
  repository/                    Spring Data JPA interfaces (database queries)
  service/                       business rules (duplicate checks, saving attendance, leave decisions, report maths)
  controller/                    web routes: receive requests, call services, choose the page
  dto/                           small classes that carry report figures to the pages
  config/                        login check, route protection, sample data loader
src/main/resources/
  application.properties         port, database, login and Thymeleaf settings
  messages.properties            friendly validation messages
  templates/                     Thymeleaf HTML pages (fragments/layout.html = sidebar, top bar, messages)
  static/css/style.css           all styling
  static/js/app.js               sidebar toggle, delete confirmation, Present/Absent helpers
```

## How the pieces work together (for your presentation)
Browser -> **Controller** (route such as `/employees`) -> **Service** (rules) -> **Repository** (JPA/Hibernate) -> **H2 database**.
The controller puts the results in the *model*, and **Thymeleaf** fills them into the HTML template that is sent back to the browser.

## Design decisions
- One department per employee; one employee can have many attendance records and many leave requests. A unique database rule on (employee, date) plus update-instead-of-insert logic prevents duplicate attendance.
- Only **active** employees appear on the attendance sheet. Attendance cannot be marked for a future date.
- Attendance % = days present / days recorded x 100. An employee with no records shows "No data" instead of 0%.
- Leave requests are separate from attendance: approving leave does not change attendance records.
- Deleting an employee also deletes their attendance and leave records. A department that still has employees cannot be deleted.
- Salary figures are plain numbers with no currency symbol.
