package adm.amocrm.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Hyperlink;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ExcelParsService {

    public List<Map<String, String>> parseExcelOnce(MultipartFile file, List<String> columns) throws IOException {
        List<Map<String, String>> data = new ArrayList<>();
        try (InputStream is = file.getInputStream(); Workbook wb = WorkbookFactory.create(is)) {
            Sheet sheet = wb.getSheetAt(0);
            Row header = sheet.getRow(0);
            if (header == null) return data;

            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = wb.getCreationHelper().createFormulaEvaluator();

            Map<String, Integer> idx = new HashMap<>();
            for (Cell c : header) {
                String name = formatter.formatCellValue(c, evaluator);
                if (name != null) {
                    name = name.trim();
                    if (!name.isEmpty()) idx.put(name, c.getColumnIndex());
                }
            }

            for (int i = 1, last = sheet.getLastRowNum(); i <= last; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Map<String, String> map = new LinkedHashMap<>();

                for (String col : columns) {
                    Integer j = idx.get(col);
                    String val = "";
                    if (j != null) {
                        Cell cell = row.getCell(j);
                        if (cell != null) {
                            val = formatter.formatCellValue(cell, evaluator);
                            if (val != null) val = val.trim();

                            // Если это flow-ссылка — добавим отдельным ключом
                            String flowUrl = extractFlowUrl(cell);
                            if (flowUrl != null && !map.containsKey("Ссылка на Flow")) {
                                map.put("Ссылка на Flow", flowUrl);
                            }
                        }
                    }
                    map.put(col, val == null ? "" : val);
                }

                data.add(map);
            }
        }
        return data;
    }

// --- helpers ---

    // Вернёт URL, если в ячейке ссылка на flow.tgu-dpo.ru (любой поддомен/протокол)
    private static String extractFlowUrl(Cell cell) {
        String url = extractAnyUrl(cell);
        if (url == null) return null;
        return url.toLowerCase().contains("flow.tgu-dpo.ru") ? url : null;
    }

    // Универсально достаём URL: прикреплённая гиперссылка, формула HYPERLINK(...),
// либо текст вида "=HYPERLINK("...","...")"
    private static String extractAnyUrl(Cell cell) {
        // а) прикреплённый Hyperlink
        Hyperlink h = cell.getHyperlink();
        if (h != null && h.getAddress() != null && !h.getAddress().isEmpty()) {
            return h.getAddress();
        }

        // б) формула HYPERLINK(...)
        if (cell.getCellType() == CellType.FORMULA) {
            String f = cell.getCellFormula();
            Matcher m = HYPERLINK_RE.matcher(f);
            if (m.find()) return m.group(1);
        }

        // в) текстовая строка, начинающаяся с =HYPERLINK(...)
        if (cell.getCellType() == CellType.STRING) {
            String s = cell.getStringCellValue();
            if (s != null) {
                Matcher m = HYPERLINK_RE.matcher(s);
                if (m.find()) return m.group(1);
            }
        }
        return null;
    }

    // Кавычки обязательны, разделитель аргументов любой ("," или ";"), '=' может быть
    private static final Pattern HYPERLINK_RE =
            Pattern.compile("(?is)^\\s*=?\\s*HYPERLINK\\s*\\(\\s*\"([^\"]+)\"");

    public List<String> loadWorkbookAndExtractHeaders(MultipartFile file) throws IOException {
        try (Workbook wb = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            Row header = sheet.getRow(0);

            List<String> cols = new ArrayList<>();
            for (Cell c : header) {
                cols.add(c.getStringCellValue());
            }
            return cols;
        }
    }
}