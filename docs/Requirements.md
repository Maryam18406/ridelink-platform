# RideLink – Software Requirements Specification

## 1. Functional Requirements

### 1.1 User Management
- FR01: The system shall allow users to register.
- FR02: The system shall allow users to log in and log out.
- FR03: The system shall allow users to update their profiles.
- FR04: The system shall distinguish between riders, drivers, and administrators.

### 1.2 Rider Management
- FR05: The system shall allow riders to enter pickup and destination locations.
- FR06: The system shall allow riders to request rides.
- FR07: The system shall allow riders to request deliveries.
- FR08: The system shall allow riders to view trip status.
- FR09: The system shall allow riders to view trip history.
- FR10: The system shall allow riders to cancel eligible requests.
- FR11: The system shall allow riders to rate drivers.

### 1.3 Driver Management
- FR12: The system shall allow drivers to register their information.
- FR13: The system shall allow drivers to add vehicle information.
- FR14: The system shall allow drivers to change availability.
- FR15: The system shall allow drivers to view incoming requests.
- FR16: The system shall allow drivers to accept or reject requests.
- FR17: The system shall allow drivers to update trip status.
- FR18: The system shall allow drivers to view trip history.

### 1.4 Trip Management
- FR19: The system shall store trip details.
- FR20: The system shall assign drivers to accepted trips.
- FR21: The system shall calculate and store trip fares.
- FR22: The system shall track trip statuses.

### 1.5 Payment Management
- FR23: The system shall record payments.
- FR24: The system shall store payment methods and statuses.
- FR25: The system shall allow administrators to view payment records.

### 1.6 Administration
- FR26: The system shall allow administrators to manage users.
- FR27: The system shall allow administrators to manage drivers.
- FR28: The system shall allow administrators to view trips.
- FR29: The system shall allow administrators to generate reports.

### 1.7 AI Integration
- FR30: The system shall generate summaries of completed trips using an LLM.
- FR31: The system shall provide an AI-powered customer support chatbot.
- FR32: The system shall answer customer questions using documented prompts.

## 2. Non-Functional Requirements

- NFR01: Passwords must be securely hashed.
- NFR02: User location information must be protected.
- NFR03: The system should respond efficiently.
- NFR04: The system should handle errors without losing stored data.
- NFR05: The interface should be easy to use.
- NFR06: The application should have organized and maintainable code.
- NFR07: The database should support increasing numbers of users and trips.
- NFR08: The application should be available when its services are running.
