# B22_IT_Group_35

Automated API and UI test suite for an administration and client management application. The project uses Java, Maven, Cucumber/JUnit, Selenium WebDriver, REST Assured, Allure, and Jenkins.

## Technology Stack

- Java 21
- Apache Maven
- Cucumber 7
- JUnit 4
- Selenium WebDriver 4
- REST Assured 5
- Jackson
- Allure Cucumber 7 JVM
- Google Chrome
- Jenkins

## Test Coverage

| Area | Feature files | Test runner |
| --- | --- | --- |
| Client | `client_api.feature`, `client_ui.feature` | `ClientTestRunner` |
| Client Registration | `client_registration_api.feature`, `client_registration_ui.feature` | `RegistrationTestRunner` |
| Users | `admin_users_api.feature`, `admin_users_ui.feature` | `UsersTestRunner` |
| Plants | `admin_plant_api.feature`, `admin_plant_ui.feature` | `PlantTestRunner` |
| Categories | `admin_category_api.feature`, `admin_category_ui.feature` | `CategoryTestRunner` |
| Sales | `admin_sales_api.feature`, `admin_sales_ui.feature` | `SalesTestRunner` |

The suite contains API scenarios, browser-based UI scenarios, step definitions, reusable page objects, and shared configuration.

## Project Structure

```text
B22_IT_Group_35/
├── Jenkinsfile
├── pom.xml
├── README.md
├── src/
│   ├── main/java/com/qa/Main.java
│   └── test/
│       ├── java/
│       │   ├── pages/          # Selenium page objects
│       │   ├── runners/        # Cucumber/JUnit test runners
│       │   ├── stepdefinitions/ # API and UI step definitions
│       │   └── utils/          # Configuration and WebDriver helpers
│       └── resources/
│           ├── features/       # Gherkin feature files
│           ├── allure.properties
│           └── config.properties.example
└── target/
    ├── classes/
    ├── test-classes/
    ├── allure-results/
    └── cucumber-*-report.html
```

Generated directories under `target/` should not be committed as source. `target/test-classes/pages/RegistrationPage.class` and `target/test-classes/runners/UsersTestRunner.class` are compiled Java artifacts produced by Maven.

## Prerequisites

Install the following before running the tests:

- JDK 21
- Maven 3.9 or a compatible Maven release
- Google Chrome
- Access to the application under test
- Valid credentials for the configured admin and client accounts

Check installations with:

```powershell
java -version
mvn -version
google-chrome --version
```

On Windows, the Chrome command may not be available globally. Selenium Manager can resolve a compatible ChromeDriver from Chrome when internet access is available.

## Configuration

Create `src/test/resources/config.properties` from the example file:

```powershell
Copy-Item src/test/resources/config.properties.example src/test/resources/config.properties
```

Example configuration:

```properties
baseUrl=http://localhost:8080
adminUsername=YOUR_ADMIN_USERNAME
adminPassword=YOUR_ADMIN_PASSWORD
clientUsername=YOUR_CLIENT_USERNAME
clientPassword=YOUR_CLIENT_PASSWORD
headless=false
timeoutSeconds=10
```

Configuration resolution order:

1. JVM system properties
2. Environment variables
3. `src/test/resources/config.properties`
4. Built-in defaults for optional values

Supported environment variables:

| Property | Environment variable |
| --- | --- |
| `baseUrl` | `BASE_URL` |
| `adminUsername` | `ADMIN_USERNAME` |
| `adminPassword` | `ADMIN_PASSWORD` |
| `clientUsername` | `CLIENT_USERNAME` |
| `clientPassword` | `CLIENT_PASSWORD` |
| `headless` | `HEADLESS` |
| `timeoutSeconds` | `TIMEOUT_SECONDS` |

JVM properties are also accepted:

```powershell
mvn clean test "-DbaseUrl=http://localhost:8080" "-DadminUsername=admin" "-DadminPassword=password" "-DclientUsername=client" "-DclientPassword=password" "-Dheadless=true"
```

Do not commit real credentials. `config.properties` must remain local or be supplied through CI secrets.

## Running Tests

From the repository root, run the complete suite:

```powershell
mvn clean test
```

Run all tests in headless Chrome:

```powershell
mvn clean test "-Dheadless=true"
```

Maven Surefire includes classes whose names end in `TestRunner.java`. To run one module:

```powershell
mvn clean test "-Dtest=RegistrationTestRunner"
mvn clean test "-Dtest=UsersTestRunner"
mvn clean test "-Dtest=ClientTestRunner"
mvn clean test "-Dtest=PlantTestRunner"
mvn clean test "-Dtest=CategoryTestRunner"
mvn clean test "-Dtest=SalesTestRunner"
```

The runner tag expressions exclude scenarios that require manual setup or preconditions. For example:

```powershell
mvn clean test "-Dtest=RegistrationTestRunner"
mvn clean test "-Dtest=UsersTestRunner"
```

## Jenkins

The `Jenkinsfile` runs the suite on a Jenkins agent configured with JDK 21 and Maven 3.9.

The Jenkins test stage:

- checks out the `main` branch
- executes Maven tests
- enables headless Chrome
- excludes manually maintained scenarios
- publishes Allure results

Expected Jenkins command:

```bat
mvn clean test -Dheadless=true -Dcucumber.filter.tags="not @manual-empty-sales and not @manual-db-dates and not @manual-client-purchase and not @manual-inactive-user and not @manual-new-client"
```

## Test Reports

Each Cucumber runner writes an HTML report under `target/`:

- `target/cucumber-registration-report.html`
- `target/cucumber-users-report.html`
- `target/cucumber-client-report.html`
- `target/cucumber-plant-report.html`
- `target/cucumber-category-report.html`
- `target/cucumber-sales-report.html`

Allure result files are generated in `target/allure-results`. Generate or serve the Allure report with:

```powershell
mvn allure:report
mvn allure:serve
```

## Manual and Environment-Dependent Scenarios

Some scenarios are excluded by Cucumber tags because they depend on a specific database state or manual preconditions:

- `@manual-empty-sales`
- `@manual-db-dates`
- `@manual-client-purchase`
- `@manual-inactive-user`
- `@manual-new-client`
- `@empty-db`
- `@empty-plants-db`
- `@manual-sales-precondition`

Before running the suite against a shared or persistent environment, verify that required users, clients, categories, plants, sales data, and database state exist or are cleaned up according to the scenario definitions.

## Troubleshooting

### Missing configuration

Create `config.properties` or set the required system properties/environment variables. `Config.java` reports missing required values when a test starts.

### Browser will not start

Verify that Google Chrome is installed and try headless mode:

```powershell
mvn clean test "-Dheadless=true"
```

Also verify that Selenium Manager or the network can obtain a compatible ChromeDriver.

### Application is unreachable

Confirm that `baseUrl` points to the running application and that the application is reachable from the test machine or Jenkins agent.

### Tests run slowly or fail on waits

Increase `timeoutSeconds` where application response time is slower than ten seconds:

```powershell
mvn clean test "-DtimeoutSeconds=20"
```
