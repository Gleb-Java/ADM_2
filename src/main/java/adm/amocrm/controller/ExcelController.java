package adm.amocrm.controller;


import adm.amocrm.service.ExcelParsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class ExcelController {

    private final ExcelParsService excelParsService;

    @PostMapping(path = "/api/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseBody
    public List<String> uploadExcel(@RequestParam("file") MultipartFile file) throws IOException {
        return excelParsService.loadWorkbookAndExtractHeaders(file);
    }
}
