package adm.reestr.services;

import adm.reestr.model.Payment;
import adm.reestr.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public Payment create(Payment payment) {
        return paymentRepository.save(payment);
    }

    public Optional<List<Payment>> findAllByContractId(Long contract_id){
        return paymentRepository.findAllByContractId(contract_id);
    }

    public void deleteById(Long id) {
        paymentRepository.deleteById(id);
    }

    public List<Payment> createAll(List<Payment> payments) {
        return paymentRepository.saveAll(payments); // вернёт сущности с id
    }

    public List<Payment> findAllByPaymentNumberIn(List<String> paymentNumbers) {
        return paymentRepository.findAllByPaymentNumberIn(paymentNumbers);
    }

    public Optional<Payment> findByPaymentNumber(String paymentNumber) {
        return paymentRepository.findByPaymentNumber(paymentNumber);
    }
}
