package tests.steps.common;

import framework.DataManager.reader.PropertyFileReader;
import framework.setup.driver.Driver;
import framework.utils.*;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.MessageFormat;
import java.util.*;

import static framework.pages.CommonPage.*;

/*
 * CommonSteps — Cucumber step definitions that are reused across all feature files.
 * Covers:
 *   - Session-cookie authentication and navigation
 *   - App launcher object selection
 *   - Global search for existing records
 *   - Screen refresh and tab/window management
 *   - Generic assertion steps (message and field value verification)
 * Each step delegates to a utility class (BrowserActions, ElementActions,
 * LightningActions, etc.) — this class contains no direct Selenium calls.
 */

public class CommonSteps {

    private static final Logger log = LoggerFactory.getLogger(CommonSteps.class);

    private final PropertyFileReader propertyFileReader;
    private final ElementActions elementActions;
    private final TestDataManager testDataManager;
    private final LightningWaitHelper lightningWait;
    private final BrowserActions browserActions;
    private final Assertions assertions;
    private final LightningActions lightningActions;

    public CommonSteps() {
        propertyFileReader  = PropertyFileReader.getInstance();
        elementActions      = new ElementActions(Driver.getDriver());
        testDataManager     = new TestDataManager();
        lightningWait       = new LightningWaitHelper(Driver.getDriver());
        browserActions      = new BrowserActions(Driver.getDriver());
        assertions          = new Assertions();
        lightningActions    = new LightningActions(Driver.getDriver());
    }

    /*
     * Navigates to the Salesforce org home page using session-cookie authentication.
     * The session ID is read from the JVM system property first (-DsessionId=...),
     * falling back to application.properties. This bypasses MFA without storing
     * credentials in the repository.
     */
    @When("navigate to home page")
    public void navigateToHomePageWithSession() {
        log.info("Step | navigateHome | START | auth=sessionCookie");
        String url       = System.getProperty("url", propertyFileReader.getApplicationUrl());
        String sessionId = System.getProperty("sessionId", propertyFileReader.getSessionId());
        browserActions.navigateToURL(url);
        browserActions.injectCookie(sessionId);
        browserActions.refreshPage();
        lightningWait.waitForHomePage();
        log.info("Step | navigateHome | SUCCESS");
    }

    /*
     * Opens the App Launcher and navigates to the given Salesforce object tab.
     * {string} = object name, e.g. "Accounts"
     */
    @And("select object {string} through app launcher")
    public void selectObjectThroughAppLauncher(String objectName) {
        log.info("Step | selectObject | START | object={}", objectName);
        elementActions.click(appLauncher);
        elementActions.type(appLauncherSearchXpath, objectName);
        String appXpath = MessageFormat.format(appLauncherAppXpathFormat, objectName);
        elementActions.click(appXpath);
        lightningWait.waitForLightningReady();
        log.info("Step | selectObject | SUCCESS | object={}", objectName);
    }

    /*
     * Uses Salesforce global search to find and open an existing record by its
     * saved label. The record name is looked up from the Excel test data file.
     * {string} object = Salesforce object name (e.g. "Accounts")
     * {string} label = key used when the record was saved to the data file
     * {string} file = Excel workbook name
     * {string} sheet = sheet name inside the workbook
     */
    @And("select created {string} label {string} using global search file {string} sheet {string}")
    public void selectCreatedRecordUsingGlobalSearch(String object, String label, String file, String sheet) {
        log.info("Step | globalSearch | START | object={} | label={}", object, label);
        String recordName = testDataManager.getValueByKey(label, file, sheet);
        browserActions.refreshPage();
        lightningWait.waitForHomePage();
        elementActions.click(searchButtonXpathFormat);
        String inputXpath = MessageFormat.format(searchInputXpathFormat, object);
        elementActions.type(inputXpath, recordName);
        elementActions.click(showMoreSearchableObjectsXpath);
        String scopeXpath = MessageFormat.format(moreSearchableObjectXpath, object);
        elementActions.click(scopeXpath);
        String resultXpath = MessageFormat.format(linkSearchXpathFormat, object, recordName);
        lightningActions.safeClickHyperlink(resultXpath);
        lightningWait.waitForRecordFlexipage();
        log.info("Step | globalSearch | SUCCESS | record={}", recordName);
    }

    /* Refreshes the current browser page. */
    @And("refresh screen")
    public void refreshScreen() {
        log.info("Step | refreshScreen");
        browserActions.refreshPage();
        lightningWait.waitForLightningReady();
    }

