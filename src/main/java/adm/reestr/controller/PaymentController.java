package adm.reestr.controller;

import adm.reestr.enums.ContractType;
import adm.reestr.model.Contract;
import adm.reestr.model.Payment;
import adm.reestr.services.ContractService;
import adm.reestr.services.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.LinkedHashSet;


@RestController
@RequestMapping("/reestr")
@RequiredArgsConstructor
public class PaymentController {
    
    private final PaymentService paymentService;
    private final ContractService contractService;

    @PostMapping("/getNonExistingPaymentNumbers")
    public Map<String, Boolean> getNonExistingPaymentNumbers(@RequestBody List<String> paymentNumbers) {
        if (paymentNumbers == null || paymentNumbers.isEmpty()) {
            return Collections.emptyMap();
        }

        // Уберём дубликаты для запроса в БД, сохраним порядок
        Set<String> uniqueRequested = paymentNumbers.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // Список реально существующих номеров → в множество для O(1) contains
        Set<String> existing = paymentService.findAllByPaymentNumberIn(new ArrayList<>(uniqueRequested))
                .stream()
                .map(Payment::getPaymentNumber)
                .collect(Collectors.toSet());

        // Вернём карту "номер -> существует?"
        Map<String, Boolean> result = new LinkedHashMap<>();
        for (String n : paymentNumbers) {
            if (n == null) continue;             // при желании можно положить null->false
            result.put(n, existing.contains(n)); // true = уже есть в БД, false = нет
        }
        return result;
    }


    @PostMapping("/getByContactId")
    public List<Payment> getByContactId(@RequestBody Long contactIds) {
        Contract contract = contractService.findById(contactIds);
        return contract.getPayments();
    }

    @PostMapping("/createPayments")
    public ResponseEntity<Map<String, Object>> createPayments(@RequestBody List<Payment> payments) {
        List<Map<String, Object>> createdList = new ArrayList<>();
        List<Map<String, Object>> skippedList = new ArrayList<>();
        int createdCount = 0;
        int skippedCount = 0;

        for (Payment p : payments) {
            // Проверка наличия информации о контракте
            if (p.getContract() == null || p.getContract().getType() == null || p.getContract().getNumber() == null) {
                Map<String, Object> skipped = new HashMap<>();
                skipped.put("contract", "-");
                skipped.put("amount", p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO);
                skipped.put("date", p.getReceivedAt());
                skipped.put("cause", "Явных совпадений не найдено");
                skippedList.add(skipped);
                skippedCount++;
                continue;
            }

            ContractType type = p.getContract().getType();
            String number = p.getContract().getNumber();

            Optional<Contract> optContract = contractService.findByTypeAndNumber(type, number);
            if (optContract.isEmpty()) {
                Map<String, Object> skipped = new HashMap<>();
                skipped.put("contract", type.getDisplayName() + "-" + number);
                skipped.put("amount", p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO);
                skipped.put("date", p.getReceivedAt());
                skipped.put("cause", "Договор не найден");
                skippedList.add(skipped);
                skippedCount++;
                continue;
            }

            Contract contract = optContract.get();

            BigDecimal paymentAmount = p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO;
            BigDecimal contractDebt = contract.getDebt() != null ? contract.getDebt() : BigDecimal.ZERO;

            // БОЛЬШЕ НЕТ проверки на переплату — платеж всегда проходит

            // Привязываем платеж к контракту
            p.setContract(contract);

            // Сохраняем платеж
            Payment savedPayment = paymentService.create(p);

            // Обновляем долг (может стать отрицательным при переплате)
            BigDecimal newDebt = contractDebt.subtract(paymentAmount);
            contract.setDebt(newDebt);

            if (contract.getPayments() == null) {
                contract.setPayments(new ArrayList<>());
            }
            contract.getPayments().add(savedPayment);

            contractService.save(contract);

            // Формируем объект для created
            Map<String, Object> created = new HashMap<>();
            String contractLabel = contract.getType().getDisplayName() + "-" + contract.getNumber();
            created.put("contract", contractLabel);
            created.put("amount", paymentAmount);
            created.put("date", savedPayment.getReceivedAt());
            created.put("newDebt", newDebt);
            createdList.add(created);

            createdCount++;
        }

        Map<String, Object> response = new HashMap<>();
        response.put("createdCount", createdCount);
        response.put("skippedCount", skippedCount);
        response.put("created", createdList);
        response.put("skipped", skippedList);

        return ResponseEntity.ok(response);
    }


}
