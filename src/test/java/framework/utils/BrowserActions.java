package framework.utils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BrowserActions {

    private static final Logger log = LoggerFactory.getLogger(BrowserActions.class);
    private static final int MAX_RETRIES = 3;

    private static final int LIGHTNING_READY_EVERY_N_SCROLL_STEPS = 5;
    private static final int FRAME_PRESENCE_CHECK_TIMEOUT_SECONDS = 1;

    /** Page zoom factor via {@code document.documentElement.style.zoom} (0.75 = 75%, smaller UI). */
    private static final double PAGE_ZOOM_OUT_FACTOR = 0.75d;

    private final WebDriver driver;
    private final WaitHelper wait;
    private final JavascriptExecutor js;
    private String parentWindowHandle;

    public BrowserActions(WebDriver driver) {
        WebDriver d = Objects.requireNonNull(driver, "driver");
        if (!(d instanceof JavascriptExecutor)) {
            throw new IllegalArgumentException("driver must implement JavascriptExecutor");
        }
        this.driver = d;
        this.wait = new WaitHelper(d, WaitHelper.DEFAULT_TIMEOUT);
        this.js = (JavascriptExecutor) d;
    }

    private static String contextFor(By locator) {
        return Objects.requireNonNull(locator, "locator").toString();
    }

    private void runWithRetry(String context, String logAction, Runnable action) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(logAction, "logAction");
        Objects.requireNonNull(action, "action");
        log.info("{} | START | {}", logAction, context);
        int attempts = 0;
        Throwable lastError = null;
        while (attempts < MAX_RETRIES) {
            try {
                if (attempts == MAX_RETRIES - 1) {
                    log.warn("{} | FINAL ATTEMPT | waiting before last try | context={}", logAction, context);
                    wait.pause(10000);
                }
                action.run();
                log.info("{} | SUCCESS | {}", logAction, context);
                return;
            } catch (RuntimeException e) {
                lastError = e;
                if (attempts >= MAX_RETRIES - 1) {
                    log.error("{} | FAIL | {} | errorType={}",
                            logAction, context, e.getClass().getSimpleName(), e);
                    throw e;
                }
                attempts++;
                log.warn("{} | RETRY | attempt={}/{} | errorType={} | context={}",
                        logAction, attempts, MAX_RETRIES,
                        e.getClass().getSimpleName(), context);
            }
        }
        log.error("{} | FAIL | {} | reason=exhaustedRetries | lastError={}",
                logAction, context,
                lastError != null ? lastError.getClass().getSimpleName() : "unknown");
        throw new IllegalStateException(
                "BrowserActions | " + logAction + " | exhausted retries | " + context, lastError);
    }

    private static String urlWithoutQueryForLog(String url) {
        int q = url.indexOf('?');
        return q > 0 ? url.substring(0, q) + "?[redacted]" : url;
    }

    public void navigateToURL(String url) {
        Objects.requireNonNull(url, "url");
        if (url.isBlank()) {
            throw new IllegalArgumentException("url must not be blank");
        }
        log.info("Navigate | START | url={}", urlWithoutQueryForLog(url));
        log.debug("Navigate | START | urlFull={}", url);
        driver.get(url);
        log.info("Navigate | SUCCESS | url={}", urlWithoutQueryForLog(url));
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    public int getWindowHandleCount() {
        return driver.getWindowHandles().size();
    }

    public void injectCookie(String sessionId) {
        Objects.requireNonNull(sessionId, "sessionId");
        if (sessionId.isBlank()) {
            throw new IllegalArgumentException("sessionId must not be blank");
        }
        log.info("SessionCookie | START | name=sid");
        log.info("SessionId: {}", sessionId);
        Cookie sessionCookie = new Cookie("sid", sessionId);
        driver.manage().addCookie(sessionCookie);
        log.info("SessionCookie | SUCCESS | name=sid");
    }

    public void refreshPage() {
        log.info("Refresh | START | page");
        wait.waitForLightningReady();
        wait.pause(3000);
        driver.navigate().refresh();
        log.info("Refresh | SUCCESS | page");
        wait.pause(2000);
    }

    public void navigateToPreviousPage() {
        log.info("NavigateBack | START | browser");
        driver.navigate().back();
        log.info("NavigateBack | SUCCESS | browser");
    }

    public void zoomOutWindow() {
        log.info("ZoomOut | START | zoom={}", PAGE_ZOOM_OUT_FACTOR);
        Object applied = js.executeScript(
                "var el=document.documentElement;el.style.zoom='"
                        + PAGE_ZOOM_OUT_FACTOR
                        + "';return el.style.zoom;");
        wait.pause(WaitHelper.STABILITY_PAUSE_MS);
        wait.waitForLightningReady();
        log.info("ZoomOut | SUCCESS | documentElement.zoom={}", applied);
    }

    public void resetZoomToNormalWindow() {
        log.info("ResetZoom | START");
        js.executeScript(
                "document.documentElement.style.removeProperty('zoom');"
                        + "document.body.style.removeProperty('zoom');");
        wait.pause(WaitHelper.STABILITY_PAUSE_MS);
        wait.waitForLightningReady();
        log.info("ResetZoom | SUCCESS");
    }

    private static final String JS_SCROLL_STEP =
            "(function(){var step=Math.max(400,Math.floor(window.innerHeight*0.75));"
                    + "window.scrollBy(0,step);"
                    + "document.querySelectorAll('.slds-scrollable_y,.slds-scrollable--y').forEach(function(e){"
                    + "e.scrollTop=Math.min(e.scrollTop+step,e.scrollHeight);});"
                    + "document.querySelectorAll('[class*=\"slds-scrollable\"]').forEach(function(e){"
                    + "if(e.scrollHeight>e.clientHeight){"
                    + "e.scrollTop=Math.min(e.scrollTop+step,e.scrollHeight);}});"
                    + "})();";

    private boolean shortWaitForClickable(By locator) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(2))
                    .pollingEvery(Duration.ofMillis(150))
                    .ignoring(StaleElementReferenceException.class)
                    .until(ExpectedConditions.elementToBeClickable(locator));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public void scrollUntilElementClickable(By locator) {
        Objects.requireNonNull(locator, "locator");
        int timeoutSeconds = wait.getTimeoutSeconds();
        final long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
        log.info("ScrollUntilClickable | START | locator={} | timeout={}s", locator, timeoutSeconds);
        int scrollSteps = 0;
        while (System.currentTimeMillis() < deadline) {
            if (shortWaitForClickable(locator)) {
                WebElement el = driver.findElement(locator);
                js.executeScript(
                        "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});", el);
                log.info("ScrollUntilClickable | SUCCESS | locator={}", locator);
                return;
            }
            js.executeScript(JS_SCROLL_STEP);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            scrollSteps++;
            if (scrollSteps % LIGHTNING_READY_EVERY_N_SCROLL_STEPS == 0) {
                wait.waitForLightningReady();
            }
        }
        throw new TimeoutException(
                "BrowserActions | scrollUntilElementClickable | still not clickable | " + locator);
    }

    public void switchToNewWindow() {
        final String ctx = "new";
        runWithRetry(ctx, "switchToNewWindow", () -> {
            String currentHandle = driver.getWindowHandle();
            Set<String> handlesBefore = new HashSet<>(driver.getWindowHandles());
            parentWindowHandle = currentHandle;
            wait.waitForMoreThanOneWindow();
            Set<String> handlesAfter = new HashSet<>(driver.getWindowHandles());
            handlesAfter.removeAll(handlesBefore);

            String newHandle;
            if (!handlesAfter.isEmpty()) {
                newHandle = handlesAfter.iterator().next();
            } else {
                newHandle = driver.getWindowHandles().stream()
                        .filter(handle -> !handle.equals(currentHandle))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException(
                                "BrowserActions | switchToNewWindow | no secondary window handle found"));
            }

            driver.switchTo().window(newHandle);
            wait.waitForLightningReady();
        });
    }

    public void switchToParentWindow() {
        runWithRetry("parent", "SwitchWindow", () -> {
            Set<String> windows = new HashSet<>(driver.getWindowHandles());
            if (windows.size() <= 1) {
                if (parentWindowHandle != null && windows.contains(parentWindowHandle)) {
                    driver.switchTo().window(parentWindowHandle);
                }
                return;
            }

            driver.close();
            Set<String> remainingWindows = driver.getWindowHandles();
            String targetHandle = parentWindowHandle != null && remainingWindows.contains(parentWindowHandle)
                    ? parentWindowHandle
                    : remainingWindows.stream()
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException(
                                    "BrowserActions | switchToParentWindow | no remaining window handle found"));
            driver.switchTo().window(targetHandle);
            wait.waitForLightningReady();
        });
    }

    public void switchToTabByTitleAndCloseOthers(String pageTitle) {
        Objects.requireNonNull(pageTitle, "pageTitle");
        if (pageTitle.isBlank()) {
            throw new IllegalArgumentException("pageTitle must not be blank");
        }
        final String ctx = "pageTitle=" + pageTitle;
        runWithRetry(ctx, "SwitchTabByTitleCloseOthers", () -> {
            wait.waitForMoreThanOneWindow();
            Set<String> handles = driver.getWindowHandles();
            String targetHandle = null;
            for (String handle : handles) {
                driver.switchTo().window(handle);
                String title = driver.getTitle();
                if (title != null && title.contains(pageTitle)) {
                    targetHandle = handle;
                    break;
                }
            }
            if (targetHandle == null) {
                throw new IllegalStateException(
                        "BrowserActions | SwitchTabByTitleCloseOthers | no window title contains: " + pageTitle);
            }
            for (String handle : new ArrayList<>(handles)) {
                if (!handle.equals(targetHandle)) {
                    driver.switchTo().window(handle);
                    driver.close();
                }
            }
            driver.switchTo().window(targetHandle);
            parentWindowHandle = targetHandle;
        });
    }

    public void switchToFrame(By locator) {
        String ctx = contextFor(locator);
        runWithRetry(ctx, "SwitchFrame", () -> {
            WebElement frame = wait.waitForVisible(locator);
            driver.switchTo().frame(frame);
        });
    }

    public void switchToFrameIfPresent(String xpath) {
        Objects.requireNonNull(xpath, "xpath");
        if (xpath.isBlank()) {
            throw new IllegalArgumentException("xpath must not be blank");
        }
        By locator = By.xpath(xpath);
        if (wait.waitForAnyPresentOptional(FRAME_PRESENCE_CHECK_TIMEOUT_SECONDS, locator).isEmpty()) {
            log.debug("SwitchFrameIfPresent | SKIP | no iframe | xpath={}", xpath);
            return;
        }
        int iframeCount = wait.waitForAllVisible(locator).size();
        int frameIndex = iframeCount - 1;
        log.debug("SwitchFrameIfPresent | START | xpath={} | index={}", xpath, frameIndex);
        driver.switchTo().frame(frameIndex);
        log.info("SwitchFrameIfPresent | SUCCESS | xpath={} | index={}", xpath, frameIndex);
    }

}
