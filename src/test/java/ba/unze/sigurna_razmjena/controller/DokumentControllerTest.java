package ba.unze.sigurna_razmjena.controller;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.PartnerRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import ba.unze.sigurna_razmjena.service.XmlDokumentService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.task.scheduling.enabled=false"
})
@Transactional
class DokumentControllerTest {

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private PartnerRepository partnerRepository;

    @Autowired
    private DokumentRepository dokumentRepository;

    @Autowired
    private RazmjenaRepository razmjenaRepository;

    @Autowired
    private XmlDokumentService xmlDokumentService;

    private MockMvc mockMvc;
    private Partner partnerA;
    private Partner partnerB;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        partnerA = partnerRepository.findByAs2Id("PartnerA_OID").orElseThrow();
        partnerB = partnerRepository.findByAs2Id("PartnerB_OID").orElseThrow();
    }

    @Test
    void xmlSePreuzimaKaoDatoteka() throws Exception {
        Dokument dokument = dokumentRepository.findAll().getFirst();
        mockMvc.perform(get("/dokumenti/" + dokument.getId() + "/xml/preuzmi"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"dokument-" + dokument.getId() + ".xml\""))
                .andExpect(content().string(dokument.getXmlSadrzaj()));
    }


    @Test
    void prikaziFormu_vraca200() throws Exception {
        mockMvc.perform(get("/dokumenti/novi"))
                .andExpect(status().isOk())
                .andExpect(view().name("dokument-forma"))
                .andExpect(model().attributeExists("dokumentForm", "partneri", "tipovi"));
    }

    @Test
    void listaDokumenataPrikazujeH2PodatkeVrijemeKreiranjaISlanjeIzReda() throws Exception {
        mockMvc.perform(get("/dokumenti"))
                .andExpect(status().isOk())
                .andExpect(view().name("dokumenti"))
                .andExpect(model().attributeExists("dokumenti"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vrijeme kreiranja")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("btn-poslati")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("NAR-2026-0001")));
    }

    @Test
    void tc01_tc02_kreiranjeFaktureSViseStavkiCuvaDokumentIValidanXml() throws Exception {
        mockMvc.perform(post("/dokumenti/novi")
                        .param("tip", "FAKTURA")
                        .param("brojDokumenta", "FAK-2026-9001")
                        .param("datumDokumenta", "2026-12-06")
                        .param("valuta", "BAM")
                        .param("posiljalacId", partnerA.getId().toString())
                        .param("primalacId", partnerB.getId().toString())
                        .param("stavke[0].naziv", "Licenca")
                        .param("stavke[0].kolicina", "2")
                        .param("stavke[0].jedinicnaCijena", "150.00")
                        .param("stavke[1].naziv", "Podrška")
                        .param("stavke[1].kolicina", "3")
                        .param("stavke[1].jedinicnaCijena", "50.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/dokumenti/*"));

        Dokument sacuvani = dokumentRepository.findAll().stream()
                .filter(d -> "FAK-2026-9001".equals(d.getBrojDokumenta()))
                .findFirst()
                .orElseThrow();

        assertEquals(0, new BigDecimal("451.50").compareTo(sacuvani.getUkupanIznos()));
        assertEquals(2, sacuvani.getStavke().size());
        assertTrue(xmlDokumentService.jeValidanXml(sacuvani.getXmlSadrzaj()));
    }

    @Test
    void tc03_tc04_nevalidanUnosOstajeNaFormiINeCuvaUBazi() throws Exception {
        long brojPrije = dokumentRepository.count();

        mockMvc.perform(post("/dokumenti/novi")
                        .param("tip", "NARUDZBA")
                        .param("brojDokumenta", "")
                        .param("datumDokumenta", "neispravan-datum")
                        .param("valuta", "BAM")
                        .param("posiljalacId", partnerA.getId().toString())
                        .param("primalacId", partnerB.getId().toString())
                        .param("stavke[0].naziv", "")
                        .param("stavke[0].kolicina", "0")
                        .param("stavke[0].jedinicnaCijena", "-10"))
                .andExpect(status().isOk())
                .andExpect(view().name("dokument-forma"))
                .andExpect(model().attributeHasFieldErrors("dokumentForm",
                        "brojDokumenta", "datumDokumenta",
                        "stavke[0].naziv", "stavke[0].kolicina", "stavke[0].jedinicnaCijena"));

        assertEquals(brojPrije, dokumentRepository.count());
    }

    @Test
    void tc05_ponovljenBrojDokumentaSeOdbija() throws Exception {
        long brojPrije = dokumentRepository.count();

        mockMvc.perform(post("/dokumenti/novi")
                        .param("tip", "NARUDZBA")
                        .param("brojDokumenta", "NAR-2026-0001")
                        .param("datumDokumenta", "2026-12-06")
                        .param("valuta", "BAM")
                        .param("posiljalacId", partnerA.getId().toString())
                        .param("primalacId", partnerB.getId().toString())
                        .param("stavke[0].naziv", "Papir")
                        .param("stavke[0].kolicina", "1")
                        .param("stavke[0].jedinicnaCijena", "10.00"))
                .andExpect(status().isOk())
                .andExpect(view().name("dokument-forma"))
                .andExpect(model().attributeHasFieldErrors("dokumentForm", "brojDokumenta"));

        assertEquals(brojPrije, dokumentRepository.count());
    }

    @Test
    void tc07_detaljDokumentaPrikazujeDokumentIPartnera() throws Exception {
        var dokumenti = dokumentRepository.findAll();
        assertFalse(dokumenti.isEmpty());
        for (Dokument postojeci : dokumenti) {
            String escapedXml = postojeci.getXmlSadrzaj()
                    .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    .replace("\"", "&quot;");
            mockMvc.perform(get("/dokumenti/" + postojeci.getId()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("dokument-detalj"))
                    .andExpect(model().attributeExists("dokument", "statusnaHistorija"))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("Historija statusa")))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("Generisani XML")))
                    .andExpect(content().string(org.hamcrest.Matchers.containsString(escapedXml)));
        }
    }

    @Test
    void detaljDokumentaPrikazujeSlanjeIZavrsniMdnStatus() throws Exception {
        Dokument dokument = dokumentRepository.findAll().getFirst();
        Razmjena pokusaj = new Razmjena("" + dokument.getId() + "-1", dokument,
                StatusRazmjene.POTVRDJENO_MDN, 1, LocalDateTime.of(2026, 12, 10, 10, 0));
        pokusaj.setVrijemeStatusa(LocalDateTime.of(2026, 12, 10, 10, 0, 3));
        pokusaj.setMdnDisposition("automatic-action/MDN-sent-automatically; processed");
        razmjenaRepository.saveAndFlush(pokusaj);

        mockMvc.perform(get("/dokumenti/" + dokument.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Poslano")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Potvrđeno (MDN)")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("automatic-action/MDN-sent-automatically; processed")));
    }
}
