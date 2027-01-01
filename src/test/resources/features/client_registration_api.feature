@registration @registration-api
Feature: Client Registration API

  @ACC-API-001
  Scenario: Create an active Client account
    When a guest registers with unique fullName "Anush Thambimuthu", password "Anush1234" and confirmPassword "Anush1234"
    Then registration API response status should be 201
    And registration API response success should be true
    And registration API response message should be "Registration successful. Please log in."
    And registration API response data.role should be "CLIENT"
    And registration API response data.status should be "ACTIVE"

  @ACC-API-002
  Scenario: Trim identity fields during registration
    When a guest registers with padded unique identity fields and password "Anush1234"
    Then registration API response status should be 201
    And registration API response success should be true
    And registration API response identity fields should be trimmed

  @ACC-API-003
  Scenario: Reject a one-character full name
    When a guest registers with fullName "A", unique email, unique username, password "Anush1234", confirmPassword "Anush1234"
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "fullName" should be "Full name must be between 2 and 50 characters"

  @ACC-API-004
  Scenario: Reject an email without a valid suffix
    When a guest registers with fullName "Anush Thambimuthu", email "anush24@gmail.c", unique username, password "Anush1234", confirmPassword "Anush1234"
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "email" should be "Please enter a valid email address"

  @ACC-API-005
  Scenario: Reject an existing email regardless of case
    Given a client is already registered via API
    When a guest registers using the existing email in uppercase and a unique username
    Then registration API response status should be 409
    And registration API response success should be false
    And registration API response error for "email" should be "Email is already registered"

  @ACC-API-006 @manual-inactive-user
  Scenario: Keep an inactive username reserved
    When a guest registers with fullName "Anush Thambimuthu", unique email, username "ANUSH_T", password "Anush1234", confirmPassword "Anush1234"
    Then registration API response status should be 409
    And registration API response success should be false
    And registration API response error for "username" should be "Username is already taken"

  @ACC-API-007
  Scenario: Reject a username with a hyphen
    When a guest registers with fullName "Anush Thambimuthu", unique email, username "anush-t", password "Anush1234", confirmPassword "Anush1234"
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "username" should be "Username can only contain letters, numbers and underscores"

  @ACC-API-008
  Scenario: Enforce the minimum password length
    When a guest registers with fullName "Anush Thambimuthu", unique email, unique username, password "Anush12", confirmPassword "Anush12"
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "password" should be "Password must be between 8 and 20 characters"

  @ACC-API-009
  Scenario: Require a digit in the password
    When a guest registers with fullName "Anush Thambimuthu", unique email, unique username, password "AnushTest", confirmPassword "AnushTest"
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @ACC-API-010
  Scenario: Reject a mismatched confirmation
    When a guest registers with fullName "Anush Thambimuthu", unique email, unique username, password "Anush1234", confirmPassword "Anush12345"
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "confirmPassword" should be "Passwords do not match"

  @ACC-API-011
  Scenario: Accept a 50-character full name
    When a guest registers with a 50-character fullName and unique email/username
    Then registration API response status should be 201
    And registration API response success should be true
    And registration API response data.fullName should have length 50

  @ACC-API-012
  Scenario: Reject a 51-character full name
    When a guest registers with a 51-character fullName and unique email/username
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "fullName" should be "Full name must be between 2 and 50 characters"

  @ACC-API-013
  Scenario: Accept a 20-character username
    When a guest registers with a unique 20-character username
    Then registration API response status should be 201
    And registration API response success should be true
    And registration API response data.username should have length 20

  @ACC-API-014
  Scenario: Reject a 21-character username
    When a guest registers with a unique 21-character username
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "username" should be "Username must be between 4 and 20 characters"

  @ACC-API-015
  Scenario: Require a password confirmation
    When a guest registers with fullName "Anush Thambimuthu", unique email, unique username, password "Anush1234", confirmPassword ""
    Then registration API response status should be 400
    And registration API response success should be false
    And registration API response error for "confirmPassword" should be "Please confirm your password"