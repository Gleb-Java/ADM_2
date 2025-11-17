package adm.reestr.specifications;

import adm.reestr.model.Contract;
import adm.reestr.model.ContractStudent;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ContractStudentSpecification {

    // Поля ниже подставьте под фактические имена в вашей сущности:
    // в примерах использую studentFirstName/LastName/Patronymic, phone, snils, email.

    public static Specification<ContractStudent> hasFirstName(String firstName) {
        return (root, q, cb) -> cb.equal(
                cb.lower(root.get("studentFirstName")), firstName.toLowerCase());
    }

    public static Specification<ContractStudent> hasLastName(String lastName) {
        return (root, q, cb) -> cb.equal(
                cb.lower(root.get("studentLastName")), lastName.toLowerCase());
    }

    public static Specification<ContractStudent> hasPatronymic(String patronymic) {
        return (root, q, cb) -> cb.equal(
                cb.lower(root.get("studentPatronymic")), patronymic.toLowerCase());
    }

    public static Specification<ContractStudent> hasPhone(String phoneE164) {
        return (root, q, cb) -> cb.equal(root.get("phone"), phoneE164);
    }

    public static Specification<ContractStudent> hasSnils(String snils) {
        return (root, q, cb) -> cb.equal(root.get("student").get("snils"), snils);
    }

    public static Specification<ContractStudent> hasEmail(String email) {
        return (root, q, cb) -> cb.equal(cb.lower(root.get("email")), email.toLowerCase());
    }

    public static Specification<ContractStudent> hasContractType(String contractType) {
        return (root, q, cb) -> cb.equal(root.get("contract").get("type"), contractType);
    }
    public static Specification<ContractStudent> hasInn(String contractType) {
        return (root, q, cb) -> cb.equal(root.get("contract").get("organization").get("inn"), contractType);
    }

    public static Specification<ContractStudent> hasContractNumber(String contractNumber) {
        return (root, q, cb) -> cb.equal(root.get("contract").get("number"), contractNumber);
    }

    public static Specification<ContractStudent> debtIsZeroOrLess() {
        return (root, q, cb) -> {
            Expression<BigDecimal> debt =
                    root.get("contract").get("debt").as(BigDecimal.class);
            return cb.le(debt, BigDecimal.ZERO); // debt <= 0
        };
    }

    public static Specification<ContractStudent> hasOriginalContract() {
        return (root, q, cb) -> {
            var tn = root.get("contract").get("trackNumber");
            return cb.and(cb.isNotNull(tn), cb.notEqual(tn, ""));
        };
    }

    public static Specification<ContractStudent> docsApproved() {
        return (root, q, cb) -> cb.isTrue(root.get("documentsApproved"));
    }

    public static Specification<ContractStudent> graduatedBeforeToday() {
        return (root, q, cb) -> {
            Join<ContractStudent, Contract> c = root.join("contract"); // INNER JOIN
            return cb.lessThan(c.get("graduationDate"), LocalDate.now());
        };
    }

    // Фильтр по году: по полю createdAt в связанной сущности contract
    public static Specification<ContractStudent> contractCreatedBetween(LocalDateTime start, LocalDateTime endExclusive) {
        return (root, q, cb) -> {
            Join<Object, Object> c = root.join("contract");
            return cb.and(
                    cb.greaterThanOrEqualTo(c.get("createdAt"), start),
                    cb.lessThan(c.get("createdAt"), endExclusive)
            );
        };
    }
}
