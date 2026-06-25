package framework.pages;

public final class StandardPage {

    private StandardPage() {}

    /* Related list section header link by name. {0} = related list name */
    public static final String relatedListXpathFormat =
            "//div[contains(@class,''active'')]//span[text()=''{0}'']//ancestor::article//a";

    /* 'Show All' expand link on a collapsed related list. */
    public static final String relatedListShowAllXpath =
            "//div[contains(@class,'active')]//a[contains(text(),'Show All')]";

    /* First record link in the active related list. */
    public static final String listViewRecordXpath =
            "//div[contains(@class,'active')]//table//tbody/tr/th//a";

    /* Record in any list/related list by first-column text. {0} = text */
    public static final String firstColRecordXpathFormat =
            "//div[contains(@class,''active'')]//table/tbody/tr/td//*[contains(text(),''{0}'') or contains(@title,''{0}'')]";

    /* Standard record action button by title attribute. {0} = title */
    public static final String stdButtonTitleXpathFormat =
            "//div[contains(@class,''active'')]//a[@title=''{0}'']";

    /* Standard record action button by visible text. {0} = label */
    public static final String stdButtonTextXpathFormat =
            "//div[contains(@class,''active'')]//button[text()=''{0}'']";

    /* Lightning button on the record header. {0} = label */
    public static final String lightningHeaderButtonXpathFormat =
            "//lightning-button/button[text()=''{0}'']";

    /* Button inside a modal footer. {0} = label */
    public static final String modalFooterButtonXpathFormat =
            "//div[contains(@class,''modal-footer'')]/button/span[text()=''{0}'']";

    /* Text input inside a form group by field label. {0} = field label */
    public static final String formInputLabelXpathFormat =
            "//label[text()=''{0}'']//parent::div/div/input";

    /* Picklist dropdown trigger by field label. {0} = field label */
    public static final String formDropdownXpathFormat =
            "//lightning-picklist//label[text()=''{0}'']//parent::span" +
                    "//following-sibling::div//div/button[contains(@aria-controls,''dropdown'')]";

    /* Picklist option item by field label and option value. {0} = label, {1} = value */
    public static final String dropdownSelectionXpathFormat =
            "//lightning-picklist//label[text()=''{0}'']//parent::span//following-sibling::div" +
                    "//lightning-base-combobox-item//span/span[@title=''{1}'']";

    /* Lookup input field by field label. {0} = field label */
    public static final String formLookupXpathFormat =
            "//lightning-lookup//label[text()=''{0}'']/../div//input";

    /* 'Show more results' link inside a lookup dropdown. {0} = field label */
    public static final String formLookupShowAllXpathFormat =
            "//lightning-lookup//label[text()=''{0}'']//parent::lightning-grouped-combobox//span[contains(@title,''Show more results for'')]";

    /* Clear icon for a populated lookup field. {0} = field label */
    public static final String formLookupClearSelectionXpathFormat =
            "//lightning-lookup//label[text()=''{0}'']//parent::lightning-grouped-combobox" +
                    "//button[contains(@title,''Remove selected option'')]";

    /* First result row in a lookup dropdown. {0} = partial record name */
    public static final String formLookupTableFirstRowXpathFormat =
            "//tbody/tr/td/a[contains(@title,''{0}'')]";

    /* Cell in a Salesforce related list table. {0} = row index, {1} = column index */
    public static final String rlTableCellXpathFormat =
            "//div[contains(@class,'active')]//table[contains(@class,'slds-table')]/tbody/tr[{0}]/td[{1}]";
}
