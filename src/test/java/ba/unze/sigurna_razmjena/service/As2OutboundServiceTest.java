package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.Stavka;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class As2OutboundServiceTest {

    @TempDir
    Path tempDir;

    private final XmlDokumentService xmlDokumentService = new XmlDokumentService();

    private Dokument kreirajValidanDokument(Long id) {
        Partner posiljalac = new Partner("Partner A d.o.o.", "PartnerA_OID", "a@test.ba", true);
        posiljalac.setId(1L);
        Partner primalac = new Partner("Partner B d.o.o.", "PartnerB_OID", "b@test.ba", false);
        primalac.setId(2L);

        Dokument dokument = new Dokument();
        dokument.setId(id);
        dokument.setTip(TipDokumenta.NARUDZBA);
        dokument.setBrojDokumenta("NAR-2026-" + id);
        dokument.setDatumDokumenta(LocalDate.of(2026, 12, 10));
        dokument.setPosiljalac(posiljalac);
        dokument.setPrimalac(primalac);
        dokument.setValuta("BAM");
        dokument.setStatus(StatusRazmjene.KREIRANO);
        dokument.dodajStavku(new Stavka("Testni artikal", 2, new BigDecimal("25.00")));
        dokument.setXmlSadrzaj(xmlDokumentService.generisiIValidirajXml(dokument));
        return dokument;
    }

    @Test
    void posalji_piseOdabraniXmlUTempOutboxIPostavljaStatusPoslano() throws Exception {
        DokumentRepository dokumentRepository = mock(DokumentRepository.class);
        RazmjenaRepository razmjenaRepository = mock(RazmjenaRepository.class);
        Dokument dokument = kreirajValidanDokument(57L);

        when(dokumentRepository.findById(57L)).thenReturn(Optional.of(dokument));
        when(razmjenaRepository.existsByStatus(StatusRazmjene.POSLANO)).thenReturn(false);
        when(razmjenaRepository.countByDokument_Id(57L)).thenReturn(0L);
        when(razmjenaRepository.save(any(Razmjena.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        As2OutboundService service = new As2OutboundService(
                dokumentRepository, razmjenaRepository, xmlDokumentService, tempDir.toString());

        Razmjena razmjena = service.posalji(57L);

        Path poslaniXml = tempDir.resolve("PartnerA-PartnerB-57-1.xml");
        assertTrue(Files.exists(poslaniXml));
        assertEquals(dokument.getXmlSadrzaj(), Files.readString(poslaniXml));
        assertFalse(Files.exists(tempDir.resolve("PartnerA-PartnerB-57-1.xml.part")));
        assertEquals(StatusRazmjene.POSLANO, dokument.getStatus());
        assertEquals(StatusRazmjene.POSLANO, razmjena.getStatus());
        assertNotNull(razmjena.getVrijemeSlanja());
        assertEquals("57-1", razmjena.getTrackingId());
    }

    @Test
    void posalji_odbijaNevalidanXmlPrijeUpisaUOutbox() {
        DokumentRepository dokumentRepository = mock(DokumentRepository.class);
        RazmjenaRepository razmjenaRepository = mock(RazmjenaRepository.class);
        Dokument dokument = kreirajValidanDokument(58L);
        dokument.setXmlSadrzaj("<Dokument tip=\"POGRESAN_TIP\"/>");

        when(dokumentRepository.findById(58L)).thenReturn(Optional.of(dokument));
        when(razmjenaRepository.existsByStatus(StatusRazmjene.POSLANO)).thenReturn(false);

        As2OutboundService service = new As2OutboundService(
                dokumentRepository, razmjenaRepository, xmlDokumentService, tempDir.toString());

        assertThrows(XmlValidacijaException.class, () -> service.posalji(58L));
        assertFalse(Files.exists(tempDir.resolve("PartnerA-PartnerB-58-1.xml")));
        verify(razmjenaRepository, never()).save(any());
    }

    @Test
    void posalji_odbijaNepoznatogAs2PartneraPrijeUpisaUOutbox() {
        DokumentRepository dokumentRepository = mock(DokumentRepository.class);
        RazmjenaRepository razmjenaRepository = mock(RazmjenaRepository.class);
        Dokument dokument = kreirajValidanDokument(61L);
        Partner nepoznati = new Partner("Nepoznati d.o.o.", "NepoznatPartner_OID", "x@test.ba", false);
        nepoznati.setId(99L);
        dokument.setPrimalac(nepoznati);
        dokument.setXmlSadrzaj(xmlDokumentService.generisiIValidirajXml(dokument));

        when(dokumentRepository.findById(61L)).thenReturn(Optional.of(dokument));
        when(razmjenaRepository.existsByStatus(StatusRazmjene.POSLANO)).thenReturn(false);

        As2OutboundService service = new As2OutboundService(
                dokumentRepository, razmjenaRepository, xmlDokumentService, tempDir.toString());

        XmlValidacijaException ex = assertThrows(XmlValidacijaException.class, () -> service.posalji(61L));
        assertTrue(ex.getMessage().contains("Nepoznat"));
        assertFalse(Files.exists(tempDir.resolve("PartnerA-PartnerB-61-1.xml")));
        verify(razmjenaRepository, never()).save(any());
    }

    @Test
    void posalji_zabranjujeDuploSlanjeIstogDokumentaDokJeUObradi() {
        DokumentRepository dokumentRepository = mock(DokumentRepository.class);
        RazmjenaRepository razmjenaRepository = mock(RazmjenaRepository.class);
        Dokument dokument = kreirajValidanDokument(59L);
        dokument.setStatus(StatusRazmjene.POSLANO);

        when(dokumentRepository.findById(59L)).thenReturn(Optional.of(dokument));

        As2OutboundService service = new As2OutboundService(
                dokumentRepository, razmjenaRepository, xmlDokumentService, tempDir.toString());

        assertThrows(IllegalStateException.class, () -> service.posalji(59L));
        verify(razmjenaRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = StatusRazmjene.class, names = {"GRESKA", "ODBIJENO", "ISTEKLO"})
    void ponovi_stvaraNoviPokusajZaNeuspjeluRazmjenu(StatusRazmjene status) throws Exception {
        DokumentRepository dokumentRepository = mock(DokumentRepository.class);
        RazmjenaRepository razmjenaRepository = mock(RazmjenaRepository.class);
        Dokument dokument = kreirajValidanDokument(60L);
        dokument.setStatus(status);
        when(dokumentRepository.findById(60L)).thenReturn(Optional.of(dokument));
        when(razmjenaRepository.countByDokument_Id(60L)).thenReturn(2L);
        when(razmjenaRepository.save(any(Razmjena.class))).thenAnswer(i -> i.getArgument(0));

        var service = new As2OutboundService(dokumentRepository, razmjenaRepository, xmlDokumentService, tempDir.toString());
        Razmjena novi = service.ponovi(60L);

        assertEquals(3, novi.getBrojPokusaja());
        assertEquals("60-3", novi.getTrackingId());
        assertTrue(Files.exists(tempDir.resolve("PartnerA-PartnerB-60-3.xml")));
        assertEquals(StatusRazmjene.POSLANO, novi.getStatus());
    }

    @Test
    void ponovi_odbijaDokumentKojiNijeNeuspjesan() {
        DokumentRepository dokumentRepository = mock(DokumentRepository.class);
        RazmjenaRepository razmjenaRepository = mock(RazmjenaRepository.class);
        when(dokumentRepository.findById(61L)).thenReturn(Optional.of(kreirajValidanDokument(61L)));
        var service = new As2OutboundService(dokumentRepository, razmjenaRepository, xmlDokumentService, tempDir.toString());
        assertThrows(IllegalStateException.class, () -> service.ponovi(61L));
        verify(razmjenaRepository, never()).save(any());
    }
}
