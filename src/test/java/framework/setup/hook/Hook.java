package framework.setup.hook;

import java.util.Map;
import java.util.StringJoiner;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import framework.setup.assertions.SoftAssertContext;
import framework.setup.driver.Driver;

public class Hook {

    private static final Logger log = LoggerFactory.getLogger(Hook.class);
    private static final ThreadLocal<Long> startTime = new ThreadLocal<>();

    @Before
    public void before(Scenario scenario) {
        MDC.put("scenario", scenario.getName());
        startTime.set(System.nanoTime());
        log.info("===== Scenario START: {} =====", scenario.getName());
        Driver.initDriver();
        SoftAssertContext.clearAll();
    }

    @After
    public void after(Scenario scenario) {
        long duration = (System.nanoTime() - startTime.get()) / 1_000_000;
        try {
            if (scenario.isFailed()) {
                attachScreenshot(scenario, "Cucumber Failure");
            }
            if (SoftAssertContext.hasFailures()) {
                StringJoiner joiner = new StringJoiner("\n");
                SoftAssertContext.getErrors().forEach(joiner::add);
                for (Map.Entry<String, byte[]> entry : SoftAssertContext.getScreenshots().entrySet()) {
                    scenario.attach(entry.getValue(), "image/png", entry.getKey());
                }
                String failureSummary = joiner.toString();
                log.error("Soft Assertions FAILED:\n{}", failureSummary);
                throw new AssertionError(failureSummary);
            }
            log.info("===== Scenario END: {} | Status: {} | Duration: {} ms =====",
                    scenario.getName(),
                    scenario.isFailed() ? "FAIL" : "PASS",
                    duration);

        } finally {
            Driver.quitDriver();
            SoftAssertContext.clearAll();
            MDC.clear();
            startTime.remove();
        }
    }

    private void attachScreenshot(Scenario scenario, String name) {
        try {
            byte[] screenshot = ((org.openqa.selenium.TakesScreenshot) Driver.getDriver())
                    .getScreenshotAs(org.openqa.selenium.OutputType.BYTES);
            scenario.attach(screenshot, "image/png", name);
        } catch (Exception e) {
            log.warn("Screenshot capture failed: {}", e.getMessage());
        }
    }
}
