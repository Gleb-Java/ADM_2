package adm.reestr.specifications;

import adm.reestr.enums.ContactPaymentStatus;
import adm.reestr.model.Contract;
import adm.reestr.model.ContractStudent;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public class ContractSpecification {

    public static Specification<Contract> hasContractType (String type){
        return (root, q, cb) -> cb.equal(cb.lower(root.get("type")), type.toLowerCase());
    }

    public static Specification<Contract> hasContractNumber(String number) {
        return (root, q, cb) -> cb.equal(cb.lower(root.get("number")), number.toLowerCase());
    }

    public static Specification<Contract> hasInn(String inn) {
        return (root, q, cb) -> cb.equal(root.get("organization").get("inn"), inn);
    }

    public static Specification<Contract> hasFirstName(String firstName) {
        return (root, q, cb) -> cb.equal(root.get("contractStudents").get("studentFirstName"), firstName);
    }

    public static Specification<Contract> hasLastName(String lastName) {
        return (root, q, cb) -> cb.equal(root.get("contractStudents").get("studentLastName"), lastName);
    }

    public static Specification<Contract> hasPatronymic(String patronymic) {
        return (root, q, cb) -> cb.equal(root.get("contractStudents").get("studentPatronymic"), patronymic);
    }

    public static Specification<Contract> hasPhone(String phoneE164) {
        return (root, q, cb) -> cb.equal(root.get("contractStudents").get("phone"), phoneE164);
    }

    public static Specification<Contract> hasSnils(String snils) {
        return (root, q, cb) -> cb.equal(root.get("contractStudents").get("snils"), snils);
    }

    public static Specification<Contract> hasEmail(String email) {
        return (root, q, cb) -> cb.equal(root.get("contractStudents").get("email"), email);
    }

    public static Specification<Contract> hasNotDebt() {
        return (root, q, cb) -> cb.equal(root.get("debt"), 0);
    }

    public static Specification<Contract> hasPaymentStatuses(
            Collection<ContactPaymentStatus> statuses
    ) {
        return (root, query, cb) -> {
            if (statuses == null || statuses.isEmpty()) {
                return cb.conjunction(); // ничего не фильтруем
            }
            return root.get("status").in(statuses); // status — имя поля в Contract
        };
    }

    public static Specification<Contract> paymentRule() {
        return (root, q, cb) -> {
            var status = root.get("status");                 // <-- если у вас поле называется paymentStatus, замените на "paymentStatus"
            var total  = root.get("totalPrice").as(BigDecimal.class);
            var debt   = root.get("debt").as(BigDecimal.class);

            var isPrepayType = status.in(
                    ContactPaymentStatus.FULL_PREPAYMENT,
                    ContactPaymentStatus.PARTIAL_30_70,
                    ContactPaymentStatus.PARTIAL_50_50
            );
            var totalGtDebt = cb.greaterThan(total, debt);
            var left = cb.and(isPrepayType, totalGtDebt);

            var isPostpay = cb.equal(status, ContactPaymentStatus.FULL_POSTPAYMENT);

            return cb.or(left, isPostpay);
        };
    }

    // (B) Организация не null
    public static Specification<Contract> organizationNotNull() {
        return (root, q, cb) -> cb.isNotNull(root.get("organization"));
    }

    // (C) ЭДО/СБИС = false
    // Если хотите трактовать NULL как false, используйте:
    // cb.or(cb.isNull(root.get("edoSbis")), cb.isFalse(root.get("edoSbis")))
    public static Specification<Contract> edoSbisIsFalse() {
        return (root, q, cb) -> cb.isFalse(root.get("edoSbis"));
    }

    // (D) Итоговая спецификация "для печати"
    public static Specification<Contract> forPrinting() {
        return Specification
                .where(paymentRule())
                .and(organizationNotNull())
                .and(edoSbisIsFalse());
    }

}
