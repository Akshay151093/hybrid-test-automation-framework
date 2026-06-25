Feature: Invoice Creation and Verification
  # Covers manual invoice creation, approval flow, adjustment, and journal line verification.
  # Demonstrates soft-assertion-based output validation across related lists.

  Background:
    When navigate to home page

  @Regression @Invoice @smoke
  Scenario: Verify user can create a Manual Invoice and submit for approval
    And select created "Contracts" label "Contract" using global search file "Demo_Data" sheet "Created_Data"
    And click related list "Invoices"
    And click "New" standard button
    And switch to iframe
    And wait for page to load
    And click "Manual" invoice radio button
    And click "Next" button
    And fill invoice "Manual_Invoice" from file "Demo_Data" sheet "Invoice_Input"
    And click "Save" popup button
    And refresh screen
    And verify expected result "Invoice_Created" from file "Demo_Data" sheet "Invoice_Output"
    And save created data "Name" to file "Demo_Data" sheet "Created_Data" label "Invoice"

  @Regression @Invoice
  Scenario: Verify Invoice moves to Approved status and Journal Lines are generated correctly
    And select created "Invoices" label "Invoice" using global search file "Demo_Data" sheet "Created_Data"
    And click "Submit for Approval" lightning button
    And click "Submit" button
    And click related list "Approval History"
    And click "Approve" standard button
    And click "Approve" button
    And verify expected result "Invoice_Approved" from file "Demo_Data" sheet "Invoice_Output"
    And click related list "Journal Lines"
    And verify expected output on Journals from file 'Demo_Data' sheet 'Invoice_Journals'

  @Regression @Invoice
  Scenario: Verify Invoice Adjustment creates correct reversal Journal Lines
    And select created "Invoices" label "Invoice" using global search file "Demo_Data" sheet "Created_Data"
    And click "Adjust Invoice" lightning button
    And fill invoice adjustment 'Invoice_Adjustment' from file 'Demo_Data' sheet 'Invoice_Input'
    And click invoice adjustment "Save" button
    And refresh screen
    And click related list "Invoice Adjustments"
    And select newly added record
    And click related list "Journal Lines"
    And verify expected output on Journals from file 'Demo_Data' sheet 'Adjustment_Journals'
