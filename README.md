Smart Expense Tracker
A Spring Boot-based expense tracking application that helps users manage
their daily expenses and use the Google Gemini API to suggest expense
categories.
Features
- Add, view, update, and delete expenses
- Store expense records in a MySQL database
- Organize expenses by category and date
- Generate AI-based category suggestions using the Google Gemini API
- Store the AI-suggested category with the expense record
Tech Stack
- Backend: Java, Spring Boot
- Database: MySQL
- ORM: Spring Data JPA / Hibernate
- AI integration: Google Gemini API
- Build tool: Maven
Project Structure
Smart-Expense-Tracker/
├── src/
│   └── main/
│       ├── java/
│       │   └── .../
│       │       ├── Controller/
│       │       ├── Entity/
│       │       ├── Repository/
│       │       └── Service/
│       └── resources/
│           └── application.properties
├── pom.xml
└── README.md
The package and folder names above are illustrative. Adjust them to
match your actual project structure.

Prerequisites
- Java version compatible with your project
- Maven (or the included Maven Wrapper)
- MySQL Server
- A Google Gemini API key
Setup and Run
1. Clone the repository
git clone https://github.com/kpGit01/Smart-Expense-Tracker.git
cd Smart-Expense-Tracker
If you uploaded this project to a different repository, replace the URL
above with that repository's URL.
2. Create the database
Create a MySQL database:
CREATE DATABASE expense_tracker_db;
3. Configure environment variables
Set these environment variables before starting the application:
DB_URL=jdbc:mysql://localhost:3306/expense_tracker_db
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password
GEMINI_API_KEY=your_gemini_api_key
In your application.properties, reference the variables rather than
writing secrets directly:
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

# Use the Gemini property name expected by your integration.
# Example:
# spring.ai.google.genai.api-key=${GEMINI_API_KEY}
The exact Gemini configuration property depends on the Google Gemini /
Spring AI dependency and version used in this project. Keep the property
that matches your implementation.

Important: Never commit your real Gemini API key, database password,
or other credentials to GitHub. If a real key has already been pushed to
a public repository, revoke it and generate a new one.
4. Run the application
Using Maven:
mvn spring-boot:run
Or, if the project includes the Maven Wrapper:
./mvnw spring-boot:run
On Windows:
mvnw.cmd spring-boot:run
The application will usually start at:
http://localhost:8080
API
The expense controller uses the base path:
/api/expenses
Add the actual endpoint paths, HTTP methods, request examples, and
response examples here once confirmed from the controller code.
Configuration Notes
- Ensure MySQL is running before starting the application.
- Confirm the database name and credentials match your local
  environment.
- Configure a valid Gemini API key through an environment variable.
- Do not share your API key in screenshots, source code, README files,
  or public commits.
Future Improvements
- Expense reports and monthly analytics
- Search and filter expenses
- Charts for category-wise spending
- Improved validation and error handling
- Authentication and user-specific expense records
Author
Kuldeep Singh Rajput
- GitHub: kpGit01
- LinkedIn:
  kuldeeprajput2025
