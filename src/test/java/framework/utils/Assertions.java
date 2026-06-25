package framework.utils;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import framework.setup.assertions.SoftAssertContext;

import static org.assertj.core.api.Assertions.assertThat;

public final class Assertions {

    private static final Logger log = LoggerFactory.getLogger(Assertions.class);

    private static final String VERIFY_EQUALS = "Equals";
    private static final String VERIFY_NOT_EQUAL = "NotEqual";

    private void recordSoftFailure(AssertionError error) {
        Objects.requireNonNull(error, "error");
        String finalMessage = error.getMessage();
        log.error("Assertion | FAIL | {}", finalMessage);
        SoftAssertContext.addFailure(finalMessage);
    }

    public String normalizeValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String cleaned = value.trim()
                .replace("[", "")
                .replace("]", "")
                .replace("%", "")
                .replace("USD", "")
                .replace("$", "")
                .replace(",", "")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("\"", "")
                .trim();
        cleaned = Arrays.stream(cleaned.split("\n"))
                .map(String::trim)
                .collect(Collectors.joining("\n"));
        cleaned = cleaned.replaceAll("\\s+", " ").trim();

        try {
            BigDecimal bd = new BigDecimal(cleaned);
            return bd.stripTrailingZeros().toPlainString();
        } catch (NumberFormatException e) {
            return cleaned;
        }
    }

    public void assertEqualsSoft(String testDataLabel, String fieldLabel, String expected, String actual) {
        Objects.requireNonNull(testDataLabel);
        Objects.requireNonNull(fieldLabel);
        String exp = normalizeValue(expected);
        String act = normalizeValue(actual);
        String message = "Test Data: " + testDataLabel + " | Field: " + fieldLabel + " | Expected: " + exp + " | Actual: " + act;

        try {
            assertThat(act).withFailMessage(message).isEqualTo(exp);
            log.info("Assertion | PASS | {}", message);
        } catch (AssertionError e) {
            recordSoftFailure(e);
        }
    }

    public void assertEqualsSoft(String fieldLabel, String expected, String actual) {
        Objects.requireNonNull(fieldLabel);
        String exp = normalizeValue(expected);
        String act = normalizeValue(actual);
        String message = "Field: " + fieldLabel + " | Expected: " + exp + " | Actual: " + act;
        try {
            assertThat(act).withFailMessage(message).isEqualTo(exp);
            log.info("Assertion | PASS | {}", message);
        } catch (AssertionError e) {
            recordSoftFailure(e);
        }
    }

    public void assertTableEqualsSoft(String label, List<List<String>> expected, List<List<String>> actual) {
        Objects.requireNonNull(label);
        int before = SoftAssertContext.getErrors().size();
        if (expected == null || actual == null) {
            recordSoftFailure(new AssertionError("One of the tables is null"));
            return;
        }
        if (expected.size() != actual.size()) {
            recordSoftFailure(
                    new AssertionError("Row count mismatch | expected=" + expected.size() + " actual=" + actual.size()));
        }
        int rowCount = Math.min(expected.size(), actual.size());
        for (int i = 0; i < rowCount; i++) {
            List<String> expRow = expected.get(i);
            List<String> actRow = actual.get(i);
            if (expRow.size() != actRow.size()) {
                recordSoftFailure(new AssertionError(String.format(
                                "Column mismatch at row=%d | expected=%d actual=%d",
                                i, expRow.size(), actRow.size()
                        )));
            }
            int colCount = Math.min(expRow.size(), actRow.size());
            for (int j = 0; j < colCount; j++) {
                String exp = normalizeValue(expRow.get(j));
                String act = normalizeValue(actRow.get(j));
                if ("SKIP".equalsIgnoreCase(exp)) {
                    continue;
                }
                String message = "Test Data: " + label + " | Row: " + i + " | Col: " + j + " | Expected: " + exp + " | Actual: " + act;
                try {
                    assertThat(act).withFailMessage(message).isEqualTo(exp);
                } catch (AssertionError e) {
                    recordSoftFailure(e);
                }
            }
        }
        if (SoftAssertContext.getErrors().size() == before) {
            log.info("Assertion | PASS (Table) | {}", label);
        }
    }

    public void assertListEqualsSoft(String testDataLabel, List<String> expected, List<String> actual) {
        String message = "";
        try {
            if (expected == null || actual == null) {
                throw new AssertionError("One of the lists is null");
            }
            if (expected.size() != actual.size()) {
                throw new AssertionError("Count mismatch | expected=" + expected.size() + " actual=" + actual.size());
            }
            for (int i = 0; i < expected.size(); i++) {
                message = "Test Data: " + testDataLabel + " | Index: " + i + " | Expected: " + expected.get(i) + " | Actual: " + actual.get(i);
                String act = actual.get(i);
                String exp = expected.get(i);
                assertThat(act).withFailMessage(message).isEqualTo(exp);
                log.info("Assertion | PASS | {}", message);
            }
        } catch (AssertionError e) {
            recordSoftFailure(e);
        }
    }

    public void assertContainsSoft(String label, String field, String expected, String actual) {
        Objects.requireNonNull(label);
        Objects.requireNonNull(field);
        String exp = normalizeValue(expected);
        String act = normalizeValue(actual);
        String message = "Test Data: " + label + " | Field: " + field + " | Expected: " + exp + " | Actual: " + act;
        try {
            assertThat(act).withFailMessage(message).contains(exp);
            log.info("Assertion | PASS (Contains) | {}", label);
        } catch (AssertionError e) {
            recordSoftFailure(e);
        }
    }

    public void assertEqualsAndNotEqualsSoft(String message, String expected, String actual, String verify) {
        Objects.requireNonNull(message);
        Objects.requireNonNull(verify);
        String exp = normalizeValue(expected);
        String act = normalizeValue(actual);
        try {
            if (VERIFY_EQUALS.equalsIgnoreCase(verify)) {
                assertThat(act).isEqualTo(exp);
            } else if (VERIFY_NOT_EQUAL.equalsIgnoreCase(verify)) {
                assertThat(act).isNotEqualTo(exp);
            } else {
                throw new AssertionError("Unsupported verify mode: " + verify);
            }
        } catch (AssertionError e) {
            recordSoftFailure(e);
        }
    }

    public void assertTrueSoft(String message, boolean condition) {
        try {
            assertThat(condition).isTrue();
        } catch (AssertionError e) {
            recordSoftFailure(e);
        }
    }

    public void assertNotNullSoft(String message, Object actual) {
        try {
            assertThat(actual).isNotNull();
        } catch (AssertionError e) {
            recordSoftFailure(e);
        }
    }
}
