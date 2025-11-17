package adm.reestr.controller;

import adm.reestr.model.ContractStudent;
import adm.reestr.model.Diploma;
import adm.reestr.model.View;
import adm.reestr.services.ContractStudentService;
import adm.reestr.services.DiplomaService;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/reestr/diplomas")
@RequiredArgsConstructor
public class DiplomaController {

    private final ContractStudentService contractStudentService;
    private final DiplomaService diplomaService;

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody Diploma diploma) {
        // 1) Базовая валидация запроса
        if (diploma == null
                || diploma.getContractStudent() == null
                || diploma.getContractStudent().getId() == null) {
            return problem(HttpStatus.BAD_REQUEST,
                    "Некорректный запрос",
                    "Обязателен contractStudent.id");
        }

        final Long csId = diploma.getContractStudent().getId();
        final ContractStudent cs = contractStudentService.findById(csId);
        if (cs == null) {
            return problem(HttpStatus.NOT_FOUND,
                    "Не найдено",
                    "ContractStudent id=" + csId + " не найден");
        }

        try {
            // 2) Мэппинг и сохранение
            Diploma newDiploma = new Diploma();
            newDiploma.setDiplomaSeries(diploma.getDiplomaSeries());
            newDiploma.setDiplomaNumber(diploma.getDiplomaNumber());
            newDiploma.setRegistrationNumber(diploma.getRegistrationNumber());
            newDiploma.setAppendixSeries(diploma.getAppendixSeries());
            newDiploma.setAppendixNumber(diploma.getAppendixNumber());
            newDiploma.setIssueDate(diploma.getIssueDate());
            newDiploma.setTrackNumber(diploma.getTrackNumber());
            newDiploma.setScanCopy(diploma.getScanCopy()); // большой base64, но мы его НЕ возвращаем наружу
            newDiploma.setContractStudent(cs);

            diplomaService.create(newDiploma);

            return ResponseEntity.status(HttpStatus.CREATED).build(); // 201 без тела
        }
        catch (ConstraintViolationException e) {
            // bean validation на сущности
            String details = e.getConstraintViolations()
                    .stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("Данные не прошли валидацию");
            return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Ошибка валидации", details);
        }
        catch (DataIntegrityViolationException e) {
            // нарушения ограничений БД: уникальность, FK и т.п.
            String msg = e.getMostSpecificCause() != null
                    ? e.getMostSpecificCause().getMessage()
                    : "Нарушение ограничений БД";
            return problem(HttpStatus.CONFLICT, "Конфликт данных", msg);
        }
        catch (Exception e) {
            // прочие ошибки
            return problem(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Внутренняя ошибка",
                    e.getMessage() != null ? e.getMessage() : "См. логи сервера");
        }
    }

    // Утилита для формирования ProblemDetail
    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatus(status);
        pd.setTitle(title);
        pd.setDetail(detail);
        return ResponseEntity.status(status).body(pd);
    }

    @PostMapping("/update/{id}")
    public ResponseEntity<Diploma> update(@RequestBody Diploma diploma, @PathVariable UUID id) {
        System.out.println("Updating " + diploma.getDiplomaSeries());
        Diploma diplomaToUpdate = diplomaService.findById(id);
        diplomaToUpdate.setDiplomaSeries(diploma.getDiplomaSeries());
        diplomaToUpdate.setDiplomaNumber(diploma.getDiplomaNumber());
        diplomaToUpdate.setRegistrationNumber(diploma.getRegistrationNumber());
        diplomaToUpdate.setAppendixNumber(diploma.getAppendixNumber());
        diplomaToUpdate.setAppendixSeries(diploma.getAppendixSeries());
        diplomaToUpdate.setIssueDate(diploma.getIssueDate());
        diplomaToUpdate.setTrackNumber(diploma.getTrackNumber()); // <- важно для трек-номера
        if(!(diploma.getScanCopy() == null)) {
            diplomaToUpdate.setScanCopy(diploma.getScanCopy());
        }
        diplomaService.save(diplomaToUpdate);
        return ResponseEntity.ok().build();
    }

    @JsonView(View.DiplomaView.class)
    @GetMapping("/getAll/{id}")
    public ResponseEntity<List<Diploma>> get(@PathVariable Long id) {
        List<Diploma> contractStudentDiplomas = contractStudentService.findById(id).getDiplomas();
        return ResponseEntity.ok().body(contractStudentDiplomas);
    }

}
