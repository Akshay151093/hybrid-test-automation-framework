package tests.steps.modules;

import framework.setup.driver.Driver;
import framework.utils.*;
import io.cucumber.java.en.And;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.Map;

import static framework.pages.InvoicePage.*;
import static framework.pages.StandardPage.*;

/*
 * InvoiceSteps — Cucumber step definitions specific to the Invoice module.
 * Covers:
 *   - Invoice wizard (radio selection, form fill inside iframe)
 *   - Invoice adjustment and cancellation flows
 *   - Approval process steps for invoices
 * Uses the same utility layer as all other step classes — no direct Selenium calls.
 */
public class InvoiceSteps {

    private static final Logger log = LoggerFactory.getLogger(InvoiceSteps.class);

    private final ElementActions      elementActions;
    private final TestDataManager     testDataManager;
    private final LightningWaitHelper lightningWait;
    private final BrowserActions      browserActions;

    public InvoiceSteps() {
        elementActions  = new ElementActions(Driver.getDriver());
        testDataManager = new TestDataManager();
        lightningWait   = new LightningWaitHelper(Driver.getDriver());
        browserActions  = new BrowserActions(Driver.getDriver());
    }

    /*
     * Clicks a radio button inside the invoice type selection wizard.
     * The wizard runs inside an iframe; this step expects the caller to have
     * already switched context into the iframe via "switch to iframe".
     * {string} = radio option label (e.g. "Manual", "Bulk")
     */
    @And("click {string} invoice radio button")
    public void clickInvoiceRadioButton(String radioLabel) {
        log.info("Step | clickInvoiceRadio | label={}", radioLabel);
        String xpath = MessageFormat.format(invoiceTypeRadioXpathFormat, radioLabel);
        elementActions.click(xpath);
    }

    /*
     * Fills the invoice creation form inside the wizard iframe.
     * Works identically to fillForm in StandardPageSteps but scoped to
     * the invoice-specific field layout.
     * {string} testDataLabel = row key in the Excel sheet
     * {string} file = Excel workbook name
     * {string} sheet = sheet name
     */
    @And("fill invoice {string} from file {string} sheet {string}")
    public void fillInvoiceForm(String testDataLabel, String file, String sheet) {
        log.info("Step | fillInvoiceForm | START | label={} | file={} | sheet={}", testDataLabel, file, sheet);
        LinkedHashMap<String, String> formData = testDataManager.getTestData(testDataLabel, file, sheet);
        lightningWait.waitForFlexipageEditableForm();
        for (Map.Entry<String, String> entry : formData.entrySet()) {
            String label = entry.getKey();
            String value = entry.getValue();
            String inputXpath    = MessageFormat.format(formInputLabelXpathFormat, label);
            String dropdownXpath = MessageFormat.format(formDropdownXpathFormat, label);
            String lookupXpath   = MessageFormat.format(formLookupXpathFormat, label);
            String optionXpath   = MessageFormat.format(dropdownSelectionXpathFormat, label, value);
            if (elementActions.isPresent(dropdownXpath)) {
                elementActions.click(dropdownXpath);
                elementActions.click(optionXpath);
            } else if (elementActions.isPresent(lookupXpath)) {
                elementActions.type(lookupXpath, value);
                lightningWait.waitForLightningReady();
                String firstRowXpath = MessageFormat.format(formLookupTableFirstRowXpathFormat, value);
                elementActions.click(firstRowXpath);
            } else if (elementActions.isPresent(inputXpath)) {
                elementActions.type(inputXpath, value);
            }
            log.debug("fillInvoiceForm | field={} | value={}", label, value);
        }
        log.info("Step | fillInvoiceForm | SUCCESS | label={}", testDataLabel);
    }

