package ba.unze.sigurna_razmjena.repository;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
class DokumentRepositoryTest {

    @Autowired
    private DokumentRepository dokumentRepository;

    @Autowired
    private PartnerRepository partnerRepository;

    @Test
    void findAllByOrderByVrijemeKreiranjaDesc_vracaStvarneDokumenteSortiraneNajnovijimPrvo() {
        Partner posiljalac = partnerRepository.save(
                new Partner("Partner A", "REPO_TEST_A", "a@example.test", true));
        Partner primalac = partnerRepository.save(
                new Partner("Partner B", "REPO_TEST_B", "b@example.test", false));

        Dokument stariji = dokument("NAR-REPO-OLD", posiljalac, primalac,
                LocalDateTime.of(2026, 12, 1, 9, 0));
        Dokument noviji = dokument("FAK-REPO-NEW", posiljalac, primalac,
                LocalDateTime.of(2026, 12, 2, 10, 30));
        dokumentRepository.saveAndFlush(stariji);
        dokumentRepository.saveAndFlush(noviji);

        List<Dokument> rezultat = dokumentRepository.findAllByOrderByVrijemeKreiranjaDesc();

        assertEquals(2, rezultat.size());
        assertEquals("FAK-REPO-NEW", rezultat.get(0).getBrojDokumenta());
        assertEquals("NAR-REPO-OLD", rezultat.get(1).getBrojDokumenta());
        assertEquals(StatusRazmjene.KREIRANO, rezultat.get(0).getStatus());
        assertNotNull(rezultat.get(0).getVrijemeKreiranja());
    }

    private static Dokument dokument(String broj, Partner posiljalac, Partner primalac,
                                     LocalDateTime vrijemeKreiranja) {
        Dokument dokument = new Dokument();
        dokument.setTip(broj.startsWith("FAK") ? TipDokumenta.FAKTURA : TipDokumenta.NARUDZBA);
        dokument.setBrojDokumenta(broj);
        dokument.setDatumDokumenta(LocalDate.of(2026, 12, 1));
        dokument.setPosiljalac(posiljalac);
        dokument.setPrimalac(primalac);
        dokument.setValuta("BAM");
        dokument.setStatus(StatusRazmjene.KREIRANO);
        dokument.setVrijemeKreiranja(vrijemeKreiranja);
        return dokument;
    }
}
