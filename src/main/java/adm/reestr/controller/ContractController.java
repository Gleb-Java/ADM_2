package adm.reestr.controller;

import adm.reestr.Util.PersonLineParser;
import adm.reestr.dao.ContractCounterDao;
import adm.reestr.dto.PageDto;
import adm.reestr.enums.ContractType;
import adm.reestr.enums.EducationLevel;
import adm.reestr.model.Course;
import adm.reestr.model.Manager;
import adm.reestr.model.Payment;
import adm.reestr.services.PaymentService;
import com.fasterxml.jackson.annotation.JsonView;
import adm.reestr.enums.ContactPaymentStatus;
import adm.reestr.enums.ContractStudentStatus;
import adm.reestr.enums.Gender;
import adm.reestr.model.Contract;
import adm.reestr.model.ContractStudent;
import adm.reestr.model.Group;
import adm.reestr.model.Organization;
import adm.reestr.model.Student;
import adm.reestr.model.View;
import adm.reestr.services.ContractService;
import adm.reestr.services.CourseService;
import adm.reestr.services.GroupService;
import adm.reestr.services.ManagerService;
import adm.reestr.services.OrganizationService;
import adm.reestr.services.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

import static org.springframework.data.domain.Sort.Order.asc;
import static org.springframework.data.domain.Sort.Order.desc;

@RestController
@RequestMapping("/reestr")
@RequiredArgsConstructor
public class ContractController {

    private final CourseService courseService;
    private final ContractService contractService;
    private final StudentService studentService;
    private final OrganizationService organizationService;
    private final ManagerService managerService;
    private final GroupService groupService;
    private final ContractCounterDao counter;
    private final PersonLineParser personLineParser;
    private final PaymentService paymentService;


