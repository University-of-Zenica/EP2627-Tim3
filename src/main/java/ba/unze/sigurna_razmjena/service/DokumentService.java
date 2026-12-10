package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.dto.DokumentForm;
import ba.unze.sigurna_razmjena.dto.StavkaForm;
import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.Stavka;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.PartnerRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DokumentService {

    private final DokumentRepository dokumentRepository;
    private final PartnerRepository partnerRepository;
    private final RazmjenaRepository razmjenaRepository;
    private final XmlDokumentService xmlDokumentService;

    public DokumentService(DokumentRepository dokumentRepository,
                           PartnerRepository partnerRepository,
                           RazmjenaRepository razmjenaRepository,
                           XmlDokumentService xmlDokumentService) {
        this.dokumentRepository = dokumentRepository;
        this.partnerRepository = partnerRepository;
        this.razmjenaRepository = razmjenaRepository;
        this.xmlDokumentService = xmlDokumentService;
    }

    @Transactional(readOnly = true)
    public List<Dokument> sviDokumenti() {
        return dokumentRepository.findAllByOrderByVrijemeKreiranjaDesc();
    }

    @Transactional(readOnly = true)
    public List<Razmjena> historijaStatusa(Long dokumentId) {
        return razmjenaRepository.findAllByDokument_IdOrderByVrijemeSlanjaAsc(dokumentId);
    }

    @Transactional(readOnly = true)
    public Optional<Dokument> nadjiPoId(Long id) {
        return dokumentRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public boolean postojiBrojDokumenta(String brojDokumenta) {
        if (brojDokumenta == null || brojDokumenta.isBlank()) {
            return false;
        }
        return dokumentRepository.existsByBrojDokumenta(brojDokumenta.trim());
    }

    @Transactional
    public Dokument kreirajDokument(DokumentForm form) {
        String brojDokumenta = form.getBrojDokumenta().trim();
        if (dokumentRepository.existsByBrojDokumenta(brojDokumenta)) {
            throw new IllegalArgumentException("Dokument s brojem '" + brojDokumenta + "' već postoji.");
        }

        if (form.getPosiljalacId().equals(form.getPrimalacId())) {
            throw new IllegalArgumentException("Pošiljalac i primalac ne mogu biti isti partner.");
        }

        Partner posiljalac = partnerRepository.findById(form.getPosiljalacId())
                .orElseThrow(() -> new IllegalArgumentException("Odabrani pošiljalac ne postoji."));
        Partner primalac = partnerRepository.findById(form.getPrimalacId())
                .orElseThrow(() -> new IllegalArgumentException("Odabrani primalac ne postoji."));

        Dokument dokument = new Dokument();
        dokument.setTip(form.getTip());
        dokument.setBrojDokumenta(brojDokumenta);
        dokument.setDatumDokumenta(form.getDatumDokumenta());
        dokument.setPosiljalac(posiljalac);
        dokument.setPrimalac(primalac);
        dokument.setValuta(form.getValuta().trim().toUpperCase(Locale.ROOT));
        dokument.setStatus(StatusRazmjene.KREIRANO);

        for (StavkaForm sf : form.getStavke()) {
            Stavka stavka = new Stavka(
                    sf.getNaziv().trim(),
                    sf.getKolicina(),
                    sf.getJedinicnaCijena().setScale(2, RoundingMode.HALF_UP)
            );
            dokument.dodajStavku(stavka);
        }

        String xml = xmlDokumentService.generisiIValidirajXml(dokument);
        dokument.setXmlSadrzaj(xml);

        return dokumentRepository.save(dokument);
    }
}
