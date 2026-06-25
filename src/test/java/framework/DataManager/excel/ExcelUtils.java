package framework.DataManager.excel;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.LinkedHashMap;
import java.util.Locale;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ExcelUtils {

    private static XSSFSheet ExcelWSheet;
    private static XSSFWorkbook ExcelWBook;
    private static String currentFilePath;

    public static void setExcelFile(String path, String sheetName) throws Exception {
        if (ExcelWBook != null && path.equals(currentFilePath)) {
            setSheet(sheetName);
            return;
        }
        closeWorkbook();
        try (FileInputStream excelFile = new FileInputStream(path)) {
            ExcelWBook = new XSSFWorkbook(excelFile);
            ExcelWSheet = ExcelWBook.getSheet(sheetName);
            if (ExcelWSheet == null) {
                throw new RuntimeException("Sheet not found: " + sheetName);
            }
            ExcelWBook.setForceFormulaRecalculation(true);
            currentFilePath = path;
        }
    }

    public static void setSheet(String sheetName) {
        ExcelWSheet = ExcelWBook.getSheet(sheetName);
        if (ExcelWSheet == null) {
            throw new RuntimeException("Sheet not found: " + sheetName);
        }
    }

    public static void findReplaceWithKey(String key, String value, String path, boolean isNextRow, boolean isNextColumn) {
        for (Row row : ExcelWSheet) {
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING) {
                    if (key.equals(cell.getStringCellValue())) {
                        int rowIndex = isNextRow ? row.getRowNum() + 1 : row.getRowNum();
                        int columnIndex = isNextColumn ? cell.getColumnIndex() + 1 : cell.getColumnIndex();
                        setCellData(value, rowIndex, columnIndex, path);
                    }
                }
            }
        }
    }

    public static String getValueByKeyFromFirstRow(String key, String filePath, String sheetName) throws Exception {
        if (key == null) {
            return null;
        }
        setExcelFile(filePath, sheetName);
        Row headerRow = ExcelWSheet.getRow(0);
        if (headerRow == null) {
            return null;
        }
        DataFormatter formatter = new DataFormatter();
        String trimmedKey = key.trim();
        for (Cell cell : headerRow) {
            String header = formatter.formatCellValue(cell).trim();
            if (trimmedKey.equals(header)) {
                int col = cell.getColumnIndex();
                return getCellData(1, col, true);
            }
        }
        return null;
    }

    public static Integer getRowNumber(String key, int col) {
        DataFormatter formatter = new DataFormatter();
        for (Row row : ExcelWSheet) {
            Cell cell = row.getCell(col);
            String text = formatter.formatCellValue(cell);
            if (key.equals(text)) {
                return row.getRowNum();
            }
        }
        return -1;
    }

    public static LinkedHashMap<String, String> getLWTestData(String db, boolean isMmDdYyyy) {
        int rowNumber = getRowNumber(db, 0);
        if (rowNumber == -1) {
            return null;
        }
        LinkedHashMap<String, String> map = new LinkedHashMap<>();
        int col = 2;
        int maxColumns = 50;
        while (col < maxColumns) {
            String label = getCellData(rowNumber, col, isMmDdYyyy);
            if (label == null || label.isEmpty()) {
                break;
            }
            String value = getCellData(rowNumber + 1, col, isMmDdYyyy);
            map.put(label, value);
            col++;
        }
        return map;
    }

    public static String getCellData(int rowNum, int colNum, boolean isMmDdYyyy) {
        try {
            Row row = ExcelWSheet.getRow(rowNum);
            if (row == null) {
                return "";
            }
            Cell cell = row.getCell(colNum);
            if (cell == null) {
                return "";
            }
            return getCellData(cell, isMmDdYyyy);
        } catch (Exception e) {
            throw new RuntimeException("Error reading cell data", e);
        }
    }

    private static String getCellData(Cell cell, boolean isMmDdYyyy) {
        switch (cell.getCellType()) {
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    SimpleDateFormat dateFormat = new SimpleDateFormat(isMmDdYyyy ? "MM/dd/yyyy" : "M/d/yyyy");
                    return dateFormat.format(cell.getDateCellValue());
                } else {
                    DataFormatter formatter = new DataFormatter(Locale.US);
                    return formatter.formatCellValue(cell);
                }
            case STRING:
                return cell.getStringCellValue();
            case FORMULA:
                FormulaEvaluator evaluator = ExcelWBook.getCreationHelper().createFormulaEvaluator();
                return getCellData(evaluator.evaluateInCell(cell), isMmDdYyyy);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return "";
        }
    }

    public static void setCellData(String result, int rowNum, int colNum, String path) {
        try {
            Row row = ExcelWSheet.getRow(rowNum);
            if (row == null) {
                row = ExcelWSheet.createRow(rowNum);
            }
            Cell cell = row.getCell(colNum);
            if (cell == null) {
                cell = row.createCell(colNum);
            }
            cell.setCellValue(result);
            try (FileOutputStream fileOut = new FileOutputStream(path)) {
                ExcelWBook.write(fileOut);
            }
        } catch (Exception e) {
            throw new RuntimeException("Error writing Excel data", e);
        }
    }

    public static void closeWorkbook() {
        try {
            if (ExcelWBook != null) {
                ExcelWBook.close();
                ExcelWBook = null;
                ExcelWSheet = null;
                currentFilePath = null;
            }
        } catch (IOException e) {
            throw new RuntimeException("Error closing workbook", e);
        }
    }

    public static int getNonEmptyColumnCount(int rowNum) {
        Row row = ExcelWSheet.getRow(rowNum);
        if (row == null) {
            return 0;
        }
        int count = 0;
        for (Cell cell : row) {
            if (cell.getCellType() != CellType.BLANK) {
                count++;
            }
            else{
                break;
            }
        }
        return count;
    }
}
