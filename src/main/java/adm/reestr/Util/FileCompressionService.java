package adm.reestr.Util;

import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

@Service
public class FileCompressionService {

    public byte[] compress(byte[] data) {
        if (data == null || data.length == 0) {
            return data;
        }

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             GZIPOutputStream gzip = new GZIPOutputStream(baos)) {

            gzip.write(data);
            gzip.finish();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Ошибка при сжатии файла", e);
        }
    }

    public byte[] decompress(byte[] compressed) {
        if (compressed == null || compressed.length == 0) {
            return compressed;
        }

        try (ByteArrayInputStream bais = new ByteArrayInputStream(compressed);
             GZIPInputStream gzip = new GZIPInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            byte[] buf = new byte[8192];
            int len;
            while ((len = gzip.read(buf)) != -1) {
                baos.write(buf, 0, len);
            }
            return baos.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Ошибка при распаковке файла", e);
        }
    }
}