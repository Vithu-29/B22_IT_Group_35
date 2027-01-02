@registration @registration-ui
Feature: Client Registration UI

  @ACC-UI-001
  Scenario: Create a new Client from the registration form
    When a guest opens the client registration page
    And the guest submits valid unique registration details with fullName "Anush Thambimuthu", password "Anush1234"
    Then the registration browser should navigate to "/client/login"
    And the registration page should display "Registration successful. Please log in."
    And the new client should not be signed in

  @ACC-UI-002
  Scenario: Show all required registration errors
    When a guest opens the client registration page
    And the guest submits the empty registration form
    Then registration field "fullName" should show the error "Full name is required"
    And registration field "email" should show the error "Email is required"
    And registration field "username" should show the error "Username is required"
    And registration field "password" should show the error "Password is required"
    And registration field "confirmPassword" should show the error "Please confirm your password"
    And the registration browser should remain on "/client/register"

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
    Then registration field "username" should show the error "Username must be between 4 and 20 characters"
    And the registration browser should remain on "/client/register"

  @ACC-UI-005
  Scenario: Reject a long email before testing its format
    When a guest opens the client registration page
    And the guest fills registration with a 101-character invalid email
    And the guest clicks Submit on the registration form
    Then registration field "email" should show the error "Email must not exceed 100 characters"
    And the registration browser should remain on "/client/register"

  @ACC-UI-006
  Scenario: Keep spaces significant in password confirmation
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", unique email, unique username, password "Anush1234", confirmPassword "Anush1234 "
    And the guest clicks Submit on the registration form
    Then registration field "confirmPassword" should show the error "Passwords do not match"
    And the registration browser should remain on "/client/register"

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
    Then registration field "email" should show the error "Please enter a valid email address"
    And the registration browser should remain on "/client/register"

  @ACC-UI-010
  Scenario: Reject an email reserved by an inactive account
    Given an inactive client exists for the registration page
    When a guest opens the client registration page
    And the guest fills registration with the inactive client's email
    And the guest clicks Submit on the registration form
    Then registration field "email" should show the error "Email is already registered"
    And the registration browser should remain on "/client/register"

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
    Then registration field "username" should show the error "Username is already taken"
    And the registration browser should remain on "/client/register"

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
    Then registration field "password" should show the error "Password must be between 8 and 20 characters"
    And the registration browser should remain on "/client/register"

  @ACC-UI-015
  Scenario: Show the missing-uppercase error
    When a guest opens the client registration page
    And the guest fills registration with fullName "Anush Thambimuthu", unique email, unique username, password "anush1234", confirmPassword "anush1234"
    And the guest clicks Submit on the registration form
    Then registration field "password" should show the error "Password must contain at least one uppercase letter, one lowercase letter and one number"
    And the registration browser should remain on "/client/register"