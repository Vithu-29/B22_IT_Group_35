@registration @registration-ui
Feature: Client Registration UI

  @ACC-UI-001
  Scenario: Create a new Client from the registration form
    When a guest opens the client registration page
    And the guest submits valid unique registration details with fullName "Anush Thambimuthu", password "Anush1234"
    Then the registration browser should navigate to "/client/login"
    And the registration page should display "Registration successful. Please log in."

  @ACC-UI-002
  Scenario: Show all required registration errors
    When a guest opens the client registration page
    And the guest submits the empty registration form
    Then the registration page should display "Full name is required"
    And the registration page should display "Email is required"
    And the registration page should display "Username is required"
    And the registration page should display "Password is required"
    And the registration page should display "Please confirm your password"

  @ACC-UI-003
  Scenario: Mask both registration password fields
    When a guest opens the client registration page
    And the guest types "Anush1234" in both password fields
    Then both registration password fields should be masked

  @ACC-UI-004
  Scenario: Show the username minimum-length message
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", unique email, username "Anu", password "Anush1234", confirmPassword "Anush1234"
    And the guest clicks Submit on the registration form
    Then the registration page should display "Username must be between 4 and 20 characters"

  @ACC-UI-005
  Scenario: Reject a long email before testing its format
    When a guest opens the client registration page
    And the guest fills registration with a 101-character invalid email
    And the guest clicks Submit on the registration form
    Then the registration page should display "Email must not exceed 100 characters"

  @ACC-UI-006
  Scenario: Keep spaces significant in password confirmation
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", unique email, unique username, password "Anush1234", confirmPassword "Anush1234 "
    And the guest clicks Submit on the registration form
    Then the registration page should display "Passwords do not match"

  @ACC-UI-007
  Scenario: Accept a two-character full name
    When a guest opens the client registration page
    And the guest submits valid unique registration details with fullName "An", password "Anush1234"
    Then the registration page should display "Registration successful. Please log in."

  @ACC-UI-008
  Scenario: Redirect a signed-in Client away from registration
    Given a fresh client account is registered and signed in via UI
    When the signed-in client opens the registration page
    Then the registration browser should navigate to "/client/plants"

  @ACC-UI-009
  Scenario: Display an error for a malformed email
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", email "anush24.gmail.com", unique username, password "Anush1234", confirmPassword "Anush1234"
    And the guest clicks Submit on the registration form
    Then the registration page should display "Please enter a valid email address"
    And the registration browser should remain on "/client/register"

  @ACC-UI-010 @manual-inactive-user
  Scenario: Reject an email reserved by an inactive account
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", email "anush24@gmail.com", unique username, password "Anush1234", confirmPassword "Anush1234"
    And the guest clicks Submit on the registration form
    Then the registration page should display "Email is already registered"

  @ACC-UI-011
  Scenario: Allow an underscore in a four-character username
    When a guest opens the client registration page
    And the guest fills registration with a unique 4-character underscore username
    And the guest clicks Submit on the registration form
    Then the registration page should display "Registration successful. Please log in."

  @ACC-UI-012
  Scenario: Flag a username already held by an Admin
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", unique email, username "ADMIN", password "Anush1234", confirmPassword "Anush1234"
    And the guest clicks Submit on the registration form
    Then the registration page should display "Username is already taken"

  @ACC-UI-013
  Scenario: Accept an eight-character password
    When a guest opens the client registration page
    And the guest submits valid unique registration details with fullName "Anush Thambimuthu", password "Anush123"
    Then the registration page should display "Registration successful. Please log in."

  @ACC-UI-014
  Scenario: Reject a password longer than 20 characters
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", unique email, unique username, password "Anush1234567890123456", confirmPassword "Anush1234567890123456"
    And the guest clicks Submit on the registration form
    Then the registration page should display "Password must be between 8 and 20 characters"

  @ACC-UI-015
  Scenario: Show the missing-uppercase error
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", unique email, unique username, password "anush1234", confirmPassword "anush1234"
    And the guest clicks Submit on the registration form
    Then the registration page should display "Password must contain at least one uppercase letter, one lowercase letter and one number"