# RideLink Project Setup Instructions

## 1. Prerequisites

Install the following software:

- Java Development Kit (JDK 17)
- MySQL Server
- Git
- IntelliJ IDEA or Visual Studio Code

Maven is provided through the Maven Wrapper included
in the backend project.

## 2. Clone the Repository

Open Terminal or Command Prompt and run:

```bash
git clone https://github.com/Maryam18406/ridelink-platform.git
cd ridelink-platform
```

## 3. Project Structure

```text
ridelink-platform/
├── backend/
│   ├── src/
│   ├── .mvn/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
├── database/
│   ├── ridelink.sql
│   ├── queries.sql
│   └── exports/
├── docs/
└── README.md
```

## 4. Database Setup

Start MySQL Server and log in using an administrator
account, such as root.

```sql
CREATE DATABASE IF NOT EXISTS ridelink;
USE ridelink;
```

Import the database/ridelink.sql file using MySQL
Workbench or the MySQL command-line client.

For example, from the repository directory:

```bash
mysql -u root -p ridelink < database/ridelink.sql
```

If mysql is not recognized, use the full path to
the installed MySQL executable.

Verify the database:

```sql
USE ridelink;
SHOW TABLES;
```

Expected tables:

- rider
- driver
- vehicle
- trip
- payment
- rating

## 5. Create an Application Database User

Run the following SQL commands as a MySQL administrator:

```sql
CREATE USER 'ridelink_app'@'localhost'
IDENTIFIED BY 'YOUR_PRIVATE_PASSWORD';

GRANT SELECT, INSERT, UPDATE, DELETE
ON ridelink.*
TO 'ridelink_app'@'localhost';
```

Replace YOUR_PRIVATE_PASSWORD with your own strong
password.

If the account already exists, use its existing
credentials or configure it separately.

Never commit database passwords to GitHub.

## 6. Backend Configuration

The configuration file is located at:

backend/src/main/resources/application.properties

Default configuration:

- Database: ridelink
- Database host: localhost
- MySQL port: 3306
- Database username: ridelink_app
- Application port: 8090
- Application address: 127.0.0.1

The application supports these environment variables:

| Variable | Purpose |
|---|---|
| DB_PASSWORD | Required database password |
| DB_USERNAME | Optional database username |
| DB_URL | Optional JDBC connection URL |
| SERVER_PORT | Optional application port |

The database password must be supplied before
starting the application.

## 7. Run the Backend

### macOS

From the repository directory:

```bash
cd backend
chmod +x mvnw

read -rs 'DB_PASSWORD?Enter database password: '
echo
export DB_PASSWORD

./mvnw spring-boot:run
```

### Windows PowerShell

From the repository directory:

```powershell
cd backend

$credential = Get-Credential -UserName "ridelink_app" -Message "Enter database password"
$env:DB_PASSWORD = $credential.GetNetworkCredential().Password

.\mvnw.cmd spring-boot:run
```

Keep the Terminal running while using the application.

## 8. Verify the Application

Open a browser and visit:

http://localhost:8090/api/riders

Additional verification endpoints:

| Endpoint | Expected Initial Result |
|---|---|
| /api/riders/count | 3 |
| /api/drivers/count | 3 |
| /api/vehicles/count | 3 |
| /api/trips/count | 5 |
| /api/payments/count | 4 |
| /api/ratings/count | 4 |
| /api/payments/revenue | 540.00 |
| /api/ratings/average | 4.5 |

These values apply to the original sample dataset
before additional records are created.

## 9. Frontend Development

The frontend will use HTML, CSS, JavaScript,
Bootstrap and Thymeleaf.

Place frontend files in:

```text
backend/src/main/resources/
├── templates/
├── static/
│   ├── css/
│   ├── js/
│   └── images/
└── application.properties
```

A page controller can be created to serve the
Thymeleaf templates.

Use relative API URLs, for example:

```javascript
fetch('/api/riders')
```

Refer to docs/API_Documentation.md for API endpoints,
request examples and response status codes.

## 10. Git Collaboration

Frontend development should take place on the
frontend branch.

```bash
git fetch origin
git switch frontend
```

After making changes:

```bash
git add .
git commit -m "Describe frontend changes"
git push origin frontend
```

Review files before committing and do not include
credentials, generated build files or personal
IDE configuration.

Use pull requests to integrate changes into main.

## 11. Troubleshooting

### Database connection failure

- Confirm MySQL Server is running.
- Confirm the ridelink database exists.
- Verify the database username and password.
- Ensure DB_PASSWORD is configured.

### Port already in use

Choose another available port.

macOS:

```bash
export SERVER_PORT=8091
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
$env:SERVER_PORT = "8091"
.\mvnw.cmd spring-boot:run
```

### Java version problems

Check the installed Java version:

```bash
java -version
```

Use Java 17 for this project.

### Missing templates warning

This warning may appear before frontend templates
have been implemented.

## 12. Development Status

Completed:

- Relational database design
- MySQL implementation
- SQL queries and data exports
- Spring Boot backend
- REST API development
- Manual CRUD testing
- Input validation and error handling
- Rider regression smoke testing
- API documentation

Remaining:

- Frontend implementation
- GPT API integration
- Comprehensive automated and security testing
- Big Data analysis
- CI/CD and deployment
- Final system integration

The current backend is intended for local development.
Authentication and authorization must be implemented
before exposing the application publicly.
