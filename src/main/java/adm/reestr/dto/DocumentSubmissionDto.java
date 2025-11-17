package adm.reestr.dto;

import adm.reestr.enums.DocumentType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;


@Setter
@Getter
public class DocumentSubmissionDto {
    private UUID id;
    private DocumentType type;
    private String comment;
    private List<MultipartFile> files;
}


