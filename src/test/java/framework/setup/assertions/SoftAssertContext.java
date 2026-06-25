package framework.setup.assertions;

import java.util.*;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import framework.setup.driver.Driver;

public final class SoftAssertContext {

    private static final Logger log = LoggerFactory.getLogger(SoftAssertContext.class);

    private SoftAssertContext() {}

    private static final List<String> errors = new ArrayList<>();
    private static final Map<String, byte[]> screenshots = new LinkedHashMap<>();

    public static void addFailure(String message) {
        log.error("SoftAssert Failure: {}", message);
        errors.add(message);
        captureScreenshot(message);
    }

    private static void captureScreenshot(String message) {
        try {
            byte[] screenshot = ((TakesScreenshot) Driver.getDriver())
                    .getScreenshotAs(OutputType.BYTES);
            screenshots.put(message, screenshot);
        } catch (Exception e) {
            log.warn("Screenshot capture failed: {}", e.getMessage());
        }
    }

    public static boolean hasFailures() {
        return !errors.isEmpty();
    }

    public static List<String> getErrors() {
        return errors;
    }

    public static Map<String, byte[]> getScreenshots() {
        return screenshots;
    }

    public static void clearAll() {
        errors.clear();
        screenshots.clear();
    }
}
