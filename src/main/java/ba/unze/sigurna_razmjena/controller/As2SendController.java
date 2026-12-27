package ba.unze.sigurna_razmjena.controller;

import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.service.As2OutboundService;
import ba.unze.sigurna_razmjena.service.XmlValidacijaException;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/dokumenti")
public class As2SendController {
    private final As2OutboundService outboundService;

    public As2SendController(As2OutboundService outboundService) {
        this.outboundService = outboundService;
    }

    @PostMapping("/{id}/posalji")
    public ResponseEntity<Map<String, Object>> posalji(@PathVariable Long id) {
        return obradiSlanje(id, false);
    }

    @PostMapping("/{id}/ponovi")
    public ResponseEntity<Map<String, Object>> ponovi(@PathVariable Long id) {
        return obradiSlanje(id, true);
    }

    private ResponseEntity<Map<String, Object>> obradiSlanje(Long id, boolean ponavljanje) {
        try {
            Razmjena razmjena = ponavljanje ? outboundService.ponovi(id) : outboundService.posalji(id);
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                    "trackingId", razmjena.getTrackingId(),
                    "status", razmjena.getStatus().name(),
                    "brojPokusaja", razmjena.getBrojPokusaja(),
                    "vrijemeSlanja", razmjena.getVrijemeSlanja().toString()));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        } catch (XmlValidacijaException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Ne mogu zapisati XML u OpenAS2 outbox folder.", ex);
        }
    }
}   
