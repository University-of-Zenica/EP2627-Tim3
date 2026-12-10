package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.PartnerRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.task.scheduling.enabled=false"
})
@Transactional
class DokumentServiceTest {

    @Autowired
    private DokumentService dokumentService;

    @Autowired
    private DokumentRepository dokumentRepository;

    @Autowired
    private PartnerRepository partnerRepository;

    @Autowired
    private RazmjenaRepository razmjenaRepository;

    @Test
    void sviDokumenti_vracaH2ZapiseSaStatusomKreiranoINovijimPrvim() {
        Partner posiljalac = partnerRepository.findByAs2Id("PartnerA_OID").orElseThrow();
        Partner primalac = partnerRepository.findByAs2Id("PartnerB_OID").orElseThrow();
        Dokument stariji = sacuvajDokument("NAR-SERVICE-OLD", posiljalac, primalac,
                LocalDateTime.of(2026, 12, 1, 9, 0));
        Dokument noviji = sacuvajDokument("FAK-SERVICE-NEW", posiljalac, primalac,
                LocalDateTime.of(2026, 12, 2, 10, 0));

        List<Dokument> rezultat = dokumentService.sviDokumenti();

        int pozicijaNovijeg = pozicija(rezultat, noviji.getId());
        int pozicijaStarijeg = pozicija(rezultat, stariji.getId());
        assertNotNull(noviji.getVrijemeKreiranja());
        assertEquals(StatusRazmjene.KREIRANO, noviji.getStatus());
        assertFalse(pozicijaNovijeg < 0);
        assertFalse(pozicijaStarijeg < 0);
        assertTrue(pozicijaNovijeg < pozicijaStarijeg);
    }

    @Test
    void historijaStatusa_vracaPokusajePoVremenuSlanja() {
        Partner posiljalac = partnerRepository.findByAs2Id("PartnerA_OID").orElseThrow();
        Partner primalac = partnerRepository.findByAs2Id("PartnerB_OID").orElseThrow();
        Dokument dokument = sacuvajDokument("NAR-HISTORY-01", posiljalac, primalac,
                LocalDateTime.of(2026, 12, 3, 8, 0));
        Razmjena prviPokusaj = new Razmjena("1-1", dokument, StatusRazmjene.GRESKA, 1,
                LocalDateTime.of(2026, 12, 3, 9, 0));
        prviPokusaj.setOpisGreske("Testna greška");
        Razmjena drugiPokusaj = new Razmjena("1-2", dokument, StatusRazmjene.POTVRDJENO_MDN, 2,
                LocalDateTime.of(2026, 12, 3, 10, 0));
        drugiPokusaj.setVrijemeStatusa(LocalDateTime.of(2026, 12, 3, 10, 0, 5));
        razmjenaRepository.saveAll(List.of(prviPokusaj, drugiPokusaj));
        razmjenaRepository.flush();

        List<Razmjena> historija = dokumentService.historijaStatusa(dokument.getId());

        assertEquals(2, historija.size());
        assertEquals("1-1", historija.get(0).getTrackingId());
        assertEquals(StatusRazmjene.GRESKA, historija.get(0).getStatus());
        assertEquals("1-2", historija.get(1).getTrackingId());
        assertEquals(StatusRazmjene.POTVRDJENO_MDN, historija.get(1).getStatus());
        assertEquals(LocalDateTime.of(2026, 12, 3, 10, 0, 5), historija.get(1).getVrijemeStatusa());
    }

    private Dokument sacuvajDokument(String broj, Partner posiljalac, Partner primalac,
                                     LocalDateTime vrijemeKreiranja) {
        Dokument dokument = new Dokument();
        dokument.setTip(broj.startsWith("FAK") ? TipDokumenta.FAKTURA : TipDokumenta.NARUDZBA);
        dokument.setBrojDokumenta(broj);
        dokument.setDatumDokumenta(LocalDate.of(2026, 12, 3));
        dokument.setPosiljalac(posiljalac);
        dokument.setPrimalac(primalac);
        dokument.setValuta("BAM");
        dokument.setStatus(StatusRazmjene.KREIRANO);
        dokument.setVrijemeKreiranja(vrijemeKreiranja);
        return dokumentRepository.saveAndFlush(dokument);
    }

    private static int pozicija(List<Dokument> dokumenti, Long id) {
        for (int i = 0; i < dokumenti.size(); i++) {
            if (id.equals(dokumenti.get(i).getId())) return i;
        }
        return -1;
    }
}
