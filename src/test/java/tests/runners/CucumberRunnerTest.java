package tests.runners;

import framework.DataManager.googledrive.DownloadFile;
import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import net.masterthought.cucumber.Configuration;
import net.masterthought.cucumber.ReportBuilder;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.runner.RunWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = {
                "src/test/java/tests/features/Debug_Test.feature"
        },
        glue = {"tests.steps", "framework.setup.hook"},
        tags = "@testcase",
        monochrome = true,
        plugin = {
                "html:target/cucumber-html-report/index.html",
                "json:target/cucumber-html-report/CucumberTestReport.json"
        })
public class CucumberRunnerTest {

  private static final Logger log = LoggerFactory.getLogger(CucumberRunnerTest.class);

  private static final File CUCUMBER_JSON = new File("target/cucumber-html-report/CucumberTestReport.json");
  private static final File CHART_REPORT_DIR = new File("target/cucumber-chart-report");

  @BeforeClass
  public static void setupClass() throws IOException, GeneralSecurityException {
    log.info("TestData | START | action=downloadFromGoogleDrive");
    DownloadFile.downloadTestFilesFromGoogleDrive();
    log.info("TestData | SUCCESS | action=downloadFromGoogleDrive");
  }

  @AfterClass
  public static void generateMasterThoughtReport() {
    if (!CUCUMBER_JSON.isFile()) {
      log.warn("Report | SKIP | reason=jsonMissing | path={}", CUCUMBER_JSON.getAbsolutePath());
      return;
    }
    try {
      List<String> jsonFiles = Collections.singletonList(CUCUMBER_JSON.getAbsolutePath());
      Configuration configuration = new Configuration(CHART_REPORT_DIR, "Salesforce-BDD-Automation-Framework");
      new ReportBuilder(jsonFiles, configuration).generateReports();
      log.info("Report | SUCCESS | typeAndPressTab=masterthought | outputDir={}", CHART_REPORT_DIR.getAbsolutePath());
    } catch (Exception e) {
      log.error("Report | FAIL | typeAndPressTab=masterthought | errorType={}", e.getClass().getSimpleName(), e);
    }
  }

}