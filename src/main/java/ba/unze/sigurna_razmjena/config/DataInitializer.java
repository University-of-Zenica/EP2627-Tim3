package ba.unze.sigurna_razmjena.config;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.Stavka;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.PartnerRepository;
import ba.unze.sigurna_razmjena.service.XmlDokumentService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.data-init.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements ApplicationRunner {

    private final PartnerRepository partnerRepository;
    private final DokumentRepository dokumentRepository;
    private final XmlDokumentService xmlDokumentService;

    public DataInitializer(PartnerRepository partnerRepository,
                           DokumentRepository dokumentRepository,
                           XmlDokumentService xmlDokumentService) {
        this.partnerRepository = partnerRepository;
        this.dokumentRepository = dokumentRepository;
        this.xmlDokumentService = xmlDokumentService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Partner partnerA = partnerRepository.findByAs2Id("PartnerA_OID")
                .orElseGet(() -> partnerRepository.save(
                        new Partner("Partner A d.o.o.", "PartnerA_OID", "partnera@primjer.ba", true)));

        Partner partnerB = partnerRepository.findByAs2Id("PartnerB_OID")
                .orElseGet(() -> partnerRepository.save(
                        new Partner("Partner B d.o.o.", "PartnerB_OID", "partnerb@primjer.ba", false)));

        if (!dokumentRepository.existsByBrojDokumenta("NAR-2026-0001")) {
            Dokument narudzba = new Dokument();
            narudzba.setTip(TipDokumenta.NARUDZBA);
            narudzba.setBrojDokumenta("NAR-2026-0001");
            narudzba.setDatumDokumenta(LocalDate.of(2026, 11, 25));
            narudzba.setPosiljalac(partnerA);
            narudzba.setPrimalac(partnerB);
            narudzba.setValuta("BAM");
            narudzba.setStatus(StatusRazmjene.KREIRANO);
            narudzba.dodajStavku(new Stavka("Kancelarijski papir A4 (paket)", 10, new BigDecimal("9.50")));
            narudzba.dodajStavku(new Stavka("Toner za laserski printer", 2, new BigDecimal("120.00")));
            narudzba.setXmlSadrzaj(xmlDokumentService.generisiIValidirajXml(narudzba));
            dokumentRepository.save(narudzba);
        }

        if (!dokumentRepository.existsByBrojDokumenta("FAK-2026-0001")) {
            Dokument faktura = new Dokument();
            faktura.setTip(TipDokumenta.FAKTURA);
            faktura.setBrojDokumenta("FAK-2026-0001");
            faktura.setDatumDokumenta(LocalDate.of(2026, 11, 25));
            faktura.setPosiljalac(partnerA);
            faktura.setPrimalac(partnerB);
            faktura.setValuta("BAM");
            faktura.setStatus(StatusRazmjene.KREIRANO);
            faktura.dodajStavku(new Stavka("Usluga održavanja informacionog sistema", 1, new BigDecimal("850.00")));
            faktura.setXmlSadrzaj(xmlDokumentService.generisiIValidirajXml(faktura));
            dokumentRepository.save(faktura);
        }
    }
}