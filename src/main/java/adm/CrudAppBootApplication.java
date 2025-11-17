package adm;

import adm.reestr.enums.ContactPaymentStatus;
import adm.reestr.enums.ContractType;
import adm.reestr.enums.EducationLevel;
import adm.reestr.enums.GradingType;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CrudAppBootApplication {
	public static void main(String[] args) throws JsonProcessingException {
		var om1 = new com.fasterxml.jackson.databind.ObjectMapper();
		System.out.println(om1.writeValueAsString(GradingType.NUMERIC));
		var om2 = new com.fasterxml.jackson.databind.ObjectMapper();
		System.out.println(om2.writeValueAsString(ContactPaymentStatus.NONE));
		var om3 = new com.fasterxml.jackson.databind.ObjectMapper();
		System.out.println(om3.writeValueAsString(EducationLevel.INCOMPLETE_GENERAL_CERTIFICATE));
		var om4 = new com.fasterxml.jackson.databind.ObjectMapper();
		System.out.println(om4.writeValueAsString(ContractType.LI));



		SpringApplication.run(CrudAppBootApplication.class, args);
	}
}