    @Transactional
    @PostMapping("/contracts/add")
    public ResponseEntity<Void> addContract(@Valid @RequestBody Contract contract) {

        System.out.println(contract);

        // === 0) Заготовки и единоразовые загрузки ===
        final ContractType type = contract.getType();
        final Integer courseId = contract.getCourse().getId();
        final Integer managerId = contract.getManager().getId();

        final Course course = courseService.findById(courseId);
        final Manager manager = managerService.findById(managerId);

        // имя группы вычислим один раз
        final String groupNameSeed = contractService.convertDate(contract.getStartDateOfTraining());
        final String courseAbbr = course.getAbbreviation();
        final String groupName = groupNameSeed + "-" + courseAbbr;

        // === 1) Собираем контракт-приёмник ===
        Contract newContract = new Contract();
        newContract.setType(type);
        newContract.setStartDateOfTraining(contract.getStartDateOfTraining());
        newContract.setStatus(contract.getStatus());
        newContract.setCreatedAt(new Date());
        System.out.println(contract.getContractDate());
        newContract.setContractDate(contract.getContractDate());
        newContract.setCourse(course);
        newContract.setManager(manager);

        // 1.1 Номер контракта: авто/ручной с проверкой занятости
        if (contract.getNumber() == null) {
            Long seq = counter.nextVal(String.valueOf(type).trim().toUpperCase());
            String formatted = String.format("%05d", seq);
            newContract.setNumber(formatted);
        } else {
            if (contractService.existsByTypeAndNumber(type, contract.getNumber())) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            newContract.setNumber(contract.getNumber());
        }

        // 1.2 LPR
        if (contract.getLprPhone() != null && contract.getLprName() != null) {
            newContract.setLprPhone(contract.getLprPhone());
            newContract.setLprName(contract.getLprName());
        }

        // === 2) Организация (по INN, создать/связать) ===
        if (contract.getOrganization() != null) {
            Organization org = organizationService.findByInn(contract.getOrganization().getInn());
            if (org != null) {
                newContract.setOrganization(org);
                org.getContracts().add(newContract);
                organizationService.save(org);
            } else {
                organizationService.save(contract.getOrganization());
                contract.getOrganization().getContracts().add(newContract);
                newContract.setOrganization(contract.getOrganization());
            }
        } else {
            newContract.setOrganization(null);
        }

        // === 3) Студенты и связи ContractStudent ===
        int studentCount = 0;

        if (contract.getContractStudents() != null) {
            for (ContractStudent cs : contract.getContractStudents()) {

                // 3.1 Статус CS от статуса контракта
                if (ContactPaymentStatus.valueOf(String.valueOf(contract.getStatus())) != ContactPaymentStatus.NONE) {
                    cs.setStatus(ContractStudentStatus.PENDING_ENROLLMENT);
                } else {
                    cs.setStatus(ContractStudentStatus.AWAITING_PAYMENT);
                }

                // 3.2 Найти/создать студента (по СНИЛС)
                Student src = cs.getStudent();
                Student existing = studentService.findBySnils(src.getSnils());

                if (existing == null) {
                    if (src.getPatronymic() != null) {
                        if (src.getPatronymic().endsWith("ич")) {
                            src.setGender(Gender.MALE);
                        } else if (src.getPatronymic().endsWith("на")) {
                            src.setGender(Gender.FEMALE);
                        } else {
                            src.setGender(Gender.NONE);
                        }
                    }
                    studentService.save(src);
                    existing = src;
                } else {
                    existing.setFirstName(src.getFirstName());
                    existing.setLastName(src.getLastName());
                    existing.setPatronymic(src.getPatronymic());
                    existing.setAddress(src.getAddress());
                    existing.setEducationLevel(src.getEducationLevel());
                    existing.setPhone(src.getPhone());
                    existing.setEmail(src.getEmail());
                }

                // 3.3 Создать связь CS и добавить в обе стороны
                ContractStudent newCS = new ContractStudent();

                if (cs.getStudentPosition() != null && cs.getStudentOrganizationName() != null) {
                    newCS.setStudentPosition(cs.getStudentPosition());
                    newCS.setStudentOrganizationName(cs.getStudentOrganizationName());
                    newCS.setStudentOrganizationInn(cs.getStudentOrganizationInn());
                }

                newCS.setStudentLastName(src.getLastName());
                newCS.setStudentFirstName(src.getFirstName());
                newCS.setStudentPatronymic(src.getPatronymic());
                newCS.setStudentAddress(src.getAddress());
                newCS.setStudentEducationLevel(EducationLevel.valueOf(src.getEducationLevel()));
                newCS.setContract(newContract);
                newCS.setStudent(existing);
                newCS.setPhone(src.getPhone());
                newCS.setEmail(src.getEmail());
                newCS.setStatus(cs.getStatus());


                newContract.addContractStudent(newCS);
                existing.addContractStudent(newCS);

                studentCount++;
            }
        }

        // === 4) Финансы контракта ===
        newContract.setPricePerStudent(contract.getPricePerStudent());
        BigDecimal pricePerStudent = toMoney(contract.getPricePerStudent());

// сколько слушателей попадает в договор
        int studentsCount = (newContract.getContractStudents() == null)
                ? 0
                : newContract.getContractStudents().size();

// если есть организация → платим за каждого слушателя; если ФЛ → за одного
        boolean isLegalEntity = newContract.getOrganization() != null;

        BigDecimal total = isLegalEntity
                ? pricePerStudent.multiply(BigDecimal.valueOf(studentsCount))
                : pricePerStudent;

// сохраняем финансы
        newContract.setPricePerStudent(pricePerStudent);
        newContract.setTotalPrice(total);

// ВАЖНО: долг всегда равен полной стоимости при создании
        newContract.setDebt(total);

        // === 5) Группы ===
        System.out.println(courseAbbr);
        Group group = groupService.findByName(groupName);
        if (group == null) {
            group = new Group();
            group.setName(groupName);
            groupService.save(group);
        }
        for (ContractStudent cs : newContract.getContractStudents()) {
            cs.setGroup(group);
            group.getContractStudents().add(cs);
        }

        // === 6) Даты окончания и сохранение ===
        contractService.updateGraduationDate(newContract);

        try {
            contractService.save(newContract);
        } catch (DataIntegrityViolationException ex) {
            // на случай гонок по уникальности номера (если в БД есть уник. индекс)
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @JsonView(View.ContractView.class)
    @GetMapping("/contract_info")
    public Contract getStudentInfo(@RequestParam("id") Long id) {
        System.out.println(id);
        return contractService.findById(id);
    }

    @PostMapping("/contract/edit/{id}")
    @Transactional
    public ResponseEntity<Void> update(@PathVariable Long id, @RequestBody Contract contract) {

        Contract c = contractService.findById(id);

        // --- простые поля ---
        c.setType(contract.getType());
        c.setNumber(contract.getNumber());
        c.setContractDate(contract.getContractDate());
        c.setStatus(contract.getStatus());
        c.setStartDateOfTraining(contract.getStartDateOfTraining());
        c.setGraduationDate(contract.getGraduationDate());
        c.setManager(managerService.findById(contract.getManager().getId()));
        c.setCourse(courseService.findById(contract.getCourse().getId()));
        c.setLprName(contract.getLprName());
        c.setLprPhone(contract.getLprPhone());

        // --- деньги: totalPrice ---
        BigDecimal pps = nz(contract.getPricePerStudent());
        c.setPricePerStudent(pps);

        int studentsCount = (c.getContractStudents() == null) ? 0 : c.getContractStudents().size();
        boolean isLegalEntity = c.getOrganization() != null; // ФЛ платит за одного
        BigDecimal newTotal = isLegalEntity
                ? pps.multiply(BigDecimal.valueOf(studentsCount))
                : pps;

        c.setTotalPrice(newTotal);

        // --- долг: total - sum(payments) ---
        BigDecimal paid = paymentService.findAllByContractId(id) // лучше пусть сервис вернёт List<Payment>, не Optional
                .orElseGet(java.util.List::of)
                .stream()
                .map(p -> nz(p.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal newDebt = newTotal.subtract(paid);
        // если переплата не допускается:
        // newDebt = newDebt.max(BigDecimal.ZERO);

        c.setDebt(newDebt);

        // --- прочее ---
        c.setTrackNumber(contract.getTrackNumber());
        c.setDispatchDate(contract.getDispatchDate());
        c.setEdoSbis(Boolean.TRUE.equals(contract.getEdoSbis()));
        c.setSignedDate(contract.getSignedDate());

        contractService.save(c);
        return ResponseEntity.ok().build();
    }

    // helper
    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }


    @JsonView(View.ContractView.class)
    @GetMapping("/contract_getAll")
    public PageDto<Contract> getAllContracts(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size,
                                             @RequestParam(required = false) String requests)throws Exception {
        LinkedHashMap<String,String> params = personLineParser.parseWithDadata(requests,"a57dd89f726e98fb3775b3b5c70dbf0c7f585512",null);
        System.out.println(params);
        var p = contractService.findAllOrderBy(PageRequest.of(page, size, Sort.by(desc("number"),desc("type"))), params);
        return new PageDto<>(
                p.getContent(), p.getNumber(), p.getSize(),
                p.getTotalElements(), p.getTotalPages(),
                p.isFirst(), p.isLast()
        );
    }

    @JsonView(View.ContractView.class)
    @GetMapping("/filterContractsForPrinting")
    public PageDto<Contract> getFilteredContracts(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "50") int size,
                                                  @RequestParam(required = false) String requests,
                                                  @RequestParam(required = false) Boolean paidOk,
                                                  @RequestParam(required = false) List<ContactPaymentStatus> paymentStatuses) throws Exception {
        LinkedHashMap<String,String> params = personLineParser.parseWithDadata(requests,"a57dd89f726e98fb3775b3b5c70dbf0c7f585512",null);
        var p = contractService.filterContactsForPrinting(
                PageRequest.of(page, size, Sort.by(
                        desc("number"),
                        desc("type"))),
                params, paidOk, paymentStatuses);
        return new PageDto<>(
                p.getContent(), p.getNumber(), p.getSize(),
                p.getTotalElements(), p.getTotalPages(),
                p.isFirst(), p.isLast()
        );
    }

    private static BigDecimal toMoney(Number n) {
        if (n == null) return BigDecimal.ZERO;
        return new BigDecimal(n.toString()).setScale(2, RoundingMode.HALF_UP);
    }

}