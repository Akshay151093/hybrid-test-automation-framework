package framework.utils;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WaitHelper {

    public static final int DEFAULT_TIMEOUT = 60;

    public static final Duration SPINNER_STABILITY_WINDOW = Duration.ofMillis(800);

    public static final long DEFAULT_POLL_INTERVAL_MS = 200L;

    /** Milliseconds for short stability pauses between UI actions (e.g. after scroll, before retry). */
    public static final int STABILITY_PAUSE_MS = 300;

    private static final Logger log = LoggerFactory.getLogger(WaitHelper.class);

    private final WebDriver driver;
    private final int timeoutSeconds;
    private static final By LIGHTNING_LOADER_LOCATORS = By.cssSelector(
            ".slds-spinner, .slds-spinner_container, lightning-spinner, .loadingIndicator, .forceSpinner, .loadingSpinner, .forceInlineSpinner, .actionSpinner"
    );

    private static final int LIGHTNING_READY_EVERY_N_SCROLL_STEPS = 5;

    private static final String JS_SCROLL_STEP =
            "(function(){var step=Math.max(400,Math.floor(window.innerHeight*0.75));"
                    + "window.scrollBy(0,step);"
                    + "document.querySelectorAll('.slds-scrollable_y,.slds-scrollable--y').forEach(function(e){"
                    + "e.scrollTop=Math.min(e.scrollTop+step,e.scrollHeight);});"
                    + "document.querySelectorAll('[class*=\"slds-scrollable\"]').forEach(function(e){"
                    + "if(e.scrollHeight>e.clientHeight){"
                    + "e.scrollTop=Math.min(e.scrollTop+step,e.scrollHeight);}});"
                    + "})();";

    public WaitHelper(WebDriver driver) {
        this(driver, DEFAULT_TIMEOUT);
    }

    public WaitHelper(WebDriver driver, int timeoutSeconds) {
        this.driver = Objects.requireNonNull(driver, "driver");
        if (timeoutSeconds <= 0) {
            throw new IllegalArgumentException("timeoutSeconds must be positive");
        }
        this.timeoutSeconds = timeoutSeconds;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    private WebDriverWait createWebDriverWait(Duration timeout) {
        WebDriverWait wait = new WebDriverWait(driver, timeout);
        wait.pollingEvery(Duration.ofMillis(DEFAULT_POLL_INTERVAL_MS));
        wait.ignoring(StaleElementReferenceException.class);
        wait.ignoring(NoSuchElementException.class);
        return wait;
    }

    private WebDriverWait newWebDriverWait() {
        return createWebDriverWait(Duration.ofSeconds(timeoutSeconds));
    }

    private WebDriverWait newWebDriverWait(int timeoutSeconds) {
        if (timeoutSeconds <= 0) {
            throw new IllegalArgumentException("timeoutSeconds must be positive");
        }
        return createWebDriverWait(Duration.ofSeconds(timeoutSeconds));
    }

    private <T> T executeWait(String operation, String detail, Supplier<T> action) {
        try {
            return action.get();
        } catch (TimeoutException e) {
            log.error("Wait FAILED | {} | timeout={}s | {}", operation, timeoutSeconds, detail);
            throw new TimeoutException("WaitHelper | " + operation + " | " + detail, e);
        }
    }

    private void executeWaitVoid(String operation, String detail, Runnable action) {
        executeWait(operation, detail, () -> {
            action.run();
            return null;
        });
    }

    private boolean isAnyElementDisplayed(WebDriver driver, By locator) {
        List<WebElement> elements = driver.findElements(locator);
        for (WebElement element : elements) {
            try {
                if (element.isDisplayed()) {
                    return true;
                }
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return false;
    }

    private Optional<WebElement> findFirstVisibleAmong(By... locators) {
        for (By locator : locators) {
            for (WebElement el : driver.findElements(locator)) {
                try {
                    if (el.isDisplayed()) {
                        return Optional.of(el);
                    }
                } catch (StaleElementReferenceException ignored) {
                }
            }
        }
        return Optional.empty();
    }

    private Optional<WebElement> findFirstPresentAmong(By... locators) {
        for (By locator : locators) {
            for (WebElement el : driver.findElements(locator)) {
                try {
                    el.getTagName();
                    return Optional.of(el);
                } catch (StaleElementReferenceException ignored) {
                }
            }
        }
        return Optional.empty();
    }

    public WebElement waitForPresence(By by) {
        Objects.requireNonNull(by);
        return executeWait("waitForPresence", by.toString(),
                () -> newWebDriverWait().until(
                        ExpectedConditions.presenceOfElementLocated(by)
                ));
    }

    public WebElement waitForVisible(By by) {
        Objects.requireNonNull(by);
        return executeWait("waitForVisible", by.toString(),
                () -> newWebDriverWait().until(
                        ExpectedConditions.visibilityOfElementLocated(by)
                ));
    }

    public void waitForInvisible(By locator) {
        Objects.requireNonNull(locator);
        executeWaitVoid("waitForInvisible", locator.toString(),
                () -> newWebDriverWait().until(
                        ExpectedConditions.invisibilityOfElementLocated(locator)
                ));
    }

    public WebElement waitForClickable(By by) {
        Objects.requireNonNull(by);
        return executeWait("waitForClickable", by.toString(),
                () -> newWebDriverWait().until(
                        ExpectedConditions.elementToBeClickable(by)
                ));
    }

    public WebElement waitForAnyClickable(By... locators) {
        Objects.requireNonNull(locators);
        if (locators.length == 0) {
            throw new IllegalArgumentException("At least one locator is required");
        }
        return executeWait("waitForAnyClickable", Arrays.toString(locators),
                () -> newWebDriverWait().until(driver -> {
                    for (By locator : locators) {
                        try {
                            WebElement el = ExpectedConditions.elementToBeClickable(locator).apply(driver);
                            if (el != null) {
                                return el;
                            }
                        } catch (StaleElementReferenceException ignored) {
                        }
                    }
                    return null;
                }));
    }

    public Optional<WebElement> waitForAnyPresentOptional(int timeoutSeconds, By... locators) {
        Objects.requireNonNull(locators);
        if (locators.length == 0) {
            throw new IllegalArgumentException("At least one locator is required");
        }
        if (!(driver instanceof JavascriptExecutor)) {
            try {
                WebElement element = newWebDriverWait(timeoutSeconds).until(d -> findFirstPresentAmong(locators)
                        .orElse(null));
                return Optional.of(element);
            } catch (TimeoutException e) {
                return Optional.empty();
            }
        }
        JavascriptExecutor js = (JavascriptExecutor) driver;
        final long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
        int scrollSteps = 0;
        while (System.currentTimeMillis() < deadline) {
            Optional<WebElement> found = findFirstPresentAmong(locators);
            if (found.isPresent()) {
                WebElement el = found.get();
                try {
                    js.executeScript(
                            "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});", el);
                } catch (StaleElementReferenceException ignored) {
                    continue;
                }
                return found;
            }
            js.executeScript(JS_SCROLL_STEP);
            pause(STABILITY_PAUSE_MS);
            scrollSteps++;
            if (scrollSteps % LIGHTNING_READY_EVERY_N_SCROLL_STEPS == 0) {
                waitForLightningReady();
            }
        }
        return Optional.empty();
    }

    public Optional<WebElement> waitForAnyVisibleOptional(int timeoutSeconds, By... locators) {
        Objects.requireNonNull(locators);
        if (locators.length == 0) {
            throw new IllegalArgumentException("At least one locator is required");
        }
        if (!(driver instanceof JavascriptExecutor)) {
            try {
                WebElement element = newWebDriverWait(timeoutSeconds).until(d -> findFirstVisibleAmong(locators)
                        .orElse(null));
                return Optional.of(element);
            } catch (TimeoutException e) {
                return Optional.empty();
            }
        }
        JavascriptExecutor js = (JavascriptExecutor) driver;
        final long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
        int scrollSteps = 0;
        while (System.currentTimeMillis() < deadline) {
            Optional<WebElement> found = findFirstVisibleAmong(locators);
            if (found.isPresent()) {
                WebElement el = found.get();
                try {
                    js.executeScript(
                            "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});", el);
                } catch (StaleElementReferenceException ignored) {
                    continue;
                }
                return found;
            }
            js.executeScript(JS_SCROLL_STEP);
            pause(STABILITY_PAUSE_MS);
            scrollSteps++;
            if (scrollSteps % LIGHTNING_READY_EVERY_N_SCROLL_STEPS == 0) {
                waitForLightningReady();
            }
        }
        return Optional.empty();
    }

    public Optional<WebElement> waitForAnyClickableOptional(int timeoutSeconds, By... locators) {
        Objects.requireNonNull(locators);
        if (locators.length == 0) {
            throw new IllegalArgumentException("At least one locator is required");
        }
        try {
            WebElement element = newWebDriverWait(timeoutSeconds).until(driver -> {
                for (By locator : locators) {
                    for (WebElement el : driver.findElements(locator)) {
                        try {
                            if (el.isDisplayed() && el.isEnabled()) {
                                return el;
                            }
                        } catch (StaleElementReferenceException ignored) {
                        }
                    }
                }
                return null;
            });
            return Optional.of(element);
        } catch (TimeoutException e) {
            return Optional.empty();
        }
    }

    public List<WebElement> waitForAllVisible(By locator) {
        Objects.requireNonNull(locator);
        return executeWait("waitForAllVisible", locator.toString(),
                () -> newWebDriverWait().until(
                        ExpectedConditions.visibilityOfAllElementsLocatedBy(locator)
                ));
    }

    public void waitForUrlMatches(String regex) {
        Objects.requireNonNull(regex);
        executeWaitVoid("waitForUrlMatches", regex,
                () -> newWebDriverWait().until(
                        ExpectedConditions.urlMatches(regex)
                ));
    }

    public void waitForAnyUrlMatches(String... regexes) {
        Objects.requireNonNull(regexes);
        if (regexes.length == 0) {
            throw new IllegalArgumentException("At least one URL regex is required");
        }
        executeWaitVoid("waitForAnyUrlMatches", Arrays.toString(regexes),
                () -> newWebDriverWait().until(driver ->
                        Arrays.stream(regexes)
                                .filter(Objects::nonNull)
                                .anyMatch(regex -> driver.getCurrentUrl().matches(regex))
                ));
    }

    public void waitForMoreThanOneWindow() {
        executeWaitVoid("waitForMoreThanOneWindow", "windowHandles > 1",
                () -> newWebDriverWait().until(
                        d -> d.getWindowHandles().size() > 1
                ));
    }

    public void pause(int timeoutMillis) {
        if (timeoutMillis < 0) {
            throw new IllegalArgumentException("timeoutMillis must not be negative");
        }
        try {
            Thread.sleep(timeoutMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void waitForSpinnerToBeStable(By spinnerLocator) {
        Objects.requireNonNull(spinnerLocator, "spinnerLocator");
        Duration timeout = Duration.ofSeconds(DEFAULT_TIMEOUT);
        Duration stabilityWindow = SPINNER_STABILITY_WINDOW;
        String detail = spinnerLocator + " | stabilityMs=" + stabilityWindow.toMillis();
        executeWaitVoid("waitForSpinnerToBeStable", detail, () -> {
            WebDriverWait wait = createWebDriverWait(timeout);
            long[] lastSeen = {System.currentTimeMillis()};
            wait.until(driver -> {
                boolean visible = isAnyElementDisplayed(driver, spinnerLocator);
                if (visible) {
                    lastSeen[0] = System.currentTimeMillis();
                    return false;
                }
                long now = System.currentTimeMillis();
                return (now - lastSeen[0]) >= stabilityWindow.toMillis();
            });
            pause(STABILITY_PAUSE_MS);
        });
    }

    private void waitForDocumentReady() {
        executeWaitVoid("waitForDocumentReady", "document.readyState",
                () -> newWebDriverWait().until(d -> {
                    if (!(d instanceof JavascriptExecutor)) {
                        return false;
                    }
                    Object state = ((JavascriptExecutor) d).executeScript("return document.readyState");
                    return "complete".equals(state);
                }));
    }

    private void waitForDomStable() {
        final long[] previousCount = {-1L};
        executeWaitVoid("waitForDomStable", "dom node count stable across polls",
                () -> newWebDriverWait().until(driver -> {
                    if (!(driver instanceof JavascriptExecutor)) {
                        return false;
                    }
                    Object raw = ((JavascriptExecutor) driver)
                            .executeScript("return document.getElementsByTagName('*').length");
                    if (!(raw instanceof Number)) {
                        previousCount[0] = -1L;
                        return false;
                    }
                    long current = ((Number) raw).longValue();
                    if (previousCount[0] < 0) {
                        previousCount[0] = current;
                        return false;
                    }
                    if (current == previousCount[0]) {
                        return true;
                    }
                    previousCount[0] = current;
                    return false;
                }));
    }

    public void waitForLightningReady() {
        log.debug("LightningWait | START");
        waitForDocumentReady();
        waitForDomStable();
        waitForSpinnerToBeStable(LIGHTNING_LOADER_LOCATORS);
        pause(3000);
        log.debug("LightningWait | END");
    }
}