    /*
     * Clicks the 'Save' button inside the invoice wizard popup.
     * Uses the wizard-specific Save locator, not the standard modal footer.
     */
    @And("click {string} popup button")
    public void clickPopupSaveButton(String buttonLabel) {
        log.info("Step | clickPopupButton | label={}", buttonLabel);
        elementActions.click(wizardSaveButtonXpath);
        browserActions.switchToParentWindow();
        lightningWait.waitForLightningReady();
    }

    /*
     * Fills the Invoice Adjustment form from Excel data.
     * The adjustment panel opens as a full-page form (not a modal).
     * {string} testDataLabel = row key in the Excel sheet
     * {string} file = Excel workbook name
     * {string} sheet = sheet name
     */
    @And("fill invoice adjustment {string} from file {string} sheet {string}")
    public void fillInvoiceAdjustmentForm(String testDataLabel, String file, String sheet) {
        log.info("Step | fillAdjustmentForm | START | label={}", testDataLabel);
        LinkedHashMap<String, String> formData = testDataManager.getTestData(testDataLabel, file, sheet);
        lightningWait.waitForFlexipageEditableForm();

        for (Map.Entry<String, String> entry : formData.entrySet()) {
            String label = entry.getKey();
            String value = entry.getValue();
            String inputXpath = MessageFormat.format(formInputLabelXpathFormat, label);
            if (elementActions.isPresent(inputXpath)) {
                elementActions.type(inputXpath, value);
            }
            log.debug("fillAdjustmentForm | field={} | value={}", label, value);
        }
        log.info("Step | fillAdjustmentForm | SUCCESS | label={}", testDataLabel);
    }

    /* Clicks the Save button inside the adjustment form. */
    @And("click invoice adjustment {string} button")
    public void clickAdjustmentButton(String buttonLabel) {
        log.info("Step | clickAdjustmentButton | label={}", buttonLabel);
        elementActions.click(adjustmentSaveButtonXpath);
        lightningWait.waitForLightningReady();
    }

    /*
     * Fills the Invoice Cancellation modal form from Excel data.
     * {string} testDataLabel = row key in the Excel sheet
     * {string} file = Excel workbook name
     * {string} sheet = sheet name
     */
    @And("fill cancellation {string} from file {string} sheet {string}")
    public void fillCancellationForm(String testDataLabel, String file, String sheet) {
        log.info("Step | fillCancellationForm | START | label={}", testDataLabel);
        LinkedHashMap<String, String> formData = testDataManager.getTestData(testDataLabel, file, sheet);
        for (Map.Entry<String, String> entry : formData.entrySet()) {
            String value = entry.getValue();
            elementActions.type(cancellationReasonXpath, value);
            log.debug("fillCancellationForm | reason={}", value);
        }
        log.info("Step | fillCancellationForm | SUCCESS | label={}", testDataLabel);
    }

    /*
     * Clicks a button inside the Approval History related list by its label.
     * Used for 'Approve', 'Reject', and 'Reject Cancellation' approval actions.
     * {string} = button label
     */
    @And("click {string} standard button")
    public void clickApprovalHistoryButton(String buttonLabel) {
        log.info("Step | clickApprovalHistoryButton | label={}", buttonLabel);
        String xpath = MessageFormat.format(approvalHistoryButtonXpathFormat, buttonLabel);
        elementActions.click(xpath);
        lightningWait.waitForLightningReady();
    }

    /*
     * Saves the visible invoice name (record number) from the page header
     * into the Excel data file for use in subsequent search/navigation steps.
     * {string} file  = Excel workbook name
     * {string} sheet = sheet name
     * {string} label = key to store the value under
     */
    @And("save created data {string} to file {string} sheet {string} label {string}")
    public void saveInvoiceNameToFile(String fieldName, String file, String sheet, String label) {
        log.info("Step | saveInvoiceName | START | field={} | label={}", fieldName, label);
        String actualValue = elementActions.getText(invoiceNumberXpath);
        testDataManager.updateValueByKey(label, actualValue, true, false, file, sheet);
        log.info("Step | saveInvoiceName | SUCCESS | label={} | value={}", label, actualValue);
    }
}

