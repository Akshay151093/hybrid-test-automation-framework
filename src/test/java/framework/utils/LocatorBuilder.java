package framework.utils;

import java.text.MessageFormat;
import java.util.Objects;

public final class LocatorBuilder {

    public LocatorBuilder() {
    }

    public String buildXpath(String xpathFormat, String value) {
        Objects.requireNonNull(xpathFormat, "xpathFormat");
        Objects.requireNonNull(value, "value");
        return MessageFormat.format(xpathFormat, value);
    }

    public String buildXpath(String xpathFormat, String first, String second) {
        Objects.requireNonNull(xpathFormat, "xpathFormat");
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        return MessageFormat.format(xpathFormat, first, second);
    }

    public String buildXpathByIndex(String xpathFormat, String first, String index) {
        Objects.requireNonNull(xpathFormat, "xpathFormat");
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(index, "index");
        return "(" + MessageFormat.format(xpathFormat, first) + ")[" + index + "]";
    }

    public String buildXpathByIndex(String xpathFormat, String first, String second, String index) {
        Objects.requireNonNull(xpathFormat, "xpathFormat");
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        Objects.requireNonNull(index, "index");
        return "(" + MessageFormat.format(xpathFormat, first, second) + ")[" + index + "]";
    }

    public String buildXpathByIndex(String xPath, String index) {
        Objects.requireNonNull(xPath, "xPath");
        Objects.requireNonNull(index, "index");
        return "(" + xPath + ")[" + index + "]";
    }
}
