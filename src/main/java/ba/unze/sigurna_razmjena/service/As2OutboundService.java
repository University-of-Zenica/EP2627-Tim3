package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class As2OutboundService {
    private final DokumentRepository dokumentRepository;
    private final RazmjenaRepository razmjenaRepository;
    private final Path outbox;

    public As2OutboundService(DokumentRepository dokumentRepository,
                              RazmjenaRepository razmjenaRepository,
                              @Value("${as2.folders.outbox}") String outbox) {
        this.dokumentRepository = dokumentRepository;
        this.razmjenaRepository = razmjenaRepository;
        this.outbox = Path.of(outbox);
    }

    @Transactional
    public Razmjena posalji(Long dokumentId) throws IOException {
        Dokument dokument = dokumentRepository.findById(dokumentId)
                .orElseThrow(() -> new IllegalArgumentException("Dokument nije pronađen: " + dokumentId));
        if (dokument.getXmlSadrzaj() == null || dokument.getXmlSadrzaj().isBlank()) {
            throw new IllegalStateException("Dokument nema generisan XML sadržaj.");
        }
        if (dokument.getStatus() == StatusRazmjene.POSLANO) {
            throw new IllegalStateException("Dokument je već poslan i čeka MDN.");
        }
        if (razmjenaRepository.existsByStatus(StatusRazmjene.POSLANO)) {
            throw new IllegalStateException("Druga razmjena čeka MDN. Sačekajte njen ishod prije novog slanja.");
        }

        int pokusaj = Math.toIntExact(razmjenaRepository.countByDokument_Id(dokumentId) + 1);
        String trackingId = dokumentId + "-" + pokusaj;
        String fileName = "PartnerA-PartnerB-" + trackingId + ".xml";
        Path temporary = outbox.resolve(fileName + ".part");
        Path destination = outbox.resolve(fileName);
        Files.createDirectories(outbox);

        Files.writeString(temporary, dokument.getXmlSadrzaj(), StandardCharsets.UTF_8);
        try {
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, destination);
            }
        } catch (IOException ex) {
            Files.deleteIfExists(temporary);
            throw ex;
        }

        LocalDateTime now = LocalDateTime.now();
        Razmjena razmjena = new Razmjena(trackingId, dokument, StatusRazmjene.POSLANO, pokusaj, now);
        dokument.setStatus(StatusRazmjene.POSLANO);
        dokumentRepository.save(dokument);
        return razmjenaRepository.save(razmjena);
    }
}
