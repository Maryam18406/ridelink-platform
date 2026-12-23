# RideLink – Functional Requirements

FR1 – Register user (M): New users must be able to create an account by providing their personal information.

FR2 – Login (M): Users must be able to log in securely using their email and password.

FR3 – Manage user information (M): The system must allow users to view and update their personal information.

FR4 – Register driver (M): Drivers must be able to register and provide the required driving information.

FR5 – Manage driver information (M): The system must store driver information and keep track of driver accounts.

FR6 – Register vehicle (M): Drivers must be able to add their vehicle information to the system.

FR7 – Manage vehicle information (M): The system must store vehicle details and their availability status.

FR8 – Request a ride (M): Riders must be able to request a ride by entering their pickup and destination locations.

FR9 – Request delivery (M): Riders must be able to request delivery services by providing pickup and delivery information.

FR10 – Check driver availability (M): The system must check which drivers are available to accept new requests.

FR11 – Assign driver (M): The system must assign an available driver to an accepted trip.

FR12 – Accept or reject requests (M): Drivers must be able to accept or reject incoming ride and delivery requests.

FR13 – Cancel trip (S): Riders must be able to cancel a trip according to the cancellation rules.

FR14 – Track trip status (M): The system must keep track of trip progress, including pending, accepted, ongoing, completed and cancelled.

FR15 – Record trip details (M): The system must store pickup location, destination, trip date, distance and other relevant information.

FR16 – Calculate trip fare (M): The system must calculate the total cost of each trip.

FR17 – Record payment (M): The system must record payment information and payment status.

FR18 – View trip history (S): Riders and drivers should be able to view their previous trips.

FR19 – Rate driver (S): Riders should be able to rate drivers after completing a trip.

FR20 – Manage payments (M): Administrators must be able to view and manage payment records.

FR21 – Generate reports (S): Administrators should be able to generate reports about trips, drivers and payments.

FR22 – Generate trip summaries (S): The AI system should generate summaries of completed trips using the OpenAI API.

FR23 – Customer support chatbot (S): The system should provide an AI chatbot to answer customer questions and handle support requests.

FR24 – Manage users (M): Administrators must be able to manage rider and driver accounts.

FR25 – Manage trip requests (M): Administrators must be able to monitor and manage trip requests.

FR26 – Driver availability management (M): Drivers must be able to change their availability status between online and offline.

FR27 – Send notifications (S): The system should notify riders and drivers about important trip updates.

# RideLink – Non-Functional Requirements

NFR1 – Security (M): User information, passwords and payment details must be protected against unauthorized access.

NFR2 – Data backup (M): The system must regularly back up important data to prevent permanent data loss.

NFR3 – Fast response time (S): The system should respond quickly to user requests to provide an efficient experience.

NFR4 – Authentication (M): The system must authenticate users before allowing access to protected features.

NFR5 – Availability (S): The system should be available whenever users need to access its services.

NFR6 – Privacy (M): Riders' and drivers' location information must be protected and only accessed when necessary.

NFR7 – Reliability (M): The system must process ride requests and payments accurately without losing important information.

NFR8 – Usability (S): The application should provide a simple and user-friendly interface.

NFR9 – Maintainability (S): The system should be organized into separate modules to make future updates easier.

NFR10 – Scalability (S): The system should support increasing numbers of users, drivers and trips.
