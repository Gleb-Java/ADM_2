package adm.reestr.services;

import adm.reestr.enums.ContactPaymentStatus;
import adm.reestr.enums.ContractType;
import adm.reestr.model.ContractStudent;
import adm.reestr.repository.ContractRepository;
import adm.reestr.model.Contract;
import adm.reestr.specifications.ContractSpecification;
import adm.reestr.specifications.ContractStudentSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractRepository contractRepository;

    public List<Contract> findAll() {
        return contractRepository.findAll();
    }

    public void save(Contract contract) {
        contractRepository.save(contract);
    }

    public void delete(Contract contract) {
        contractRepository.delete(contract);
    }

    public Contract findById(Long id) {
        return contractRepository.findById(id);
    }

    public Page<Contract> filterContactsForPrinting(Pageable pageable,
                                                    LinkedHashMap<String,String> params,
                                                    Boolean paidOk,
                                                    List<ContactPaymentStatus> paymentStatuses){
        Specification<Contract> spec = Specification.where(null);

        if (params != null) {
            for (var e : params.entrySet()) {
                String k = e.getKey();
                String v = e.getValue();
                if (v == null || v.isBlank()) continue;

                switch (k) {
                    case "lastName" -> spec = spec.and(ContractSpecification.hasLastName(v));
                    case "firstName" -> spec = spec.and(ContractSpecification.hasFirstName(v));
                    case "patronymic" -> spec = spec.and(ContractSpecification.hasPatronymic(v));
                    case "phone" -> spec = spec.and(ContractSpecification.hasPhone(v));
                    case "snils" -> spec = spec.and(ContractSpecification.hasSnils(v));
                    case "email" -> spec = spec.and(ContractSpecification.hasEmail(v));
                    case "number" -> spec = spec.and(ContractSpecification.hasContractNumber(v));
                    case "inn" -> spec = spec.and(ContractSpecification.hasInn(v)); // NEW
                    default -> { /* игнорируем незнакомые ключи */ }
                }
            }
        }
        if (Boolean.TRUE.equals(paidOk)){spec = spec.and(ContractSpecification.hasNotDebt());}

        spec = spec.and(ContractSpecification.hasPaymentStatuses(paymentStatuses));
        spec = spec.and(ContractSpecification.forPrinting());

        return contractRepository.findAll(spec,pageable);
    }

    public Page<Contract> findAllOrderBy(Pageable pageable, LinkedHashMap<String,String> params) {
        Specification<Contract> spec = Specification.where(null);

        spec = spec.and(ContractSpecification.hasContractType("UI"));

        if (params != null) {
            for (var e : params.entrySet()) {
                String k = e.getKey();
                String v = e.getValue();
                if (v == null || v.isBlank()) continue;

                switch (k) {
                    case "lastName" -> spec = spec.and(ContractSpecification.hasLastName(v));
                    case "firstName" -> spec = spec.and(ContractSpecification.hasFirstName(v));
                    case "patronymic" -> spec = spec.and(ContractSpecification.hasPatronymic(v));
                    case "phone" -> spec = spec.and(ContractSpecification.hasPhone(v));
                    case "snils" -> spec = spec.and(ContractSpecification.hasSnils(v));
                    case "email" -> spec = spec.and(ContractSpecification.hasEmail(v));
                    case "number" -> spec = spec.and(ContractSpecification.hasContractNumber(v));
                    case "inn" -> spec = spec.and(ContractSpecification.hasInn(v)); // NEW
                    default -> { /* игнорируем незнакомые ключи */ }
                }
            }
        }

        return contractRepository.findAll(spec, pageable);

    }


    public boolean existsByTypeAndNumber(ContractType type, String number){
        return contractRepository.existsByTypeAndNumber(type, number);
    }

    public Optional<Contract> findByTypeAndNumber(ContractType type, String number){
        return contractRepository.findByTypeAndNumber(type, number);
    }

    public void updateGraduationDate(Contract contract) {
        // Получаем начальную дату обучения и длительность курса (в днях)
        LocalDate startDate = contract.getStartDateOfTraining();
        int courseDurationDays = contract.getCourse().getCourseDuration();

        // Вычисляем дату окончания обучения как startDate плюс количество дней курса
        LocalDate graduationDate = startDate.plusDays(courseDurationDays);

        // Если дата окончания не выпадает на понедельник, сдвигаем на ближайший следующий понедельник
        if (graduationDate.getDayOfWeek() != DayOfWeek.MONDAY) {
            graduationDate = graduationDate.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        }

        contract.setGraduationDate(graduationDate);
    }

    public String convertDate(LocalDate localDate) {
        LocalDate firstDayOfWeek = localDate.withDayOfMonth(1);
        LocalDate firstMonday = firstDayOfWeek.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

        int mondayCount = 1;
        LocalDate currentMonday = firstMonday;
        while (currentMonday.isBefore(localDate)){
            currentMonday = currentMonday.plusWeeks(1);
            mondayCount++;
        }

        String mondayOrdinal = String.format("%02d", mondayCount);
        String month = String.format("%02d", localDate.getMonthValue());
        String year = String.format("%02d", localDate.getYear()%100);

        return mondayOrdinal + "\\" + month + "\\" + year;
    }


}
