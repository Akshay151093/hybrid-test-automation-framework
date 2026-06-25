package framework.pages;

/*
 * InvoicePage — XPath constants specific to the Invoice record page,
 * invoice creation wizard (iframe-based), and invoice-related components.
 * All locators are written for a generic Salesforce Invoice object and contain
 * no domain-specific or company-specific terminology.
 */

public final class InvoicePage {

    private InvoicePage() {}

    /* Iframe that wraps the Invoice creation wizard. */
    public static final String invoiceWizardIframeXpath =
            "//iframe[contains(@name,'vfFrameId') or contains(@title,'Invoice')]";

    /* Radio button inside the wizard by label text. {0} = option label */
    public static final String invoiceTypeRadioXpathFormat =
            "//label[contains(text(),''{0}'')]//preceding-sibling::input[@type=''radio'']";

    /* 'Next' button inside the wizard footer. */
    public static final String wizardNextButtonXpath =
            "//div[contains(@class,'btnContainer')]//input[@value='Next']";

    /* 'Save' button inside the wizard popup/footer. */
    public static final String wizardSaveButtonXpath =
            "//div[contains(@class,'btnContainer')]//input[@value='Save']";

    /* Invoice status field value. */
    public static final String invoiceStatusXpath =
            "//span[text()='Status']//ancestor::div[contains(@class,'slds-form-element_readonly')]" +
                    "//span//slot//lightning-formatted-text";

    /* Invoice total amount field value. */
    public static final String invoiceTotalAmountXpath =
            "//span[text()='Total Amount']//ancestor::div[contains(@class,'slds-form-element_readonly')]" +
                    "//span//slot//lightning-formatted-text";

    /* Invoice number field value (header). */
    public static final String invoiceNumberXpath =
            "//div[contains(@class,'slds-page-header')]//h1//slot//span";

    /* 'Adjust Invoice' header button. */
    public static final String adjustInvoiceButtonXpath =
            "//lightning-button/button[text()='Adjust Invoice']";

    /* Reason field input inside the adjustment form. */
    public static final String adjustmentReasonInputXpath =
            "//label[text()='Reason']//parent::div/div/textarea";

    /* Save button inside the adjustment modal. */
    public static final String adjustmentSaveButtonXpath =
            "//div[contains(@class,'modal-footer')]/button/span[text()='Save']";

    /* 'Cancel Invoice' header button. */
    public static final String cancelInvoiceButtonXpath =
            "//lightning-button/button[text()='Cancel Invoice']";

    /* 'Approve Invoice' history button. */
    public static final String approvalHistoryButtonXpathFormat =
            "//lightning-button/button[text()=''{0}'']";

    /* 'Reject Cancellation' header button. */
    public static final String rejectCancellationButtonXpath =
            "//lightning-button/button[text()='Reject Cancellation']";

    /* Cancellation reason textarea in the cancellation modal. */
    public static final String cancellationReasonXpath =
            "//label[text()='Cancellation Reason']//parent::div/div/textarea";

    /* 'Submit for Approval' button on the Invoice record. */
    public static final String submitForApprovalButtonXpath =
            "//lightning-button/button[text()='Submit for Approval']";

    /* 'Submit' confirmation button inside the approval modal. */
    public static final String approvalSubmitConfirmButtonXpath =
            "//div[contains(@class,'modal-footer')]/button/span[text()='Submit']";

    /* Journal Lines related list header link. */
    public static final String journalLinesRelatedListXpath =
            "//div[contains(@class,'active')]//span[text()='Journal Lines']//ancestor::article//a";

    /* Journal Lines table body rows. */
    public static final String journalLinesTableRowsXpath =
            "//div[contains(@class,'active')]//table/tbody/tr";

    /* Journal line cell by row and column index. {0} = row, {1} = col */
    public static final String journalLineCellXpathFormat =
            "//div[contains(@class,''active'')]//table/tbody/tr[{0}]/td[{1}]//span";
}
