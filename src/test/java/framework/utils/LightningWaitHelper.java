package framework.utils;

import java.util.Arrays;
import java.util.Objects;

import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LightningWaitHelper {

    private static final Logger log = LoggerFactory.getLogger(LightningWaitHelper.class);

    public static final int DEFAULT_ANY_FIELD_TIMEOUT_SECONDS = 5;

    private final WaitHelper wait;

    public LightningWaitHelper(WebDriver driver) {
        this.wait = new WaitHelper(Objects.requireNonNull(driver, "driver"));
    }

    private void runScenario(String name, Runnable steps) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(steps, "steps");
        try {
            steps.run();
            log.info("Wait | SUCCESS | scenario={}", name);
        } catch (TimeoutException e) {
            log.warn("Wait | FAIL | scenario={} | reason=timeout | timeoutSec={}",
                    name, wait.getTimeoutSeconds(), e);
            throw e;
        } catch (WebDriverException e) {
            log.warn("Wait | FAIL | scenario={} | reason={} | detail={}",
                    name, e.getClass().getSimpleName(), e.getMessage(), e);
            throw e;
        }
    }

    public void staticWait(int timeoutMillis) {
        wait.pause(timeoutMillis);
    }

    public void waitForLightningReady(){
        runScenario("waitForLightningReady", wait::waitForLightningReady);
    }

    public void waitForRecordFlexipage() {
        runScenario("recordFlexipage", () -> {
            wait.waitForUrlMatches(".*/lightning/r/.*/view");
            wait.waitForLightningReady();
            wait.waitForVisible(By.xpath("//div[contains(@class,'active')]//div[contains(@class,'recordHomeFlexipage')]"));
            wait.waitForVisible(By.xpath("//slot[@name='primaryField']"));
        });
    }

    public void waitForHomePage() {
        runScenario("homePage", () -> {
            wait.waitForAnyUrlMatches(".*/lightning/page/home",
                    ".*/lightning/r/leaseworks__Global_Accounting_Setup__c.*");
        });
    }

    public void waitForRelatedList() {
        runScenario("relatedList", () -> {
            wait.waitForAnyUrlMatches(".*/lightning/r/[^/]+/[^/]+/related/[^/]+/view($|\\?.*)",
                    ".*/lightning/cmp/force__dynamicRelatedListViewAll($|\\?.*)");
            wait.waitForLightningReady();
            wait.waitForVisible(By.xpath("//div[contains(@class,'active')]//div[contains(@class,'listViewContainer')]"));
        });
    }

    public void waitForNavigationBar() {
        runScenario("navigationBar", () -> {
            wait.waitForLightningReady();
            wait.waitForVisible(By.id("oneHeader"));
        });
    }

    public void waitForRemoveAttachAssemblyUi() {
        runScenario("waitForRemoveAttachAssemblyUi", () -> {
            wait.waitForLightningReady();
            wait.waitForAnyUrlMatches(".*/lightning/cmp/leaseworks__RemoveAssembly.*",
                    ".*/lightning/cmp/leaseworks__InstallAssembly.*");
            wait.waitForClickable(By.xpath("//button[text()='Save']"));
            wait.waitForClickable(By.xpath("//button[text()='Cancel']"));
        });
    }

    public void waitForFlexipageEditableForm() {
        runScenario("waitForFlexipageEditableForm", () -> {
            wait.waitForLightningReady();
            wait.waitForClickable(By.xpath("//button[text()='Save']"));
            wait.waitForClickable(By.xpath("//button[text()='Cancel']"));
        });
    }

    public void waitForUtilizationStudio() {
        runScenario("waitForUtilizationStudio", () -> {
            wait.waitForLightningReady();
            wait.waitForAnyUrlMatches(
                    ".*/lightning/cmp/leaseworks__astUrUtilizationStudio($|\\?.*)",
                    ".*/lightning/o/leaseworks__Utilization_Report__c($|/.*)",
                    ".*/lightning/n/Utilization_Studio_New($|\\?.*)"
            );
            By studioComponent = By.cssSelector("leaseworks-ast-ur-utilization-studio");
            By studioBtn = By.xpath("//div[contains(@class,'windowViewMode-normal')]//button[@title='Create Utilization']");
            By expandArrow = By.xpath("//lightning-button-icon[@data-elm-name='Hide' or @data-elm-name='Show']//button//lightning-primitive-icon");
            wait.waitForVisible(studioComponent);
            wait.waitForClickable(studioBtn);
            wait.waitForVisible(expandArrow);
        });
    }

    public void waitForLightningElement(String xpath) {
        Objects.requireNonNull(xpath, "xpath");
        String name = "waitForLightningElement | " + xpath;
        runScenario(name, () -> {
            wait.waitForLightningReady();
            wait.waitForVisible(By.xpath(xpath));
        });
    }

    public void waitForLightningElementToDisappear(String xpath){
        Objects.requireNonNull(xpath, "xpath");
        String name = "waitForLightningElementToDisappear | " + xpath;
        runScenario(name, () -> {
            wait.pause(1500);
            wait.waitForInvisible(By.xpath(xpath));
        });
    }

    public void waitForQuickActionsPanel() {
        runScenario("waitForQuickActionsPanel", () -> {
            wait.waitForLightningReady();
            wait.waitForUrlMatches(".*/lightning/action/quick/.*");
            By quickActionsPanel = By.xpath("//div[@class='quick-actions-panel']");
            wait.waitForVisible(quickActionsPanel);
        });
    }

    public boolean waitForAnyFieldVisible(String... xpaths) {
        return waitForAnyFieldVisible(DEFAULT_ANY_FIELD_TIMEOUT_SECONDS, xpaths);
    }

    public boolean waitForAnyFieldVisible(int timeoutSeconds, String... xpaths) {
        Objects.requireNonNull(xpaths, "xpaths");
        if (xpaths.length == 0) {
            throw new IllegalArgumentException("At least one xpath is required");
        }
        if (timeoutSeconds <= 0) {
            throw new IllegalArgumentException("timeoutSeconds must be positive");
        }
        By[] locators = Arrays.stream(xpaths)
                .map(xp -> By.xpath(Objects.requireNonNull(xp, "xpath")))
                .toArray(By[]::new);
        return wait.waitForAnyVisibleOptional(timeoutSeconds, locators).isPresent();
    }

    public void waitForGenerateEscSchedulesUi() {
        runScenario("generateEscSchedulesUi", () -> {
            wait.waitForLightningReady();
            wait.waitForUrlMatches(".*/lightning/action/quick/.*");
            By uiTitle = By.xpath("//div[text()='Generate Escalation Rate Schedule' or text()='Set Rates']");
            By footerButton = By.xpath("//button[text()='Save']");
            wait.waitForVisible(uiTitle);
            wait.waitForClickable(footerButton);
        });
    }

    public void waitForActionContent() {
        runScenario("actionContent", () -> {
            wait.waitForLightningReady();
            By actionContent = By.cssSelector(".actionContent.runtime_approval_processActionContent");
            wait.waitForVisible(actionContent);
        });
    }

    public void waitForAccountingCustomTab() {
        runScenario("accountingCustomTab", () -> {
            wait.waitForLightningReady();
            By customTab = By.cssSelector("leaseworks-accounting-custom-tab-l-w-c");
            wait.waitForVisible(customTab);
        });
    }

    public void waitForObjectListView() {
        runScenario("objectListView", () -> {
            wait.waitForLightningReady();
            wait.waitForUrlMatches(".*/lightning/o/.*");
            By objectList = By.xpath("//div[contains(@class,'active')]//lightning-datatable");
            wait.waitForAnyVisibleOptional(10,objectList);
        });
    }

    public void waitManageSubFundsComponent() {
        runScenario("manageSubFundsUi", () -> {
            wait.waitForLightningReady();
            wait.waitForUrlMatches(".*/lightning/n/leaseworks__Manage_Sub_Funds.*");
            By uiHeader = By.xpath("//b[normalize-space()='Manage Sub-Funds']");
            By button = By.xpath("//button[text()='Cancel']");
            wait.waitForVisible(uiHeader);
            wait.waitForClickable(button);
        });
    }

    public void waitUtilizationSnapshotStudio() {
        runScenario("utilizationSnapshotStudio", () -> {
            wait.waitForLightningReady();
            wait.waitForAnyUrlMatches(".*/lightning/o/leaseworks__Utilization_Snapshot__c/.*",
                    ".*/lightning/r/leaseworks__Utilization_Snapshot__c/.*");
            By uiHeader = By.xpath("//h2[contains(text(),'TSN/CSN Snapshot')]");
            wait.waitForVisible(uiHeader);
        });
    }

    public void waitForStageNavigator() {
        runScenario("stageNavigator", () -> {
            wait.waitForLightningReady();
            By stageNavigator = By.xpath("//div[contains(@class,'path__track')]//ul[@class='slds-path__nav']//li");
            wait.waitForClickable(stageNavigator);
        });
    }

    public void waitForMRClaimComponent() {
        runScenario("mrClaimComponent", () -> {
            wait.waitForLightningReady();
            By claimComp = By.xpath("//div[contains(@class,'path__track')]//ul[@class='slds-path__nav']//li");
            wait.waitForVisible(claimComp);
        });
    }

    public void waitForLlpDiskSheetComponent() {
        runScenario("waitForLlpDiskSheetComponent", () -> {
            wait.waitForLightningReady();
            By diskSheetComp = By.xpath("//h2[text()='LLP Disk Sheet']");
            By diskSheetButton = By.xpath("//button[@title='Close']");
            wait.waitForUrlMatches(".*/lightning/cmp/leaseworks__LLPDiskSheet.*");
            wait.waitForVisible(diskSheetComp);
            wait.waitForVisible(diskSheetButton);
        });
    }

    public void waitForGlobalSearchResult() {
        runScenario("waitForGlobalSearchResult", () -> {
            wait.waitForLightningReady();
            By uiTable = By.xpath("(//table[contains(@class,'uiVirtualDataTable')])[1]");
            By helpMessage = By.xpath("//h2[text()='Don’t see your result?']");
            wait.waitForPresence(uiTable);
            wait.waitForVisible(helpMessage);
        });
    }

    public void waitForRentStudio() {
        runScenario("waitForRentStudio", () -> {
            wait.waitForLightningReady();
            By rentStudio = By.xpath("//leaseworks-rent-studio-main-body");
            By rentStudioLayout = By.xpath("//lightning-layout[@leaseworks-rentstudiobillingparameters_rentstudiobillingparameters]");
            wait.waitForAnyUrlMatches(".*/lightning/o/leaseworks__Stepped_Rent__c/.*",
            ".*/lightning/r/leaseworks__Stepped_Rent__c/.*");
            wait.waitForVisible(rentStudio);
            wait.waitForVisible(rentStudioLayout);
        });
    }

    public void waitForRentSlipAdjustmentUi() {
        runScenario("waitForRentSlipAdjustmentUi", () -> {
            wait.waitForLightningReady();
            By rentSlipAdjustmentUi = By.xpath("//h2//span[text()='Rent Slip Adjustments']");
            By rentSlipAdjustmentUiButton = By.xpath("//button[text()='Cancel']");
            wait.waitForVisible(rentSlipAdjustmentUi);
            wait.waitForVisible(rentSlipAdjustmentUiButton);
        });
    }

    public void waitForEditLinesUi() {
        runScenario("waitForEditLinesUi", () -> {
            wait.waitForLightningReady();
            By editLinesUi = By.xpath("//h2[text()='Line Adjustment']");
            By editLinesUiButton = By.xpath("//button[text()='Save']");
            wait.waitForVisible(editLinesUi);
            wait.waitForVisible(editLinesUiButton);
        });
    }

    public void waitForInvoiceAdjustmentsUi() {
        runScenario("waitForInvoiceAdjustmentsUi", () -> {
            wait.waitForLightningReady();
            By invoiceAdjustmentUi = By.xpath("//span[text()='Invoice Adjustments']");
            By invoiceAdjustmentUiButton = By.xpath("//button[text()='Save']");
            wait.waitForVisible(invoiceAdjustmentUi);
            wait.waitForVisible(invoiceAdjustmentUiButton);
        });
    }

    public void waitForBulkInvoice() {
        runScenario("waitForBulkInvoice", () -> {
            wait.waitForLightningReady();
            By bulkInvoiceComp = By.xpath("//div[@class='leaseworksBulkInvoicingCmp']");
            wait.waitForUrlMatches(".*/lightning/n/Bulk_Invoicing");
            wait.waitForVisible(bulkInvoiceComp);
        });
    }

    public void waitForAnalysisCodeUi() {
        runScenario("waitForAnalysisCodeUi", () -> {
            wait.waitForLightningReady();
            By analysisCodeComp = By.xpath("//h2[text()='Update Analysis Code']");
            wait.waitForUrlMatches(".*Update_Analysis_Code.*");
            wait.waitForVisible(analysisCodeComp);
        });
    }

    public void waitForCreatePayableUi() {
        runScenario("waitForCreatePayableUi", () -> {
            wait.waitForLightningReady();
            By headerComp = By.xpath("//h2[text()='Create Payable']");
            wait.waitForUrlMatches(".*/leaseworks__Payable__c/.*");
            wait.waitForVisible(headerComp);
        });
    }

      public void waitForCreatePaymentUi() {
        runScenario("waitForCreatePaymentUi", () -> {
          wait.waitForLightningReady();
          By headerComp = By.xpath("//h2[text()='Edit Payment']");
          wait.waitForUrlMatches(".*/leaseworks__Payment__c/.*");
          wait.waitForVisible(headerComp);
        });
      }

      public void waitForManualJlUi() {
        runScenario("waitForManualJlUi", () -> {
          wait.waitForLightningReady();
          By headerComp = By.xpath("//*[text()='Manual Journal']");
          wait.waitForUrlMatches(".*/lightning/cmp/leaseworks__ManualJLsComponent.*");
          wait.waitForVisible(headerComp);
        });
      }

    public void waitForReconciliationStudio() {
        runScenario("waitForReconciliationStudio", () -> {
            wait.waitForLightningReady();
            By headerComp = By.xpath("//h2[contains(text(),'Reconciliation')]");
            By button = By.xpath("//button[text()='Cancel']");
            wait.waitForAnyUrlMatches(".*/lightning/o/leaseworks__Reconciliation_Schedule__c/.*",
                    ".*/lightning/r/leaseworks__Reconciliation_Schedule__c/.*");
            wait.waitForVisible(headerComp);
            wait.waitForAllVisible(button);
        });
    }
}
