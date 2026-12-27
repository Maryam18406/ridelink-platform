# RideLink – Ride-Hailing and Logistics Platform

## Project Overview

RideLink is a web-based application developed for the Software Engineering Requirements course. It manages ride and delivery services, including riders, drivers, vehicles, trips, payments and ratings.

The system combines a relational database, a REST API, a web interface and an AI assistant.

## Main Features

- Rider, driver and vehicle management
- Ride and delivery booking
- Driver assignment and trip status management
- Simulated payment management
- Ratings and feedback
- Dashboard with system statistics
- AI-generated trip summaries
- AI support chatbot in English and Arabic
- Input validation and error handling

## Technologies Used

| Component | Technology |
|---|---|
| Backend | Java 17, Spring Boot |
| Frontend | HTML, CSS, JavaScript, Thymeleaf |
| Database | MySQL |
| AI Assistant | GPT-OSS 120B through Groq API |
| API | REST API |
| Unit and Integration Testing | JUnit, Mockito |
| Performance Testing | Apache JMeter |
| UI Testing | Selenium, Pytest |
| DevOps | Docker, Docker Compose |
| Continuous Integration | GitHub Actions |
| Monitoring | Spring Boot Actuator and application logs |
| Version Control | Git and GitHub |

## Repository Structure

| Folder | Description |
|---|---|
| `backend/` | Backend, frontend, AI assistant and automated backend tests |
| `database/` | SQL schema, queries and exported data |
| `docs/` | Requirements, diagrams, API documentation and project plans |
| `testing/` | Performance and Selenium UI tests |
| `.github/workflows/` | Automated CI pipeline |
| `bigdata/` | RideLink Analytics – Big Data course project |

## Database Design

The MySQL database contains six related tables:

- Rider
- Driver
- Vehicle
- Trip
- Payment
- Rating

The database includes primary keys, foreign keys, unique constraints and SQL reporting queries.

- [Entity Relationship Diagram](docs/RideLink_ERD.png)
- [Relational Schema](docs/Relational_Schema.md)
- [Use Case Diagram](docs/RideLink_Use_Case.png)
- [SQL Implementation](database/ridelink.sql)
- [Database Exports](database/exports/)

## Running the Application

### Using Docker

Requirements:

- Git
- Docker Desktop
- Docker Compose

Clone the repository:

```bash
git clone https://github.com/Maryam18406/ridelink-platform.git
cd ridelink-platform
```

Create a local `.env` file using `.env.example` as a template.

Set your own database password and Groq API key. The API key is only required for the AI features.

Start the application:

```bash
docker compose up --build -d
```

Open the application at:

http://localhost:8090

Check application health at:

http://localhost:8090/actuator/health

To stop the application:

```bash
docker compose down
```

Passwords and API keys must not be committed to GitHub.

For additional setup instructions, see the [Handover Guide](docs/Handover.md).

## Testing Results

| Testing Activity | Result |
|---|---|
| SQL query verification | 10/10 passed |
| Data export verification | 18/18 passed |
| Unit testing | 98/98 passed |
| Integration testing | 290/290 passed |
| Automated backend regression | 388/388 passed |
| Selenium UI testing | 14/14 passed |
| Manual acceptance testing | 15/15 passed |
| Performance testing | 6,400 requests, zero errors |
| Final system verification | 8/8 passed |
| GitHub Actions pipeline | Passed |

Performance testing was conducted locally at loads of 10, 50 and 100 virtual users.

## DevOps and Quality Assurance

The project follows a branch-based development workflow using Git and GitHub.

GitHub Actions automatically builds the application and runs backend and Selenium tests. Docker provides a consistent application and database environment.

Application health, HTTP request metrics, JVM memory usage and application logs are monitored using Spring Boot Actuator and logging.

- [Scrum Plan](docs/devops/scrum-plan.md)
- [Software Quality Assurance Plan](docs/devops/sqa-plan.md)
- [Acceptance Tests](docs/devops/acceptance-tests.md)
- [CI Pipeline](.github/workflows/ci.yml)

## Connection to the Big Data Project

The six database tables were exported as individual CSV files and one JSON file to provide seed data for the related Big Data course project.

The Big Data project focuses on trip demand analytics and is documented separately.

[RideLink Analytics: Trip Demand Big Data](bigdata/)

## Current Limitations

- User registration and authentication are not implemented.
- Payments are simulated.
- Fares and driver assignments are entered manually.
- Automatic fare calculation and notifications are future improvements.

The current version is an academic prototype intended for local demonstration with test data.

## Project Documentation

- [Project Overview](docs/Project_Overview.md)
- [Software Requirements](docs/Requirements.md)
- [API Documentation](docs/API_Documentation.md)
- [AI Documentation and Evaluation](docs/ai/)

## Team Members

- Maryam Abd Elhady 202303086
- Lojayne Tarek 202300878
- Ibrahim Mohamed 202300051

## Courses

- Software Engineering Requirements
- Data Analysis and Big Data Requirements

New Giza University – December 2026
