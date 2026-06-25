package framework.utils;

import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.Select;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElementActions {

    private static final Logger log = LoggerFactory.getLogger(ElementActions.class);
    private static final int MAX_RETRIES = 3;
    private static final int ELEMENT_WAIT_TIMEOUT_SECONDS = 60;
    private static final int PRESENCE_CHECK_TIMEOUT_SECONDS = 1;
    private static final ThreadLocal<Integer> actionLogSuppressionDepth = ThreadLocal.withInitial(() -> 0);
    private final WebDriver driver;
    private final WaitHelper wait;
    private final JavascriptExecutor js;

    public ElementActions(WebDriver driver) {
        WebDriver d = Objects.requireNonNull(driver, "driver");
        if (!(d instanceof JavascriptExecutor)) {
            throw new IllegalArgumentException("driver must implement JavascriptExecutor");
        }
        this.driver = d;
        this.wait = new WaitHelper(d, ELEMENT_WAIT_TIMEOUT_SECONDS);
        this.js = (JavascriptExecutor) d;
    }

    public <T> T withoutActionLogs(Supplier<T> supplier) {
        Objects.requireNonNull(supplier, "supplier");
        int depth = actionLogSuppressionDepth.get() + 1;
        actionLogSuppressionDepth.set(depth);
        try {
            return supplier.get();
        } finally {
            if (depth <= 1) {
                actionLogSuppressionDepth.remove();
            } else {
                actionLogSuppressionDepth.set(depth - 1);
            }
        }
    }

    private boolean isActionLogSuppressed() {
        return actionLogSuppressionDepth.get() > 0;
    }

    private String contextFor(String xpath) {
        return Objects.requireNonNull(xpath, "xpath");
    }

    private By byXpath(String xpath) {
        return By.xpath(Objects.requireNonNull(xpath, "xpath"));
    }

    private void runWithRetry(String context, String logAction, Runnable action) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(action, "action");
        final boolean doLog = logAction != null && !isActionLogSuppressed();
        for (int attempts = 1; attempts <= MAX_RETRIES; attempts++) {
            try {
                if (attempts > 1) {
                    moveCursorAway();
                }
                if (attempts == MAX_RETRIES) {
                    if (doLog) {
                        log.warn("{} | FINAL ATTEMPT WAIT | context={}", logAction, context);
                    }
                    wait.pause(5000);
                }
                action.run();
                if (doLog) {
                    log.info("{} | SUCCESS | {}", logAction, context);
                }
                return;
            } catch (Exception e) {
                if (doLog) {
                    log.warn("{} | RETRY | attempt={}/{} | errorType={} | context={}",
                            logAction,
                            attempts,
                            MAX_RETRIES,
                            e.getClass().getSimpleName(),
                            context);
                }
                if (attempts == MAX_RETRIES) {
                    if (doLog) {
                        log.error("{} | FAIL | {} | errorType={}",
                                logAction,
                                context,
                                e.getClass().getSimpleName(),
                                e);
                    }
                    throw new IllegalStateException(
                            String.format("ElementActions | %s | exhausted retries | %s",
                                    logAction,
                                    context),
                            e);
                }
            }
        }
    }

    private <T> T runWithRetryForResult(String context, String logAction, Supplier<T> action, Function<T, String> successResultDetail) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(action, "action");
        final boolean doLog = logAction != null && !isActionLogSuppressed();
        Exception lastError = null;
        for (int attempts = 1; attempts <= MAX_RETRIES; attempts++) {
            try {
                if (attempts > 1) {
                    moveCursorAway();
                }
                if (attempts == MAX_RETRIES) {
                    if (doLog) {
                        log.warn("{} | FINAL ATTEMPT WAIT | context={}", logAction, context);
                    }
                    wait.pause(5000);
                }
                T result = action.get();
                if (doLog) {
                    if (successResultDetail != null) {
                        log.info("{} | SUCCESS | {} | {}",
                                logAction,
                                context,
                                successResultDetail.apply(result));
                    } else {
                        log.info("{} | SUCCESS | {}", logAction, context);
                    }
                }
                return result;
            } catch (Exception e) {
                lastError = e;
                if (doLog) {
                    log.warn("{} | RETRY | attempt={}/{} | errorType={} | context={}",
                            logAction,
                            attempts,
                            MAX_RETRIES,
                            e.getClass().getSimpleName(),
                            context);
                }
                if (attempts == MAX_RETRIES) {
                    if (doLog) {
                        log.error("{} | FAIL | {} | errorType={}",
                                logAction,
                                context,
                                e.getClass().getSimpleName(),
                                e);
                    }
                    throw new IllegalStateException(
                            String.format("ElementActions | exhausted retries | %s", context),
                            e);
                }
            }
        }
        throw new IllegalStateException(
                String.format("ElementActions | exhausted retries | %s", context),
                lastError);
    }

    private void scrollIntoView(WebElement element) {
        js.executeScript("arguments[0].scrollIntoView({block: 'center', inline: 'nearest'});", element);
        wait.pause(WaitHelper.STABILITY_PAUSE_MS);
    }

    private void moveCursorAway() {
        try {
            new Actions(driver)
                    .moveByOffset(50, 50)
                    .perform();
        } catch (Exception ignored) {
        }
    }

    private void clearWithKeyboard(WebElement element) {
        element.click();
        wait.pause(WaitHelper.STABILITY_PAUSE_MS);
        element.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
    }

    public void click(String xpath) {
        By locator = byXpath(xpath);
        String ctx = contextFor(xpath);
        runWithRetry(ctx, "click", () -> {
            WebElement element = wait.waitForClickable(locator);
            try {
                scrollIntoView(element);
                wait.pause(WaitHelper.STABILITY_PAUSE_MS);
                element.click();
            } catch (ElementClickInterceptedException e) {
                WebElement fresh = driver.findElement(locator);
                scrollIntoView(fresh);
                wait.pause(WaitHelper.STABILITY_PAUSE_MS);
                js.executeScript("arguments[0].click();", fresh);
            }
        });
    }

    public void jsClick(String xpath) {
        By locator = byXpath(xpath);
        String ctx = contextFor(xpath);
        runWithRetry(ctx, "jsClick", () -> {
            WebElement element = wait.waitForClickable(locator);
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            js.executeScript("arguments[0].click();", element);
        });
    }

    public void jsClick(WebElement element) {
        Objects.requireNonNull(element, "element");
        runWithRetry("element", "jsClickElement", () -> {
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            js.executeScript("arguments[0].click();", element);
        });
    }

    public void clickIfPresent(String xpath, int timeout) {
        By locator = byXpath(xpath);
        String ctx = contextFor(xpath);
        wait.waitForAnyClickableOptional(timeout, locator).ifPresent(element -> runWithRetry(ctx, "clickIfPresent", () -> {
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            element.click();
        }));
    }

    public void jsClickIfPresent(String xpath, int timeout) {
        By locator = byXpath(xpath);
        String ctx = contextFor(xpath);
        wait.waitForAnyClickableOptional(timeout, locator).ifPresent(element -> runWithRetry(ctx, "jsClickIfPresent", () -> {
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            js.executeScript("arguments[0].click();", element);
        }));
    }

    public void actionsClickIfPresent(String xpath, int timeout) {
        By locator = byXpath(xpath);
        String ctx = contextFor(xpath);
        wait.waitForAnyClickableOptional(timeout, locator).ifPresent(element -> runWithRetry(ctx, "jsClickIfPresent", () -> {
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            new Actions(driver).moveToElement(element).pause(Duration.ofMillis(500)).click().perform();
        }));
    }

    public void clickFirstAvailableElement(String... xPaths) {
        By[] locators = Arrays.stream(xPaths).map(this::byXpath).toArray(By[]::new);
        runWithRetry("candidates=" + xPaths.length, "clickFirstAvailableElement", () -> {
            WebElement element = wait.waitForAnyClickable(locators);
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            element.click();
        });
    }

    public void jsClickFirstAvailableElement(String... xPaths) {
        By[] locators = Arrays.stream(xPaths).map(this::byXpath).toArray(By[]::new);
        runWithRetry("candidates=" + xPaths.length, "jsClickFirstAvailableElement", () -> {
            WebElement element = wait.waitForAnyClickable(locators);
            scrollIntoView(element);
            js.executeScript("arguments[0].click();", element);
        });
    }

    public void actionsClickFirstAvailableElement(String... xPaths) {
        By[] locators = Arrays.stream(xPaths).map(this::byXpath).toArray(By[]::new);
        runWithRetry("candidates=" + xPaths.length, "actionsClickFirstAvailableElement", () -> {
            WebElement element = wait.waitForAnyClickable(locators);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            new Actions(driver).moveToElement(element).pause(Duration.ofMillis(500)).click().perform();
        });
    }

    public void jsClickElementWithClosestTextLength(String xpath, String relatedList) {
        By locator = byXpath(xpath);
        runWithRetry(xpath, "jsClickElementWithClosestTextLength", () -> {
            List<WebElement> elements = wait.waitForAllVisible(locator);
            WebElement best = elements.stream().min(Comparator.comparingInt(e -> Math.abs((e.getText() != null ? e.getText().length() : 0) - relatedList.length()))).orElseThrow(() -> new NoSuchElementException("No match"));
            scrollIntoView(best);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            js.executeScript("arguments[0].click();", best);
        });
    }

    public void actionsClick(String xpath) {
        By locator = byXpath(xpath);
        String ctx = contextFor(xpath);
        runWithRetry(ctx, "actionsClick", () -> {
            WebElement element = wait.waitForClickable(locator);
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            new Actions(driver).moveToElement(element).pause(Duration.ofMillis(500)).click().build().perform();
        });
    }

    public void moveToElement(String xpath) {
        By locator = byXpath(xpath);
        String ctx = contextFor(xpath);
        runWithRetry(ctx, "moveToElement", () -> {
            WebElement element = wait.waitForVisible(locator);
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            new Actions(driver).moveToElement(element).perform();
        });
    }

    public boolean isVisible(String xpath) {
        return wait.waitForAnyVisibleOptional(PRESENCE_CHECK_TIMEOUT_SECONDS, byXpath(xpath)).isPresent();
    }

    public boolean isPresent(String xpath) {
        return wait.waitForAnyPresentOptional(PRESENCE_CHECK_TIMEOUT_SECONDS, byXpath(xpath)).isPresent();
    }

    public boolean isEnabled(String xpath) {
        return wait.waitForAnyVisibleOptional(PRESENCE_CHECK_TIMEOUT_SECONDS, byXpath(xpath))
                .map(WebElement::isEnabled)
                .orElse(false);
    }

    public boolean isAnyPresent(String... xpaths) {
        Objects.requireNonNull(xpaths, "xpaths");
        if (xpaths.length == 0) {
            return false;
        }
        By[] locators = Arrays.stream(xpaths).map(this::byXpath).toArray(By[]::new);
        return wait.waitForAnyVisibleOptional(PRESENCE_CHECK_TIMEOUT_SECONDS, locators).isPresent();
    }

    public void handleCheckbox(String xpath, String value) {
        By locator = byXpath(xpath);
        boolean desired = value.equalsIgnoreCase("Yes") || value.equalsIgnoreCase("True");
        runWithRetry(xpath, "handleCheckbox", () -> {
            WebElement element = wait.waitForPresence(locator);
            if (element.isSelected() != desired) {
                scrollIntoView(element);
                wait.pause(WaitHelper.STABILITY_PAUSE_MS);
                js.executeScript("arguments[0].click();", element);
            }
        });
    }

    public void typeAndPressTab(String xpath, String text) {
        By locator = byXpath(xpath);
        runWithRetry(xpath + " | " + text, "type", () -> {
            WebElement element = wait.waitForVisible(locator);
            element.clear();
            try {
                scrollIntoView(element);
                wait.pause(WaitHelper.STABILITY_PAUSE_MS);
                element.sendKeys(text);
                element.sendKeys(Keys.TAB);
            } catch (WebDriverException e) {
                js.executeScript("arguments[0].value=arguments[1]; arguments[0].dispatchEvent(new Event('change'));", element, text);
            }
        });
    }

    public void type(String xpath, String text) {
        By locator = byXpath(xpath);
        runWithRetry(xpath + " | " + text, "type", () -> {
            WebElement element = wait.waitForVisible(locator);
            try {
                scrollIntoView(element);
                wait.pause(WaitHelper.STABILITY_PAUSE_MS);
                clearWithKeyboard(element);
                element.sendKeys(text);
            } catch (WebDriverException e) {
                js.executeScript("arguments[0].value=arguments[1]; arguments[0].dispatchEvent(new Event('change'));", element, text);
            }
        });
    }

    public String getText(String xpath) {
        By locator = byXpath(xpath);
        return runWithRetryForResult(xpath, "getText", () -> {
            WebElement element = wait.waitForVisible(locator);
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            String raw = element.getText();
            return raw == null ? "" : raw;
        }, t -> "text=" + t);
    }

    public String getTextIFPresent(String xpath) {
        By locator = byXpath(xpath);
        return runWithRetryForResult(xpath, "getTextIFPresent", () -> {
            WebElement element = wait.waitForPresence(locator);
            scrollIntoView(element);
            wait.pause(WaitHelper.STABILITY_PAUSE_MS);
            String raw = element.getText();
            return raw == null ? "" : raw;
        }, t -> "text=" + t);
    }

    public String getAttribute(String xpath, String attribute) {
        By locator = byXpath(xpath);
        return runWithRetryForResult(xpath, "getAttribute", () -> wait.waitForPresence(locator).getAttribute(attribute), v -> "value=" + v);
    }

    public String getAttribute(WebElement element, String attribute) {
        return runWithRetryForResult("element", "getAttributeElement", () -> element.getAttribute(attribute), v -> "value=" + v);
    }

    public boolean isButtonDisabled(String xpath) {
        return runWithRetryForResult(xpath, "isButtonDisabled", () ->
                        "true".equalsIgnoreCase(wait.waitForVisible(byXpath(xpath)).getAttribute("aria-disabled")),
                b -> "disabled=" + b);
    }

    public String getValue(String xpath) {
        return runWithRetryForResult(xpath, "getValue", () ->
                        wait.waitForPresence(byXpath(xpath)).getAttribute("value"),
                v -> "value=" + v);
    }

    public String getInnerText(String xpath) {
        return runWithRetryForResult(xpath, "getInnerText", () ->
                        wait.waitForPresence(byXpath(xpath)).getAttribute("innerText"),
                v -> "value=" + v);
    }

    public String getDataValue(String xpath) {
        return runWithRetryForResult(xpath, "getTitle", () ->
                        wait.waitForPresence(byXpath(xpath)).getAttribute("data-value"),
                v -> "value=" + v);
    }

    public boolean isFieldRequired(String xpath) {
        return runWithRetryForResult(xpath, "isFieldRequired", () -> {
            String title = wait.waitForVisible(byXpath(xpath)).getAttribute("title");
            return title != null && "required".equalsIgnoreCase(title.trim());
        }, b -> "required=" + b);
    }

    public String getTextOrTitleOrPlaceholder(String xpath) {
        String text = getText(xpath);
        if (!text.isBlank()) {
            return text;
        }
        String title = getAttribute(xpath, "title");
        if (!title.isBlank()) {
            return title;
        }
        String placeholder = getAttribute(xpath, "placeholder");
        return placeholder != null ? placeholder : "";
    }

    public WebElement getElement(String xpath) {
        return wait.waitForVisible(byXpath(xpath));
    }

    public List<WebElement> getElements(String xpath) {
        return wait.waitForAllVisible(byXpath(xpath));
    }

    public int getElementsCount(String xpath) {
        return getElements(xpath).size();
    }

    public void selectDropdownByVisibleText(String xpath, String text) {
        runWithRetry(xpath, "selectDropdownByVisibleText", () -> new Select(wait.waitForVisible(byXpath(xpath))).selectByVisibleText(text));
    }

    public List<String> getDropdownOptions(String xpath) {
        return runWithRetryForResult(xpath, "getDropdownOptions", () ->
                new Select(wait.waitForVisible(byXpath(xpath))).getOptions().stream()
                        .map(WebElement::getText)
                        .filter(t -> t != null && !t.isBlank())
                        .map(String::trim)
                        .sorted()
                        .collect(Collectors.toList()),
                l -> "count=" + l.size());
    }

    public String getFirstSelectedDropdownOption(String xpath) {
        return runWithRetryForResult(xpath, "getFirstSelectedDropdownOption", () -> new Select(wait.waitForVisible(byXpath(xpath))).getFirstSelectedOption().getText(), t -> "selected=" + t);
    }

    public boolean isCheckBoxChecked(String xpath) {
        try {
            return wait.waitForVisible(byXpath(xpath)).isSelected();
        } catch (TimeoutException e) {
            return false;
        }
    }

    public void pressEnter() {
        runWithRetry("activeElement", "KeyEnter", () -> driver.switchTo().activeElement().sendKeys(Keys.ENTER));
    }

    public void pressTab() {
        runWithRetry("activeElement", "KeyTab", () -> driver.switchTo().activeElement().sendKeys(Keys.TAB));
    }

    public void typeOnActiveElement(String text) {
        Objects.requireNonNull(text, "text");
        runWithRetry("activeElement", "typeOnActiveElement | " + text,
                () -> driver.switchTo().activeElement().sendKeys(text));
    }

    public int getRowIndexOfElement(WebElement element) {
        return runWithRetryForResult("rowIndex", "getRowIndexOfElement", () -> ((Number) js.executeScript("return arguments[0].offsetParent.parentElement.rowIndex;", element)).intValue(), i -> "index=" + i);
    }
}
