package tests.steps.standard;

import framework.setup.driver.Driver;
import framework.utils.*;
import io.cucumber.java.en.And;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.MessageFormat;
import java.util.*;

import static framework.pages.StandardPage.*;

/*
 * StandardPageSteps — Cucumber step definitions for Salesforce standard record
 * page interactions: related lists, forms (fill + verify), buttons, picklists,
 * and list views.
 * All steps delegate to utility classes — no Selenium API calls are made here.
 * A random run_id is generated per scenario instance so test data rows are
 * uniquely identified across parallel or sequential runs.
 */

public class StandardPageSteps {

    private static final Logger log = LoggerFactory.getLogger(StandardPageSteps.class);

    private final ElementActions   elementActions;
    private final TestDataManager  testDataManager;
    private final Assertions       assertions;
    private final LightningActions lightningActions;
    private final BrowserActions   browserActions;
    private final LightningWaitHelper lightningWait;

    public StandardPageSteps() {
        elementActions   = new ElementActions(Driver.getDriver());
        testDataManager  = new TestDataManager();
        Integer run_id = 100_000 + new Random().nextInt(900_000);
        testDataManager.setRunId(run_id);
        assertions       = new Assertions();
        lightningActions = new LightningActions(Driver.getDriver());
        browserActions   = new BrowserActions(Driver.getDriver());
        lightningWait    = new LightningWaitHelper(Driver.getDriver());
    }

    /*
     * Expands and opens a related list section by name on the current record page.
     * Handles the 'Show All' expand link if the list is collapsed.
     */
    @And("click related list {string}")
    public void clickRelatedList(String relatedList) {
        log.info("Step | clickRelatedList | START | relatedList={}", relatedList);
        browserActions.refreshPage();
        lightningWait.waitForRecordFlexipage();
        elementActions.clickIfPresent(relatedListShowAllXpath, 5);
        String relatedListXpath = MessageFormat.format(relatedListXpathFormat, relatedList);
        elementActions.jsClickElementWithClosestTextLength(relatedListXpath, relatedList);
        lightningWait.waitForLightningReady();
        log.info("Step | clickRelatedList | SUCCESS | relatedList={}", relatedList);
    }

    /*
     * Fills a Salesforce edit/create form by reading field-value pairs from the
     * Excel sheet under the given test data label. Handles text inputs, picklists,
     * lookups, and checkboxes by detecting the field type at runtime.
     * {string} testDataLabel = row key in the Excel sheet
     * {string} file = Excel workbook name
     * {string} sheet = sheet name
     */
    @And("fill form {string} from file {string} sheet {string}")
    public void fillForm(String testDataLabel, String file, String sheet) {
        log.info("Step | fillForm | START | label={} | file={} | sheet={}", testDataLabel, file, sheet);
        LinkedHashMap<String, String> formData = testDataManager.getTestData(testDataLabel, file, sheet);
        Objects.requireNonNull(formData, "No test data found for label: " + testDataLabel);
        lightningWait.waitForFlexipageEditableForm();
        for (Map.Entry<String, String> entry : formData.entrySet()) {
            String label = entry.getKey();
            String value = testDataManager.replaceRunId(entry.getValue());
            String inputXpath    = MessageFormat.format(formInputLabelXpathFormat, label);
            String dropdownXpath = MessageFormat.format(formDropdownXpathFormat, label);
            String lookupXpath   = MessageFormat.format(formLookupXpathFormat, label);
            String optionXpath   = MessageFormat.format(dropdownSelectionXpathFormat, label, value);
            if (elementActions.isPresent(dropdownXpath)) {
                elementActions.click(dropdownXpath);
                elementActions.click(optionXpath);
                log.debug("fillForm | picklist | label={} | value={}", label, value);
            } else if (elementActions.isPresent(lookupXpath)) {
                String showAllXpath  = MessageFormat.format(formLookupShowAllXpathFormat, label);
                String clearXpath    = MessageFormat.format(formLookupClearSelectionXpathFormat, label);
                elementActions.clickIfPresent(clearXpath, 2);
                elementActions.type(lookupXpath, value);
                lightningWait.waitForLightningReady();
                String firstRowXpath = MessageFormat.format(formLookupTableFirstRowXpathFormat, value);
                if (elementActions.isPresent(firstRowXpath)) {
                    elementActions.click(firstRowXpath);
                } else {
                    elementActions.clickIfPresent(showAllXpath, 3);
                    lightningWait.waitForLightningReady();
                    elementActions.click(firstRowXpath);
                }
                log.debug("fillForm | lookup | label={} | value={}", label, value);
            } else if (elementActions.isPresent(inputXpath)) {
                elementActions.type(inputXpath, value);
                log.debug("fillForm | input | label={} | value={}", label, value);
            } else {
                log.warn("fillForm | SKIP | no matching element | label={}", label);
            }
        }
        log.info("Step | fillForm | SUCCESS | label={}", testDataLabel);
    }

