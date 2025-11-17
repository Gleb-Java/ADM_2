package adm.reestr.services;

import adm.reestr.repository.ContractStudentRepository;
import adm.reestr.Util.BeanPropertyUtils;
import adm.reestr.model.ContractStudent;
import adm.reestr.specifications.ContractStudentSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

import static adm.reestr.specifications.ContractStudentSpecification.*;

@Service
@RequiredArgsConstructor
public class ContractStudentService {

    private final ContractStudentRepository contractStudentRepository;
    private final StudentService studentService;

    public void updateContractStudentInfo(int contractId, UUID studentId, ContractStudent contractStudent) {
        ContractStudent existingContractStudent = contractStudentRepository.findByContract_IdAndStudent_Id(contractId, studentId);
        BeanUtils.copyProperties(contractStudent, existingContractStudent,BeanPropertyUtils.getNullPropertyNames(contractStudent));
        contractStudentRepository.save(existingContractStudent);
        studentService.updateStudent(studentId, contractStudent.getStudent());
    }

    public Page<ContractStudent> filterDocumentPreparationForPrinting(
            Pageable pageable,
            LinkedHashMap<String,String> params,
            Boolean docsOk,
            Boolean origOk,
            Boolean paidOk
    ){
        Specification<ContractStudent> spec = Specification.where(null);

        if (params != null) {
            for (var e : params.entrySet()) {
                String k = e.getKey();
                String v = e.getValue();
                if (v == null || v.isBlank()) continue;

                switch (k) {
                    case "lastName"   -> spec = spec.and(ContractStudentSpecification.hasLastName(v));
                    case "firstName"  -> spec = spec.and(ContractStudentSpecification.hasFirstName(v));
                    case "patronymic" -> spec = spec.and(ContractStudentSpecification.hasPatronymic(v));
                    case "phone"      -> spec = spec.and(ContractStudentSpecification.hasPhone(v));
                    case "snils"      -> spec = spec.and(ContractStudentSpecification.hasSnils(v));
                    case "email"      -> spec = spec.and(ContractStudentSpecification.hasEmail(v));
                    case "type"       -> spec = spec.and(ContractStudentSpecification.hasContractType(v));
                    case "number"     -> spec = spec.and(ContractStudentSpecification.hasContractNumber(v));
                    case "inn"        -> spec = spec.and(ContractStudentSpecification.hasInn(v));
                    default -> {}
                }
            }
        }

        if (Boolean.TRUE.equals(docsOk))  spec = spec.and(ContractStudentSpecification.docsApproved());
        if (Boolean.TRUE.equals(origOk))  spec = spec.and(ContractStudentSpecification.hasOriginalContract());
        if (Boolean.TRUE.equals(paidOk))  spec = spec.and(ContractStudentSpecification.debtIsZeroOrLess());
        spec = spec.and(ContractStudentSpecification.graduatedBeforeToday());
        return contractStudentRepository.findAll(spec, pageable);
    }

    public void updateContractStudentDocuments(int contractId, UUID studentId, ContractStudent contractStudent) {
        ContractStudent existingContractStudent = contractStudentRepository.findByContract_IdAndStudent_Id(contractId, studentId);


        contractStudentRepository.save(existingContractStudent);
    }

    public List<ContractStudent> getContractStudents(int contractId) {
        return contractStudentRepository.findByContract_Id(contractId);
    }

    public ContractStudent findByContract_IdAndStudent_Id(int contractId, UUID studentId) {
        return contractStudentRepository.findByContract_IdAndStudent_Id(contractId, studentId);
    }

    public ContractStudent findById(Long id) {
        return contractStudentRepository.findById(id);
    }

    public void save(ContractStudent contractStudent) {
        contractStudentRepository.save(contractStudent);
    }

    public List<ContractStudent> getContractStudentsByCustomerId(UUID studentId) {
        return contractStudentRepository.findByStudent_Id(studentId);
    }

    public Page<ContractStudent> findAllOrderBy(Pageable pageable, Integer year, LinkedHashMap<String,String> params) {

        Specification<ContractStudent> spec = Specification.where(null);

        if (params != null) {
            for (var e : params.entrySet()) {
                String k = e.getKey();
                String v = e.getValue();
                if (v == null || v.isBlank()) continue;

                switch (k) {
                    case "lastName"   -> spec = spec.and(ContractStudentSpecification.hasLastName(v));
                    case "firstName"  -> spec = spec.and(ContractStudentSpecification.hasFirstName(v));
                    case "patronymic" -> spec = spec.and(ContractStudentSpecification.hasPatronymic(v));
                    case "phone"      -> spec = spec.and(ContractStudentSpecification.hasPhone(v));
                    case "snils"      -> spec = spec.and(ContractStudentSpecification.hasSnils(v));
                    case "email"      -> spec = spec.and(ContractStudentSpecification.hasEmail(v));
                    case "type"       -> spec = spec.and(ContractStudentSpecification.hasContractType(v));    // NEW
                    case "number"     -> spec = spec.and(ContractStudentSpecification.hasContractNumber(v));
                    case "inn"        -> spec = spec.and(ContractStudentSpecification.hasInn(v)); // NEW
                    default -> { /* игнорируем незнакомые ключи */ }
                }
            }
        }

        if (year != null) {
            LocalDate startDate = LocalDate.of(year, 1, 1);
            LocalDateTime start = startDate.atStartOfDay();
            LocalDateTime endExclusive = startDate.plusYears(1).atStartOfDay();
            spec = spec == null
                    ? ContractStudentSpecification.contractCreatedBetween(start, endExclusive)
                    : spec.and(ContractStudentSpecification.contractCreatedBetween(start, endExclusive));
        }

        // Сортировку задаём через pageable (вместо ORDER BY в JPQL):
        // PageRequest.of(page, size, Sort.by(desc("contract.createdAt"), asc("studentLastName")))
        return contractStudentRepository.findAll(spec, pageable);
    }



}
