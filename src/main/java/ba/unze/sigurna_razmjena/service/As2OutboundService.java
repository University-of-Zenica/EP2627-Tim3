package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.Stavka;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class As2OutboundService {
    private final DokumentRepository dokumentRepository;
    private final RazmjenaRepository razmjenaRepository;
    private final XmlDokumentService xmlDokumentService;
    private final Path outbox;
    private final String partnerAId;
    private final String partnerBId;

    public As2OutboundService(DokumentRepository dokumentRepository,
                              RazmjenaRepository razmjenaRepository,
                              XmlDokumentService xmlDokumentService,
                              String outbox) {
        this(dokumentRepository, razmjenaRepository, xmlDokumentService, outbox, "PartnerA_OID", "PartnerB_OID");
    }

    @Autowired
    public As2OutboundService(DokumentRepository dokumentRepository,
                              RazmjenaRepository razmjenaRepository,
                              XmlDokumentService xmlDokumentService,
                              @Value("${as2.folders.outbox}") String outbox,
                              @Value("${as2.partner-a-id:PartnerA_OID}") String partnerAId,
                              @Value("${as2.partner-b-id:PartnerB_OID}") String partnerBId) {
        this.dokumentRepository = dokumentRepository;
        this.razmjenaRepository = razmjenaRepository;
        this.xmlDokumentService = xmlDokumentService;
        this.outbox = Path.of(outbox);
        this.partnerAId = partnerAId;
        this.partnerBId = partnerBId;
    }

    @Transactional
    public Razmjena posalji(Long dokumentId) throws IOException {
        Dokument dokument = pronadjiDokument(dokumentId);
        if (dokument.getStatus() != StatusRazmjene.KREIRANO) {
            throw new IllegalStateException("Za neuspješnu razmjenu koristite ponovno slanje.");
        }
        return izvrsiSlanje(dokument);
    }

    @Transactional
    public Razmjena ponovi(Long dokumentId) throws IOException {
        Dokument dokument = pronadjiDokument(dokumentId);
        if (!Set.of(StatusRazmjene.GRESKA, StatusRazmjene.ODBIJENO, StatusRazmjene.ISTEKLO)
                .contains(dokument.getStatus())) {
            throw new IllegalStateException("Ponovno slanje je dostupno samo nakon greške, odbijanja ili isteka.");
        }
        return izvrsiSlanje(dokument);
    }

    private Dokument pronadjiDokument(Long dokumentId) {
        return dokumentRepository.findById(dokumentId)
                .orElseThrow(() -> new IllegalArgumentException("Dokument nije pronađen: " + dokumentId));
    }

    private Razmjena izvrsiSlanje(Dokument dokument) throws IOException {
        Long dokumentId = dokument.getId();

        if (dokument.getStatus() == StatusRazmjene.POSLANO) {
            throw new IllegalStateException("Dokument je već poslan i trenutno je u obradi (čeka MDN).");
        }
        if (dokument.getStatus() == StatusRazmjene.POTVRDJENO_MDN) {
            throw new IllegalStateException("Dokument je već uspješno razmijenjen i potvrđen putem MDN-a.");
        }
        if (razmjenaRepository.existsByStatus(StatusRazmjene.POSLANO)) {
            throw new IllegalStateException("Druga razmjena čeka MDN. Sačekajte njen ishod prije novog slanja.");
        }

        ponovnoValidirajDokument(dokument);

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

    private void ponovnoValidirajDokument(Dokument dokument) {
        if (dokument.getTip() == null
                || dokument.getBrojDokumenta() == null || dokument.getBrojDokumenta().isBlank()
                || dokument.getDatumDokumenta() == null
                || dokument.getValuta() == null || !dokument.getValuta().matches("[A-Z]{3}")) {
            throw new XmlValidacijaException(
                    "Dokument nema validna obavezna polja zaglavlja.",
                    List.of("Neispravno zaglavlje dokumenta."));
        }
        if (dokument.getPosiljalac() == null || dokument.getPrimalac() == null
                || dokument.getPosiljalac().getId() == null || dokument.getPrimalac().getId() == null
                || dokument.getPosiljalac().getId().equals(dokument.getPrimalac().getId())
                || dokument.getPosiljalac().getAs2Id() == null || dokument.getPosiljalac().getAs2Id().isBlank()
                || dokument.getPrimalac().getAs2Id() == null || dokument.getPrimalac().getAs2Id().isBlank()) {
            throw new XmlValidacijaException(
                    "Pošiljalac i primalac moraju biti različiti partneri sa definisanim AS2 ID-em.",
                    List.of("Neispravni podaci o partnerima."));
        }
        if (!partnerAId.equals(dokument.getPosiljalac().getAs2Id())
                || !partnerBId.equals(dokument.getPrimalac().getAs2Id())) {
            throw new XmlValidacijaException(
                    "Nepoznat ili nekonfigurisan AS2 partner. Aplikacija podržava slanje od '"
                            + partnerAId + "' prema '" + partnerBId + "'.",
                    List.of("Nepoznat AS2 partner: " + dokument.getPosiljalac().getAs2Id()
                            + " -> " + dokument.getPrimalac().getAs2Id()));
        }
        if (dokument.getStavke() == null || dokument.getStavke().isEmpty()) {
            throw new XmlValidacijaException(
                    "Dokument mora sadržavati najmanje jednu stavku.",
                    List.of("Lista stavki je prazna."));
        }
        for (Stavka stavka : dokument.getStavke()) {
            if (stavka.getNaziv() == null || stavka.getNaziv().isBlank()
                    || stavka.getKolicina() == null || stavka.getKolicina() <= 0
                    || stavka.getJedinicnaCijena() == null
                    || stavka.getJedinicnaCijena().compareTo(BigDecimal.ZERO) <= 0) {
                throw new XmlValidacijaException(
                        "Svaka stavka mora imati naziv, pozitivnu količinu i cijenu.",
                        List.of("Neispravna stavka dokumenta."));
            }
        }
        if (dokument.getXmlSadrzaj() == null || dokument.getXmlSadrzaj().isBlank()) {
            throw new XmlValidacijaException(
                    "Dokument nema generisan XML sadržaj.",
                    List.of("XML sadržaj je prazan."));
        }
        xmlDokumentService.validirajXml(dokument.getXmlSadrzaj());
    }
}
