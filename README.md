<div align="center">

# 🚀 Hybrid Test Automation Framework

**A production-grade, hybrid BDD framework for Salesforce Lightning — built with Selenium, Cucumber & Java**

[![Java](https://img.shields.io/badge/Java-11-orange?logo=java)](https://www.oracle.com/java/)
[![Cucumber](https://img.shields.io/badge/Cucumber-7.x-brightgreen?logo=cucumber)](https://cucumber.io/)
[![Selenium](https://img.shields.io/badge/Selenium-4.x-43B02A?logo=selenium)](https://selenium.dev/)
[![Maven](https://img.shields.io/badge/Maven-3.8+-C71A36?logo=apache-maven)](https://maven.apache.org/)
[![CircleCI](https://img.shields.io/badge/CI-CircleCI-343434?logo=circleci)](https://circleci.com/)

</div>

---

## 📌 What Is This?

An end-to-end UI test automation framework designed specifically for **Salesforce Lightning** applications. It uses the **BDD (Behaviour-Driven Development)** approach with Gherkin feature files, so tests read like plain English while executing with full Selenium WebDriver power underneath.

The framework was built to solve three real problems common in Salesforce automation:

- **MFA** blocks standard username/password login → solved with session-cookie injection
- **Lightning's async rendering** causes flaky tests → solved with custom Lightning-aware waits
- **Teams need selective test execution** without touching code → solved with parameterised CircleCI pipelines triggered via Postman

---

## 🏗️ Architecture

```
salesforce-bdd-automation-framework/
│
├── .circleci/
│   └── config.yml                  ← Parameterised CI pipeline (triggered via Postman API)
│
├── src/test/java/
│   │
│   ├── framework/                  ← REUSABLE FRAMEWORK LAYER (zero test logic)
│   │   ├── DataManager/
│   │   │   ├── excel/              ExcelUtils          — read/write .xlsx test data
│   │   │   ├── googledrive/        GoogleCredential,   — pull data files from Drive at runtime
│   │   │   │                       DownloadFile
│   │   │   └── reader/             PropertyFileReader  — load application.properties
│   │   ├── pages/                  Page Object classes — locators only, no logic
│   │   │   ├── CommonPage.java     Global SF Lightning locators (nav, search, toasts)
│   │   │   ├── StandardPage.java   Record page locators (forms, related lists, buttons)
│   │   │   └── InvoicePage.java    Invoice-specific locators (wizard, adjustment, approval)
│   │   ├── setup/
│   │   │   ├── assertions/         SoftAssertContext   — collect all failures before reporting
│   │   │   ├── driver/             Driver              — thread-safe ChromeDriver singleton
│   │   │   └── hook/               Hook                — @Before/@After Cucumber lifecycle
│   │   └── utils/
│   │       ├── BrowserActions      Navigation, tabs, cookies, zoom, iframe switching
│   │       ├── ElementActions      Click, type, getText — all with 3-attempt retry
│   │       ├── LightningActions    SF-specific: lookups, picklists, hyperlink clicks
│   │       ├── LightningWaitHelper Wait for SF spinner, home page, flexipage ready
│   │       ├── WaitHelper          Explicit/fluent waits, stale element handling
│   │       ├── LocatorBuilder      MessageFormat-based dynamic XPath builder
│   │       ├── TestDataManager     Excel row binding, run-id injection, write-back
│   │       └── Assertions          Soft asserts with screenshot capture per failure
│   │
│   └── tests/                      ← TEST LAYER (uses framework, never calls Selenium directly)
│       ├── features/               Gherkin .feature files — one per module
│       ├── runners/                CucumberRunnerTest — tag/feature path driven
│       └── steps/
│           ├── other/              CommonSteps         — navigation, auth, save/verify
│           ├── salesforcestandardlayout/  StandardPageSteps — forms, buttons, related lists
│           └── modules/            InvoiceSteps, etc.  — module-specific step definitions
│
└── src/test/resources/
    └── configurations/
        └── application.properties  ← Runtime config (never commit real values)
```

---

## ⚙️ Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 11 |
| BDD Framework | Cucumber | 7.15.0 |
| UI Automation | Selenium WebDriver | 4.20.0 |
| Driver Management | WebDriverManager | 5.6.4 |
| Test Runner | JUnit | 4.13.2 |
| Build Tool | Apache Maven | 3.8+ |
| Assertions | AssertJ + Custom Soft Assert | 3.25.3 |
| Test Data | Apache POI (Excel) | 5.2.2 |
| Cloud Data Source | Google Drive API | v3 |
| Reporting | Masterthought Cucumber Reports | 5.5.3 |
| Logging | SLF4J + Logback | 2.0 / 1.5 |
| CI/CD | CircleCI | 2.1 |

---

## ✨ Key Design Decisions

### 🔐 Session-Cookie Authentication (MFA Bypass)
Salesforce enforces MFA for all users — breaking standard `sendKeys(username, password)` automation. This framework bypasses MFA by injecting a **pre-authenticated session token** as a browser cookie.

```java
browserActions.navigateToURL(url);       // land on unauthenticated page
browserActions.injectCookie(sessionId);  // inject session token
browserActions.refreshPage();            // Salesforce recognises the session
lightningWait.waitForHomePage();         // wait for Lightning to render
```

The session ID is **never stored in the repo**. It is passed at runtime via:
- Maven system property: `-DsessionId=...`
- CircleCI pipeline parameter (injected from Postman)

---

### 🧪 Soft Assertions with Screenshot-Per-Failure
Standard assertions stop the test at the first failure. This framework **collects all assertion failures** within a scenario and reports them all at the end — with a screenshot attached for each.

```
Scenario finishes
    └── Hook @After checks SoftAssertContext
           ├── 3 failures found
           ├── Screenshot 1 attached → "Field: Status | Expected: Approved | Actual: Pending"
           ├── Screenshot 2 attached → "Field: Amount | Expected: 1000 | Actual: 950"
           ├── Screenshot 3 attached → "Field: Currency | Expected: USD | Actual: null"
           └── AssertionError thrown with full failure list
```

---

### ⚡ Lightning-Aware Waits
Salesforce Lightning renders asynchronously. Standard `WebDriverWait` is not enough. `LightningWaitHelper` detects and waits for all known Salesforce spinner selectors before any assertion:

```
.slds-spinner  |  lightning-spinner  |  .forceSpinner  |  .loadingIndicator
.slds-spinner_container  |  .loadingSpinner  |  .forceInlineSpinner  |  .actionSpinner
```

A **stability window** (800ms) confirms the spinner is truly gone before proceeding — not just momentarily invisible.

---

### 🔁 Retry on Every Element Interaction
Every `click()`, `type()`, and `getText()` in `ElementActions` retries up to **3 times** with:
1. Mouse cursor moved away between attempts (avoids tooltip interference)
2. Longer pause on the final attempt before failing
3. Automatic fallback from `element.click()` → `js.executeScript("arguments[0].click()")` on `ElementClickInterceptedException`
4. `StaleElementReferenceException` ignored and re-fetched automatically

---

### 📊 Data-Driven via Excel + Google Drive
Test data lives in `.xlsx` workbooks with a tab per module. At the start of each CI run, `DownloadFile` pulls the **latest version from Google Drive** automatically — QAs can update data in Sheets without touching the code.

`TestDataManager` binds a random **run ID** to data rows, enabling parallel-safe unique record creation.

---

## 🚀 Getting Started

### Prerequisites
- Java 11+
- Maven 3.8+
- Google Chrome (latest)
- A valid Salesforce session ID for the target org

### 1. Clone the Repository
```bash
git clone https://github.com/Akshay151093/hybrid-test-automation-framework.git
cd hybrid-test-automation-framework
```

### 2. Configure the Application
Copy the template and fill in your values:
```bash
cp src/test/resources/configurations/application.properties.template \
   src/test/resources/configurations/application.properties
```

```properties
# src/test/resources/configurations/application.properties
url=https://your-org.lightning.force.com
sessionId=PLACEHOLDER          # supply via -DsessionId at runtime
File_TestPath=src/test/java/testData/
File_TestData=Demo_Data.xlsx
```

> ⚠️ **Never commit a real `sessionId`.** Supply it at runtime only.

### 3. Run Tests Locally
```bash
# All tests
mvn test

# Specific tag
mvn test -Dcucumber.filter.tags="@Regression"
mvn test -Dcucumber.filter.tags="@Invoice"

# Pass session ID + URL at runtime
mvn test \
  -Durl=https://your-org.lightning.force.com \
  -DsessionId=YOUR_SESSION_ID \
  -Dcucumber.filter.tags="@Account"
```

---

## 🔁 CI/CD — CircleCI with Postman Trigger

### How the Pipeline Works

The `.circleci/config.yml` defines **one job per test module** and **one workflow per module**, each guarded by a boolean pipeline parameter. All parameters default to `false` — nothing runs unless explicitly triggered.

```
Pipeline Parameters
    ├── url          → target Salesforce org
    ├── sessionId    → runtime secret (never stored)
    ├── Regression   → runs all modules in sequence
    ├── Invoice      → runs Invoice module only
    ├── Payment      → runs Payment module only
    └── ...
```

### Triggering via Postman

Instead of clicking in the CircleCI UI, test runs were triggered programmatically via the **CircleCI Pipeline API v2** using Postman — enabling one-click execution with custom parameters.

**Step 1 — Set up the Postman request**

| Field | Value |
|---|---|
| Method | `POST` |
| URL | `https://circleci.com/api/v2/project/gh/YOUR-USERNAME/salesforce-bdd-automation-framework/pipeline` |
| Header | `Circle-Token: YOUR_CIRCLECI_TOKEN` |
| Header | `Content-Type: application/json` |

**Step 2 — Request body (trigger Invoice suite)**
```json
{
  "parameters": {
    "url": "https://your-org.lightning.force.com",
    "sessionId": "YOUR_SESSION_ID",
    "Invoice": true
  }
}
```

**Step 3 — Trigger full regression**
```json
{
  "parameters": {
    "url": "https://your-org.lightning.force.com",
    "sessionId": "YOUR_SESSION_ID",
    "Regression": true
  }
}
```

### Pipeline Architecture Diagram

```
Postman / curl
     │
     ▼
CircleCI API v2  ──► Trigger Pipeline with parameters
                              │
                    ┌─────────┴──────────┐
                    │  Regression=true?  │
                    └─────────┬──────────┘
                              │ Yes
              ┌───────────────┼───────────────┐
              ▼               ▼               ▼
          Account         SecurityDeposit   (parallel)
              │
              ▼
          Contract
              │
              ▼
          Invoice
              │
              ▼
          Payment
```

---

## 📈 Test Reports

After every run, **Masterthought Cucumber Reports** are generated and stored as CircleCI artifacts:

```
target/
├── cucumber-html-report/     ← Step-by-step HTML with pass/fail status
└── cucumber-chart-report/    ← Visual charts: pass rate, duration, trend
```

Reports include:
- Per-scenario pass/fail with step details
- Embedded **failure screenshots** (one per soft assertion failure)
- Feature file–level summary with duration

---

## 🛡️ Security & Best Practices

- Session IDs supplied at runtime only — never in source control
- `application.properties` is `.gitignore`d; a `.template` file is committed instead
- `tokens/` (Google OAuth cache) is `.gitignore`d
- No hardcoded URLs, org names, or usernames anywhere in the codebase
- All CI secrets injected as CircleCI environment variables or pipeline parameters

---

## 📬 Contact

**Akshay Thorat** — [GitHub](https://github.com/Akshay151093) · [LinkedIn](https://linkedin.com/in/akshaythoratqa)  
**Email:** akshaythorat.qa@gmail.com

---

<div align="center">
  <sub>Built with ☕ Java, 🥒 Cucumber, and 🔵 Selenium</sub>
</div>