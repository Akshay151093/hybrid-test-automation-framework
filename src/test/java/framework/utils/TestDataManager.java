package framework.utils;

import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import framework.DataManager.excel.ExcelUtils;
import framework.DataManager.reader.PropertyFileReader;

import static framework.DataManager.excel.ExcelUtils.getRowNumber;

public class TestDataManager {

    private static final Logger log = LoggerFactory.getLogger(TestDataManager.class);
    private static final int LABEL_ROW_SEARCH_START_COLUMN_INDEX = 0;
    private static final int TABLE_DATA_START_COLUMN_INDEX = 3;
    private static final int TEST_DATA_TABLE_ROW_LOOP_SUBTRAHEND = 1;
    private static final int ROW_COUNT_BY_LABEL_RETURN_SUBTRAHEND = 1;
    private final PropertyFileReader propertyReader;
    private Object runId;
    private String lastLoadedDataKey;

    public TestDataManager() {
        try {
            this.propertyReader = new PropertyFileReader();
        } catch (FileNotFoundException e) {
            throw new IllegalStateException("Could not initialize PropertyFileReader", e);
        }
    }

    public void setRunId(Object runId) {
        this.runId = runId;
    }

    private String getPath(String file) {
        Objects.requireNonNull(file, "file");
        return propertyReader.getTestDataPath() + file + ".xlsx";
    }

    private static String fileNameFromPath(String path) {
        int i = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return i >= 0 ? path.substring(i + 1) : path;
    }

    private void loadExcel(String path, String sheet) {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(sheet, "sheet");
        String dataKey = path + "|" + sheet;
        try {
            ExcelUtils.setExcelFile(path, sheet);
            log.debug("loadExcel | SUCCESS | dataset open | path={} | sheet={}", path, sheet);
            if (!dataKey.equals(lastLoadedDataKey)) {
                log.debug("loadExcel | LOADED | dataset={} | sheet={}", fileNameFromPath(path), sheet);
                lastLoadedDataKey = dataKey;
            }
        } catch (Exception e) {
            lastLoadedDataKey = null;
            log.debug("loadExcel | FAIL | dataset open | path={} | sheet={}", path, sheet);
            throw new IllegalStateException(
                    "Could not load test data workbook: " + path + " sheet=" + sheet, e);
        }
    }

    private void validateNotEmpty(Map<?, ?> data, String message) {
        if (data == null) {
            log.debug("validateNotEmpty | FAIL | {}", message);
            throw new IllegalStateException(message);
        }
        if (data.isEmpty()) {
            log.debug("validateNotEmpty | FAIL | {}", message);
            throw new IllegalStateException(message);
        }
        log.debug("validateNotEmpty | SUCCESS | data validated");
    }

    public String replaceRunId(String text) {
        if (text == null || !text.contains("RUNID")) {
            return text;
        }
        return text.replace("RUNID", Objects.requireNonNull(runId, "runId").toString());
    }

    public String toNbspLabel(String text) {
        if (text == null || !text.contains(" ")) {
            return text;
        }
        return text.replace(' ', '\u00A0');
    }

