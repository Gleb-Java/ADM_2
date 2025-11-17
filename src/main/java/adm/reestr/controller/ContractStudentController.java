package adm.reestr.controller;

import adm.reestr.Util.JsonViewModelAdapter;
import adm.reestr.Util.PersonLineParser;
import adm.reestr.dto.PageDto;
import adm.reestr.model.DocumentFile;
import adm.reestr.model.DocumentSubmission;
import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.model.ContractStudent;
import adm.reestr.model.View;
import adm.reestr.services.ContractStudentService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Year;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.springframework.data.domain.Sort.Order.asc;
import static org.springframework.data.domain.Sort.Order.desc;

@RestController
@RequestMapping("/reestr")
@RequiredArgsConstructor
public class ContractStudentController {

    private final ContractStudentService contractStudentService;
    private final JsonViewModelAdapter jsonViewModelAdapter;
    private final PersonLineParser personLineParser;
    private static final Logger log = LoggerFactory.getLogger(ContractStudentController.class);


    @PostMapping("/contractStudent/updateInfo")
    public void updateContractStudentInfo(int contactID, UUID studentID, ContractStudent contractStudent) {
        contractStudentService.updateContractStudentInfo(contactID,studentID,contractStudent);
    }

    @PostMapping("/contractStudent/updateDocuments")
    public void updateContractStudentDocuments(int contactID,UUID studentID, ContractStudent contractStudent) {
        contractStudentService.updateContractStudentDocuments(contactID,studentID,contractStudent);
    }

    @PostMapping("/getByContractIdAndStudentId")
    public ResponseEntity<ContractStudent> getByContractIdAndStudentId(@RequestBody Map<String, Object> request) {
        int contractId = (int) request.get("contractId");
        UUID studentId = UUID.fromString((String) request.get("studentId"));

        ContractStudent result = contractStudentService.findByContract_IdAndStudent_Id(contractId, studentId);

        if (result != null) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/contractStudent/updateContactStudent")
    public void updateContractStudent(@RequestParam("contractId") int contactID,
                                      @RequestParam("studentId") UUID studentID,
                                      @RequestBody ContractStudent contractStudent) {

        System.out.println(contractStudent);
        System.out.println(contractStudent + " " + studentID + " " + contactID);

        ContractStudent contractStudentToUpdate =
                contractStudentService.findByContract_IdAndStudent_Id(contactID, studentID);

        contractStudentToUpdate.setStudentFirstName(contractStudent.getStudentFirstName());
        contractStudentToUpdate.setStudentLastName(contractStudent.getStudentLastName());
        contractStudentToUpdate.setStudentPatronymic(contractStudent.getStudentPatronymic());
        contractStudentToUpdate.setStudentAddress(contractStudent.getStudentAddress());
        contractStudentToUpdate.setStudentEducationLevel(contractStudent.getStudentEducationLevel());
        contractStudentToUpdate.setStudentPosition(contractStudent.getStudentPosition());
        contractStudentToUpdate.setStudentOrganizationName(contractStudent.getStudentOrganizationName());
        contractStudentToUpdate.setLogin(contractStudent.getLogin());
        contractStudentToUpdate.setLink(contractStudent.getLink());
        contractStudentToUpdate.setPass(contractStudent.getPass());
        contractStudentToUpdate.setEmail(contractStudent.getEmail());
        contractStudentToUpdate.setPhone(contractStudent.getPhone());
        contractStudentToUpdate.setFinalGradeDate(contractStudent.getFinalGradeDate());
        contractStudentToUpdate.setFinalGrade(contractStudent.getFinalGrade());
        contractStudentToUpdate.setDocumentsApproved(contractStudent.getDocumentsApproved());

        // === ВАЖНО: корректно связать submission и files перед сохранением ===
        

        contractStudentService.save(contractStudentToUpdate);
    }

    @JsonView(View.ContractStudentView.class)
    @GetMapping("/contractStudent/getContractStudent")
    public ContractStudent getContractStudent(@RequestParam("contractId") int contractID,
                                              @RequestParam("studentId") UUID studentID) {
        return contractStudentService.findByContract_IdAndStudent_Id(contractID,studentID);
    }

    @JsonView({View.ContractStudentView.class})
    @GetMapping("/contractStudent/getAll")
    public PageDto<ContractStudent> getAllContractStudent(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String requests
    ) throws Exception {
        long start = System.nanoTime();
        try {
            var params = personLineParser.parseWithDadata(requests,"a57dd89f726e98fb3775b3b5c70dbf0c7f585512",null);
            var p = contractStudentService.findAllOrderBy(
                    PageRequest.of(page, size, Sort.by(
                            Sort.Order.desc("contract.number"),
                            Sort.Order.desc("contract.type"),
                            Sort.Order.asc("studentLastName"))),
                    year, params);

            return new PageDto<>(p.getContent(), p.getNumber(), p.getSize(),
                    p.getTotalElements(), p.getTotalPages(), p.isFirst(), p.isLast());
        } finally {
            long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            log.info("GET /contractStudent/getAll took {} ms (page={}, size={}, year={})", ms, page, size, year);
        }
    }

    @JsonView({View.ContractStudentView.class})
    @GetMapping("/filterDocumentPreparationForPrinting")
    public PageDto<ContractStudent> getAllContractStudent(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String requests,
            @RequestParam(required = false) Boolean docsOk,
            @RequestParam(required = false) Boolean origOk,
            @RequestParam(required = false) Boolean paidOk) throws Exception {
        LinkedHashMap<String,String> params = personLineParser.parseWithDadata(requests,"a57dd89f726e98fb3775b3b5c70dbf0c7f585512",null);
        var p = contractStudentService.filterDocumentPreparationForPrinting(
                PageRequest.of(page, size, Sort.by(
                        desc("contract.number"),
                        desc("contract.type"))),
                params, docsOk, origOk, paidOk);
        return new PageDto<>(
                p.getContent(), p.getNumber(), p.getSize(),
                p.getTotalElements(), p.getTotalPages(),
                p.isFirst(), p.isLast()
        );
    }
}