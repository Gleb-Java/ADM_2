package adm.reestr.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "document_file_data")
@Getter
@Setter
public class DocumentFileData {

    @Id
    @Column(name = "file_id", columnDefinition = "BINARY(16)")
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "file_id")
    private DocumentFile file;

    @Lob
    @Basic(fetch = FetchType.LAZY) // можно оставить LAZY, но главное – отдельная табличка
    @Column(name = "file_data", nullable = false, columnDefinition = "LONGBLOB")
    @JsonIgnore   // чтобы по /reestr/student_info вообще не тянуть fileData
    private byte[] data;

    public void setData(byte[] data) {
        final long MAX_SIZE = 128L * 1024 * 1024; // 128 МБ
        if (data != null && data.length > MAX_SIZE) {
            throw new IllegalArgumentException("Файл слишком большой, максимальный размер 128 МБ");
        }
        this.data = data;
    }
}