    /* Clicks a standard object list view action button (e.g. 'New'). {string} = button label */
    @And("click {string} object list view button")
    public void clickObjectListViewButton(String buttonLabel) {
        log.info("Step | clickListViewButton | button={}", buttonLabel);
        String xpath = MessageFormat.format(stdButtonTitleXpathFormat, buttonLabel);
        elementActions.click(xpath);
        lightningWait.waitForFlexipageEditableForm();
    }

    /* Clicks a Lightning header button on a record page. {string} = button label */
    @And("click {string} lightning button")
    public void clickLightningButton(String buttonLabel) {
        log.info("Step | clickLightningButton | button={}", buttonLabel);
        String xpath = MessageFormat.format(lightningHeaderButtonXpathFormat, buttonLabel);
        elementActions.click(xpath);
        lightningWait.waitForLightningReady();
    }

    /* Clicks a standard button (title or visible text). {string} = button label */
    @And("click {string} button")
    public void clickButton(String buttonLabel) {
        log.info("Step | clickButton | button={}", buttonLabel);
        String byTitle = MessageFormat.format(stdButtonTitleXpathFormat, buttonLabel);
        String byText  = MessageFormat.format(stdButtonTextXpathFormat, buttonLabel);
        String modal1  = MessageFormat.format(modalFooterButtonXpathFormat, buttonLabel);
        elementActions.clickFirstAvailableElement(byTitle, byText, modal1);
        lightningWait.waitForLightningReady();
    }

    /* Clicks the most recently added record in the active related list or list view. */
    @And("select newly added {string}")
    public void selectNewlyAddedRecord(String recordNameHint) {
        log.info("Step | selectNewlyAdded | hint={}", recordNameHint);
        String xpath = MessageFormat.format(firstColRecordXpathFormat, recordNameHint);
        lightningActions.safeClickHyperlink(xpath);
        lightningWait.waitForRecordFlexipage();
    }

    /* Clicks the first record link in the active list view. */
    @And("select newly added record")
    public void selectFirstRecord() {
        log.info("Step | selectFirstRecord");
        lightningActions.safeClickHyperlink(listViewRecordXpath);
        lightningWait.waitForRecordFlexipage();
    }

    /*
     * Reads a table (Journal Lines, Related List grid) from the current page and
     * compares every cell against expected values in the Excel sheet.
     * Uses soft assertions so all row/column mismatches are reported together.
     * {string} file = Excel workbook name
     * {string} sheet = sheet name containing the expected table data
     */
    @And("verify expected output {string} on Journals from file {string} sheet {string}")
    public void verifyJournalOutput(String testDataLabel, String file, String sheet) {
        log.info("Step | verifyJournalOutput | file={} | sheet={}", file, sheet);
        List<List<String>> expectedTable = testDataManager.getTestDataTable(testDataLabel, file, sheet);
        List<List<String>> actualTable   = getTableFromPage();
        assertions.assertTableEqualsSoft("Journal Lines", expectedTable, actualTable);
        log.info("Step | verifyJournalOutput | DONE");
    }

    /*
     * Reads all visible rows and columns from the active Lightning datatable.
     * Returns a List of rows, each row being a List of cell text values.
     */
    private List<List<String>> getTableFromPage() {
        List<List<String>> table = new ArrayList<>();
        int row = 1;
        while (true) {
            String firstCellXpath = MessageFormat.format(rlTableCellXpathFormat, row, 1);
            if (!elementActions.isPresent(firstCellXpath)) break;
            List<String> rowData = new ArrayList<>();
            int col = 1;
            while (true) {
                String cellXpath = MessageFormat.format(rlTableCellXpathFormat, row, col);
                if (!elementActions.isPresent(cellXpath)) break;
                rowData.add(elementActions.getText(cellXpath));
                col++;
            }
            table.add(rowData);
            row++;
        }
        return table;
    }
}