    public LinkedHashMap<String, String> getTestData(String testDataLabel, String file, String sheet) {
        Objects.requireNonNull(testDataLabel, "testDataLabel");
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sheet, "sheet");
        testDataLabel = testDataLabel.trim();
        String path = getPath(file);
        loadExcel(path, sheet);
        LinkedHashMap<String, String> data;
        try {
            data = ExcelUtils.getLWTestData(testDataLabel, false);
        } catch (Exception e) {
            log.info("getTestData | FAIL | label read | label={}", testDataLabel);
            throw new IllegalStateException("Failed to read test data for label=" + testDataLabel, e);
        }
        validateNotEmpty(data, "No test data found for label: " + testDataLabel);
        log.info("getTestData | SUCCESS | label read | label={} | entryCount={}", testDataLabel, data.size());
        return data;
    }

    public LinkedHashMap<String, String> getSortedTestData(String testDataLabel, String file, String sheet) {
        LinkedHashMap<String, String> testData = getTestData(testDataLabel, file, sheet);
        LinkedHashMap<String, String> sorted = new LinkedHashMap<>();
        testData.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> sorted.put(e.getKey(), e.getValue()));
        return sorted;
    }

    public List<List<String>> getTestDataTable(String testDataLabel, String file, String sheet) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sheet, "sheet");
        List<List<String>> table = new ArrayList<>();
        int rowNumber = testDataLabel.isBlank() ? 0 : getRowIndexByLabel(testDataLabel, file, sheet);
        int colCount = getColumnCountByLabel(testDataLabel, file, sheet);
        int rowCount = getRowCountUntilEmptyRow(rowNumber, colCount);
        for (int i = 0; i < rowCount - TEST_DATA_TABLE_ROW_LOOP_SUBTRAHEND; i++) {
            List<String> row = new ArrayList<>();
            for (int j = TABLE_DATA_START_COLUMN_INDEX; j <= colCount; j++) {
                String cell = ExcelUtils.getCellData(rowNumber + 1, j - 1, false);
                row.add(cell != null ? cell : "");
            }
            table.add(row);
            rowNumber++;
        }
        log.info("getTestDataTable | SUCCESS | label read | label={} | rowCount={}", testDataLabel, table.size());
        return table;
    }

    public List<String> getValuesInListForm(LinkedHashMap<String, String> testData) {
        Objects.requireNonNull(testData, "testData");
        List<String> list = new ArrayList<>(testData.values());
        Collections.sort(list);
        return list;
    }

    public List<String> getValuesInSortedListForm(String testDataLabel, String file, String sheet) {
        LinkedHashMap<String, String> testData = getTestData(testDataLabel, file, sheet);
        return getValuesInListForm(testData);
    }

    public String getKeyBeforeDelimiter(String key) {
        Objects.requireNonNull(key, "key");
        if (key.contains("::")) {
            String[] parts = key.split("::");
            return parts[0].trim();
        }
        return key.trim();
    }

    public String getKeyAfterDelimiter(String key) {
        Objects.requireNonNull(key, "key");
        if (key.contains("::")) {
            String[] parts = key.split("::");
            return parts[1].trim();
        }
        return "1";
    }

    public String getValueByKey(String key, String file, String sheet) {
        String trimmed = Objects.requireNonNull(key, "key").trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sheet, "sheet");
        String path = getPath(file);
        loadExcel(path, sheet);
        try {
            String value = ExcelUtils.getValueByKeyFromFirstRow(trimmed, path, sheet);
            if (value == null) {
                log.info("getValueByKey | FAIL | key={} not found", trimmed);
                throw new IllegalStateException("No column found for key: " + trimmed);
            }
            log.info("getValueByKey | SUCCESS | key={} | gotValue={}", trimmed, value);
            return value;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.info("getValueByKey | FAIL | invalid format | key={}", trimmed);
            throw new IllegalStateException("Error reading value for key: " + trimmed, e);
        }
    }

    public void updateValueByKey(String key, String value, boolean isNextRow, boolean isNextColumn,
            String file, String sheet) {
        Objects.requireNonNull(key, "label");
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sheet, "sheet");
        String path = getPath(file);
        loadExcel(path, sheet);
        try {
            ExcelUtils.findReplaceWithKey(key, value, path, isNextRow, isNextColumn);
            log.info("updateValueByKey | SUCCESS | update | label={} | value={}", key, value);
        } catch (Exception e) {
            log.info("updateValueByKey | FAIL | update | label={}", key);
            throw new IllegalStateException("Could not update value for label=" + key, e);
        }
    }

    public int getRowIndexByLabel(String testDataLabel, String file, String sheet) {
        Objects.requireNonNull(testDataLabel, "testDataLabel");
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sheet, "sheet");
        String path = getPath(file);
        loadExcel(path, sheet);
        return getRowNumber(testDataLabel, LABEL_ROW_SEARCH_START_COLUMN_INDEX);
    }

    public int getColumnCountByLabel(String testDataLabel, String file, String sheet) {
        int rowNumber = getRowIndexByLabel(testDataLabel, file, sheet);
        if (rowNumber < 0) {
            log.debug("getColumnCountByLabel | FAIL | key=label | not found | label={}", testDataLabel);
            throw new IllegalArgumentException("Test data label not found: " + testDataLabel);
        }
        int columnCount = ExcelUtils.getNonEmptyColumnCount(rowNumber);
        log.debug("getColumnCountByLabel | SUCCESS | key=label | label={} | gotColumnCount={}", testDataLabel,
                columnCount);
        return columnCount;
    }

    public int getRowCountByLabel(String testDataLabel, String file, String sheet) {
        int rowIndex = getRowIndexByLabel(testDataLabel, file, sheet);
        int colCount = getColumnCountByLabel(testDataLabel, file, sheet);
        int validRowCount = 0;
        while (true) {
            boolean isEmptyRow = true;
            for (int col = TABLE_DATA_START_COLUMN_INDEX; col < colCount; col++) {
                String cell = ExcelUtils.getCellData(rowIndex, col, false);
                if (cell != null && !cell.trim().isEmpty()) {
                    isEmptyRow = false;
                    break;
                }
            }
            if (isEmptyRow) {
                break;
            }
            validRowCount++;
            rowIndex++;
        }
        int result = validRowCount - ROW_COUNT_BY_LABEL_RETURN_SUBTRAHEND;
        log.debug("getRowCountByLabel | SUCCESS | key=label | label={} | gotRowCount={}", testDataLabel, result);
        return result;
    }

    private int getRowCountUntilEmptyRow(int startRow, int colCount) {
        int rowIndex = startRow;
        int validRowCount = 0;
        while (true) {
            boolean isEmptyRow = true;
            for (int col = TABLE_DATA_START_COLUMN_INDEX; col < colCount; col++) {
                String cell = ExcelUtils.getCellData(rowIndex, col, false);
                if (cell != null && !cell.trim().isEmpty()) {
                    isEmptyRow = false;
                    break;
                }
            }
            if (isEmptyRow) {
                break;
            }
            validRowCount++;
            rowIndex++;
        }
        return validRowCount;
    }

    public void printTable(String text, List<List<String>> table) {
        log.info("{} | rowCount={}", text, table.size());
        for (List<String> row : table) {
            log.info("{}", String.join(" | ", row));
        }
    }
}