    /* Switches focus to the most recently opened browser tab. */
    @And("switch to new tab")
    public void switchToNewTab() {
        log.info("Step | switchToNewTab");
        browserActions.switchToNewWindow();
    }

    /* Returns focus to the original (parent) browser tab. */
    @And("switch to parent window")
    public void switchToParentWindow() {
        log.info("Step | switchToParentWindow");
        browserActions.switchToParentWindow();
    }

    /* Clicks the browser's back button and waits for the previous page to load. */
    @And("navigate to previous page")
    public void navigateToPreviousPage() {
        log.info("Step | navigatePrevious");
        browserActions.navigateToPreviousPage();
        lightningWait.waitForLightningReady();
    }

    /* Waits for the Lightning spinner to disappear (used after triggering async actions). */
    @And("wait for page to load")
    public void waitForPageToLoad() {
        lightningWait.waitForLightningReady();
    }

    /* Clicks the 'Details' tab on a dynamic record page layout. */
    @And("switch to 'Details' tab on dynamic page layout")
    public void switchToDetailsTab() {
        log.info("Step | switchToDetailsTab");
        String detailsTab = "//lightning-tab-bar//a[@data-label='Details']";
        elementActions.clickIfPresent(detailsTab, 5);
        lightningWait.waitForLightningReady();
    }

    /*
     * Reads a field value from the current record page and writes it back to the
     * Excel test data file under the given label, so subsequent steps can reference it.
     * {string} fieldName = field label on the record page
     * {string} file = Excel workbook name
     * {string} sheet = sheet name
     * {string} label = key to store the value under
     */
    @And("save created data {string} to file {string} sheet {string} label {string}")
    public void saveCreatedDataToFile(String fieldName, String file, String sheet, String label) {
        log.info("Step | saveCreatedData | START | field={} | label={}", fieldName, label);
        String fieldXpath  = MessageFormat.format(fieldValueXpathFormat, fieldName);
        String actualValue = elementActions.getText(fieldXpath);
        testDataManager.updateValueByKey(label, actualValue, true, false, file, sheet);
        log.info("Step | saveCreatedData | SUCCESS | label={} | value={}", label, actualValue);
    }

    /*
     * Reads expected field values from the Excel sheet and compares them against
     * what is currently displayed on the record page. Uses soft assertions so
     * all fields are checked before reporting failures.
     * {string} testDataLabel = row key in the Excel sheet
     * {string} file = Excel workbook name
     * {string} sheet = sheet name
     */
    @And("verify expected result {string} from file {string} sheet {string}")
    public void verifyExpectedResult(String testDataLabel, String file, String sheet) {
        log.info("Step | verifyExpectedResult | START | label={}", testDataLabel);
        LinkedHashMap<String, String> expectedData = testDataManager.getTestData(testDataLabel, file, sheet);
        for (Map.Entry<String, String> entry : expectedData.entrySet()) {
            String fieldLabel   = entry.getKey();
            String expectedValue = entry.getValue();
            String fieldXpath   = MessageFormat.format(fieldValueXpathFormat, fieldLabel);
            String actualValue  = elementActions.getText(fieldXpath);
            assertions.assertEqualsSoft(testDataLabel, fieldLabel, expectedValue, actualValue);
        }
        log.info("Step | verifyExpectedResult | DONE | label={}", testDataLabel);
    }

    /*
     * Reads an expected toast/error message from Excel and compares it to the
     * message currently shown on screen.
     * {string} testDataLabel = row key in the Excel sheet
     * {string} file = Excel workbook name
     * {string} sheet = sheet name
     */
    @And("verify expected message {string} from file {string} sheet {string}")
    public void verifyExpectedMessage(String testDataLabel, String file, String sheet) {
        log.info("Step | verifyExpectedMessage | START | label={}", testDataLabel);
        String expectedMessage = testDataManager.getValueByKey(testDataLabel, file, sheet);
        String actualMessage   = elementActions.getText(customErrorMessageTextXpath);
        assertions.assertEqualsSoft(testDataLabel, "Toast Message", expectedMessage, actualMessage);
        log.info("Step | verifyExpectedMessage | DONE");
    }


    /* Clicks a radio button option by its visible label. {string} = label */
    @And("click {string} radio button")
    public void clickRadioButton(String label) {
        log.info("Step | clickRadioButton | label={}", label);
        String xpath = MessageFormat.format(radioButtonXpathFormat, label);
        elementActions.click(xpath);
    }
}
