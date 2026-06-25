Feature: Account Management
  # Covers creation, validation, and update flows for the Account object.
  # All scenarios are data-driven from Excel via TestDataManager.

  Background:
    When navigate to home page

  @Regression @Account @smoke
  Scenario: Verify user can create a new Account successfully
    And select object "Accounts" through app launcher
    And click "New" object list view button
    And fill form "New_Account" from file "Demo_Data" sheet "Account_Input"
    And click "Save" button
    And switch to 'Details' tab on dynamic page layout
    And verify expected result "Account_Created" from file "Demo_Data" sheet "Account_Output"
    And save created data "Account Name" to file "Demo_Data" sheet "Created_Data" label "Account"

  @Regression @Account
  Scenario: Verify required field validation on Account creation
    And select object "Accounts" through app launcher
    And click "New" object list view button
    And click "Save" button
    And verify expected message "Account_RequiredFieldError" from file "Demo_Data" sheet "Account_Output"

  @Regression @Account
  Scenario: Verify user can edit an existing Account
    And select created "Accounts" label "Account" using global search file "Demo_Data" sheet "Created_Data"
    And click "Edit" lightning button
    And fill form "Edit_Account" from file "Demo_Data" sheet "Account_Input"
    And click "Save" button
    And switch to 'Details' tab on dynamic page layout
    And verify expected result "Account_Updated" from file "Demo_Data" sheet "Account_Output"
