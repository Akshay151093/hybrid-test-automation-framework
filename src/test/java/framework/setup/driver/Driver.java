package framework.setup.driver;

import java.time.Duration;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Driver {

    private static final Logger log = LoggerFactory.getLogger(Driver.class);

    private static WebDriver driver;

    private Driver() {}

    public static void initDriver() {
        if (driver != null) {
            log.warn("Driver already initialized");
            return;
        }
        try {
            ChromeOptions options = getChromeOptions();
            driver = new ChromeDriver(options);
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(180));
            driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(180));
            driver.manage().timeouts().implicitlyWait(Duration.ZERO);
            log.info("Driver initialized successfully");
        } catch (Exception e) {
            log.error("Driver initialization failed", e);
            throw new RuntimeException(e);
        }
    }

    private static ChromeOptions getChromeOptions() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-notifications");
        options.addArguments("--disable-extensions");
        options.addArguments("--disable-popup-blocking");
        options.addArguments("--disable-infobars");
        options.addArguments("--force-device-scale-factor=1");
        options.addArguments("--remote-allow-origins=*");
        if (isRunningInCi()) {
            options.addArguments("--no-sandbox");
            options.addArguments("--disable-dev-shm-usage");
        }
        return options;
    }

    private static boolean isRunningInCi() {
        return "true".equalsIgnoreCase(System.getenv("CI")) || System.getenv("CIRCLECI") != null;
    }

    public static WebDriver getDriver() {
        if (driver == null) {
            throw new IllegalStateException("Driver not initialized");
        }
        return driver;
    }

    public static void quitDriver() {
        if (driver != null) {
            try {
                driver.quit();
                log.info("Driver quit successfully");
            } catch (Exception e) {
                log.warn("Driver quit failed", e);
            } finally {
                driver = null;
            }
        }
    }
}
