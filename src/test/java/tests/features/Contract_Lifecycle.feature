Feature: Contract Lifecycle with Approval
  # Covers end-to-end contract creation, approval flow, and status verification.
  # Demonstrates multi-step BDD scenarios with data-driven assertions.

  Background:
    When navigate to home page

  @Regression @Contract
  Scenario: Verify Contract is created and linked to Account
    And select created "Accounts" label "Account" using global search file "Demo_Data" sheet "Created_Data"
    And click related list "Contracts"
    And click "New" standard button
    And fill form "New_Contract" from file "Demo_Data" sheet "Contract_Input"
    And click "Save" button
    And switch to 'Details' tab on dynamic page layout
    And verify expected result "Contract_Created" from file "Demo_Data" sheet "Contract_Output"
    And save created data "Contract Number" to file "Demo_Data" sheet "Created_Data" label "Contract"

  @Regression @Contract
  Scenario: Verify Contract moves to Approved status through Approval Process
    And select created "Contracts" label "Contract" using global search file "Demo_Data" sheet "Created_Data"
    And click "Submit for Approval" lightning button
    And click "Submit" button
    And click related list "Approval History"
    And verify expected result "Contract_PendingApproval" from file "Demo_Data" sheet "Contract_Output"
    And click "Approve" standard button
    And click "Approve" button
    And verify expected result "Contract_Approved" from file "Demo_Data" sheet "Contract_Output"

  @Regression @Contract
  Scenario: Verify validation is thrown when mandatory Contract fields are missing
    And select created "Accounts" label "Account" using global search file "Demo_Data" sheet "Created_Data"
    And click related list "Contracts"
    And click "New" standard button
    And fill form "Contract_MissingFields" from file "Demo_Data" sheet "Contract_Input"
    And click "Save" button
    And verify expected message "Contract_ValidationError" from file "Demo_Data" sheet "Contract_Output"
