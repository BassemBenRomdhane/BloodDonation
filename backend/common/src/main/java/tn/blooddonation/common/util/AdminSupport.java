package tn.blooddonation.common.util;

import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Small helpers shared by the admin controllers (paging bounds, CSV download). */
public final class AdminSupport {
    private AdminSupport() {}

    /** page >= 0 */
    public static int pg(int page) { return Math.max(0, page); }

    /** 1 <= size <= 100 */
    public static int sz(int size) { return Math.max(1, Math.min(size, 100)); }

    public static ResponseEntity<byte[]> csv(CsvWriter w, String filename) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(w.toString().getBytes(StandardCharsets.UTF_8));
    }
}
