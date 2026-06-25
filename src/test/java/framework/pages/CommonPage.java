package framework.pages;

/*
 * CommonPage — XPath constants for elements that appear across all
 * Salesforce Lightning pages (navigation, app launcher, toasts, global search).
 * Convention:
 *   - Simple locators are plain Strings.
 *   - Parameterized locators end in "Format" and use MessageFormat.format() at call site.
 *   - All locators use single-quoted inner braces so MessageFormat does not consume them.
 */

public final class CommonPage {

    private CommonPage() {}

    /* Waffle icon that opens the App Launcher. */
    public static final String appLauncher =
            "//span[text()='App Launcher']";

    /* Search box inside the App Launcher modal. */
    public static final String appLauncherSearchXpath =
            "//one-app-launcher-search-bar//input";

    /* App tile link in App Launcher by app name. {0} = app name */
    public static final String appLauncherAppXpathFormat =
            "//one-app-launcher-menu-item//b[text()=''{0}'']";

    /* Top-level nav tab by label. {0} = tab label */
    public static final String navBarRootTabXpathFormat =
            "//one-app-nav-bar-item-root//span[text()=''{0}'']";

    /* 'More' overflow menu in the nav bar. */
    public static final String navBarMoreXpath =
            "//one-app-nav-bar-menu-button//span[text()='More']";

    /* Item inside the 'More' overflow menu. {0} = tab label */
    public static final String navBarMenuTabXpathFormat =
            "//one-app-nav-bar-menu-item//span[text()=''{0}'']";

    /* Magnifier button in the global header. */
    public static final String searchButtonXpathFormat =
            "//div[contains(@class,'slds-global-header__item_search')]//button";

    /* Search input field inside the global search. */
    public static final String searchInputXpathFormat =
            "//lightning-input[contains(@class,'Input')]//div/input[@type='search']";

    /* 'Show more searchable objects' toggle in global search scope. */
    public static final String showMoreSearchableObjectsXpath =
            "//button[@title='Show more searchable objects']";

    /* Object scope filter in global search. {0} = object label (e.g. 'Accounts') */
    public static final String moreSearchableObjectXpath =
            "//li[@class=''slds-nav-vertical__item forceSearchScopeItem'']//a[@title=''{0}'']";

    /* Row in global search results by record name. {0} = object, {1} = record name */
    public static final String linkSearchXpathFormat =
            "//div//a[contains(text(),''{0}'')]//ancestor::div[contains(@class,''slds-page-header'')]" +
                    "/following-sibling::div//tbody//th//a[text()=''{1}'']";

    /* Generic table record link by text. {0} = record name */
    public static final String objectLinkSearchXpathFormat =
            "//table//a[text()=''{0}'']";

    /* Success toast message text. */
    public static final String successToastXpath =
            "//div[contains(@class,'slds-notify--toast')]//span[@class='toastMessage']";

    /* Error toast message text (custom trigger). */
    public static final String customErrorMessageTextXpath =
            "//div[text()='Error']/parent::div//span[contains(@class,'toastMessage')]";

    /* Standard error message text on a page. */
    public static final String errorMessageTextXpath =
            "//div[contains(@class,'errorsList')]//li";

    /* Read-only field value by field label. {0} = field label */
    public static final String fieldValueXpathFormat =
            "//span[text()=''{0}'']//ancestor::div[contains(@class,''slds-form-element_readonly'')]" +
                    "//span//slot//lightning-formatted-text";

    /* Hyperlink field value by field label. {0} = field label */
    public static final String linkValueXpathFormat =
            "//span[text()=''{0}'']//parent::div//following-sibling::div//a/span/slot/span/slot/span";

    /* Details tab on a record page layout. */
    public static final String detailsTabXpathFormat =
            "//lightning-tab-bar//a[@data-label='Details']";

    /* Any record recently added to a related list (first row). {0} = partial record name */
    public static final String newAddedRowXpathFormat =
            "//a[contains(@title,''{0}'')]";

    /* Lightning action button by label. {0} = button label */
    public static final String lightningButtonXpathFormat =
            "//lightning-button/button[text()=''{0}'']";

    /* Button inside a modal footer by label. {0} = button label */
    public static final String modalFooterButtonXpathFormat =
            "//div[contains(@class,''modal-footer'')]/button/span[text()=''{0}'']";

    /* Radio button option by label text. {0} = label */
    public static final String radioButtonXpathFormat =
            "//span[text()=''{0}'']//parent::span//preceding-sibling::input[@type='radio']";

    /* List view selector dropdown arrow. */
    public static final String listViewArrowXpath =
            "//button[contains(@title,'Select a List View:')]";

    /* List view option by name. {0} = list view name */
    public static final String listViewOptionsXpathFormat =
            "//ul//li[contains(@class,''slds-dropdown__item'')]//span[text()=''{0}'']/parent::a";

    /* 'New' button in an object list view. */
    public static final String listViewNewButtonXpath =
            "//div[contains(@class,'list-builder-header')]//a[@title='New']";
}
