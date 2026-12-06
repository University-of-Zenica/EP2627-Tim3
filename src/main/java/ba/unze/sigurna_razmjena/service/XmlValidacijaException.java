package ba.unze.sigurna_razmjena.service;

import java.util.Collections;
import java.util.List;

public class XmlValidacijaException extends RuntimeException {

    private final List<String> greske;

    public XmlValidacijaException(String message, List<String> greske) {
        super(message);
        this.greske = greske == null ? List.of() : Collections.unmodifiableList(greske);
    }

    public XmlValidacijaException(String message, Throwable cause) {
        super(message, cause);
        this.greske = List.of(message);
    }

    public List<String> getGreske() {
        return greske;
    }
}