package adm.reestr.dto;

import adm.reestr.model.View;
import com.fasterxml.jackson.annotation.JsonView;

import java.util.List;

public record PageDto<T>(
        @JsonView({View.ContractStudentView.class,View.ContractView.class}) List<T> content,
        @JsonView({View.ContractStudentView.class,View.ContractView.class}) int number,
        @JsonView({View.ContractStudentView.class,View.ContractView.class}) int size,
        @JsonView({View.ContractStudentView.class,View.ContractView.class}) long totalElements,
        @JsonView({View.ContractStudentView.class,View.ContractView.class}) int totalPages,
        @JsonView({View.ContractStudentView.class,View.ContractView.class}) boolean first,
        @JsonView({View.ContractStudentView.class,View.ContractView.class}) boolean last
) {

}