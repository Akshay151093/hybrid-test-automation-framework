package framework.utils;

import java.text.MessageFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LightningActions {

    private static final Logger log = LoggerFactory.getLogger(LightningActions.class);
    private static final int MAX_ATTEMPTS = 3;

    private final ElementActions elementActions;
    private final BrowserActions browserActions;
    private final WaitHelper wait;

    public LightningActions(WebDriver driver) {
        Objects.requireNonNull(driver, "driver");
        this.elementActions = new ElementActions(driver);
        this.browserActions = new BrowserActions(driver);
        this.wait = new WaitHelper(driver);
    }

    public void safeClickHyperlink(String linkXpath) {
        Objects.requireNonNull(linkXpath, "linkXpath");
        String detail = "linkXpath=" + linkXpath;
        log.info("safeClickHyperlink | START | {}", detail);
        RuntimeException lastAttemptFailure = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            lastAttemptFailure = null;
            String urlBefore = browserActions.getCurrentUrl();
            int windowsBefore = browserActions.getWindowHandleCount();
            try {
                elementActions.jsClick(linkXpath);
                long deadline = System.currentTimeMillis()
                        + Duration.ofSeconds(wait.getTimeoutSeconds()).toMillis();
                while (System.currentTimeMillis() < deadline) {
                    String urlAfter = browserActions.getCurrentUrl();
                    int windowCount = browserActions.getWindowHandleCount();
                    boolean urlChanged = !Objects.equals(urlBefore, urlAfter);
                    boolean extraWindow = windowCount > windowsBefore;
                    if (urlChanged || extraWindow) {
                        wait.waitForLightningReady();
                        log.info(
                                "safeClickHyperlink | SUCCESS | attempt={}/{} | urlChanged={} | windowsBefore={} | windowsNow={} | {}",
                                attempt, MAX_ATTEMPTS, urlChanged, windowsBefore, windowCount, detail);
                        return;
                    }
                    wait.pause((int) WaitHelper.DEFAULT_POLL_INTERVAL_MS);
                }
                log.warn("safeClickHyperlink | NO_URL_OR_EXTRA_WINDOW | attempt={}/{} | {}", attempt,
                        MAX_ATTEMPTS, detail);
            } catch (RuntimeException e) {
                lastAttemptFailure = e;
                if (attempt < MAX_ATTEMPTS) {
                    log.warn("safeClickHyperlink | RETRY | attempt={}/{} | errorType={} | detail={}",
                            attempt, MAX_ATTEMPTS, e.getClass().getSimpleName(), detail);
                }
            }
        }
        log.error("safeClickHyperlink | FAIL | {}", detail, lastAttemptFailure);
        throw new IllegalStateException(
                "LightningActions | safeClickHyperlink | no URL change and no extra window after "
                        + MAX_ATTEMPTS + " attempts | " + detail,
                lastAttemptFailure);
    }

    public String clickButtonAndGetToastMessageWithRetry(String buttonXpath, String toastMessageXpath) {
        Objects.requireNonNull(buttonXpath, "buttonXpath");
        Objects.requireNonNull(toastMessageXpath, "toastMessageXpath");
        String detail = "button=" + buttonXpath;
        log.info("ToastCapture | START | {}", detail);
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                String message = elementActions.withoutActionLogs(() -> {
                    elementActions.click(buttonXpath);
                    return elementActions.getText(toastMessageXpath);
                });
                log.info("ToastCapture | SUCCESS | {} | gotText={}", detail, message);
                return message;
            } catch (Exception e) {
                if (attempt < MAX_ATTEMPTS) {
                    log.warn("ToastCapture | RETRY | attempt={}/{} | errorType={} | detail={}",
                            attempt, MAX_ATTEMPTS, e.getClass().getSimpleName(), detail);
                }
            }
        }
        log.error("ToastCapture | FAIL | detail={}", detail);
        return null;
    }

    public void selectLookup(String lookupSearchXpath, String lookupSelectXpath, String value) {
        Objects.requireNonNull(lookupSearchXpath, "lookupSearchXpath");
        Objects.requireNonNull(lookupSelectXpath, "lookupSelectXpath");
        Objects.requireNonNull(value, "value");
        RuntimeException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                elementActions.type(lookupSearchXpath, value);
                elementActions.jsClick(lookupSelectXpath);
                return;
            } catch (RuntimeException e) {
                last = e;
                if (attempt < MAX_ATTEMPTS) {
                    log.warn("selectLookup | RETRY | attempt={}/{} | errorType={} | message={}",
                            attempt, MAX_ATTEMPTS, e.getClass().getSimpleName(), e.getMessage());
                }
            }
        }
        log.error("selectLookup | FAIL | search={} | select={}", lookupSearchXpath, lookupSelectXpath, last);
        throw new IllegalStateException(
                "LightningActions | selectLookup | failed after " + MAX_ATTEMPTS + " attempts", last);
    }

    public void selectLookupUsingActions(String lookupSearchXpath, String lookupSelectXpath, String value) {
        Objects.requireNonNull(lookupSearchXpath, "lookupSearchXpath");
        Objects.requireNonNull(lookupSelectXpath, "lookupSelectXpath");
        Objects.requireNonNull(value, "value");
        RuntimeException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                elementActions.type(lookupSearchXpath, value);
                elementActions.actionsClick(lookupSelectXpath);
                return;
            } catch (RuntimeException e) {
                last = e;
                if (attempt < MAX_ATTEMPTS) {
                    log.warn("selectLookup | RETRY | attempt={}/{} | errorType={} | message={}",
                            attempt, MAX_ATTEMPTS, e.getClass().getSimpleName(), e.getMessage());
                }
            }
        }
        log.error("selectLookup | FAIL | search={} | select={}", lookupSearchXpath, lookupSelectXpath, last);
        throw new IllegalStateException(
                "LightningActions | selectLookup | failed after " + MAX_ATTEMPTS + " attempts", last);
    }

    public void selectLookupUsingAdvanceSearch(String lookupSearchXpath, String showAllXpath,
            String lookupSelectionXpath, String value, String selectButtonXpath) {
        Objects.requireNonNull(lookupSearchXpath, "lookupSearchXpath");
        Objects.requireNonNull(lookupSelectionXpath, "lookupSelectionXpath");
        if (!value.isEmpty()) {
            elementActions.typeAndPressTab(lookupSearchXpath, value);
            elementActions.click(lookupSearchXpath);
            elementActions.jsClick(showAllXpath);
            elementActions.jsClick(lookupSelectionXpath);
            elementActions.click(selectButtonXpath);
        }
    }

    public List<List<String>> getLightningTableData(int fromRow, int fromCol, int rowCount, int colCount,
            String... xpaths) {
        List<List<String>> testDataTable = new ArrayList<>();
        for (int i = fromRow; i <= rowCount; i++) {
            List<String> row = new ArrayList<>();
            for (int j = fromCol; j <= colCount; j++) {
                for (String xpath : xpaths) {
                    String finalXpath = MessageFormat.format(xpath, i, j);
                    if (elementActions.isVisible(finalXpath)) {
                        String text = elementActions.getText(finalXpath);
                        row.add(text);
                        break;
                    }
                }
            }
            testDataTable.add(row);
        }
        log.info("getLightningTableData | SUCCESS | rowCount={}", testDataTable.size());
        return testDataTable;
    }

    public void setLightningTableData(List<List<String>> testData, int fromRow, int fromCol, String... xpaths) {
        for (int i = 0; i < testData.size(); i++) {
            List<String> row = testData.get(i);
            for (int j = 0; j < row.size(); j++) {
                String cellValue = row.get(j);
                if (cellValue.equalsIgnoreCase("SKIP")) {
                    continue;
                }
                int currentRow = fromRow + i;
                int currentCol = fromCol + j;
                for (String xpath : xpaths) {
                    String finalXpath = MessageFormat.format(xpath, currentRow, currentCol);
                    if (elementActions.isVisible(finalXpath)) {
                        elementActions.type(finalXpath, cellValue);
                        break;
                    }
                }
            }
        }
    }

    public List<String> getLightningDropdownOptionsByDataValue(String xpath) {
        List<WebElement> options = elementActions.getElements(xpath);
        List<String> optionsList = new ArrayList<>();
        for (WebElement option : options) {
            optionsList.add(elementActions.getAttribute(option, "data-value"));
        }
        Collections.sort(optionsList);
        return optionsList;
    }

    public List<String> getLightningDropdownOptionsByTitle(String xpath) {
        List<WebElement> options = elementActions.getElements(xpath);
        List<String> optionsList = new ArrayList<>();
        for (WebElement option : options) {
            optionsList.add(elementActions.getAttribute(option, "title"));
        }
        Collections.sort(optionsList);
        return optionsList;
    }

    public void selectLightningDropdown(String dropdownTriggerXpath, String dropdownSelectionXpath) {
        elementActions.jsClick(dropdownTriggerXpath);
        List<WebElement> dropDownMenuArray = elementActions.getElements(dropdownSelectionXpath);
        if (dropDownMenuArray.isEmpty()) {
            throw new IllegalStateException(
                    "LightningActions | selectLightningDropdown | no options found | xpath=" + dropdownSelectionXpath);
        }
        WebElement ele = dropDownMenuArray.get(dropDownMenuArray.size() - 1);
        elementActions.jsClick(ele);
    }
}
