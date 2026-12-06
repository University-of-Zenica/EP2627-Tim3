package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.Stavka;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class XmlDokumentServiceTest {

    private final XmlDokumentService xmlService = new XmlDokumentService();

    @Test
    void generisiIValidirajXml_zaValidnuNarudzbuProlaziXsd() {
        Dokument dokument = kreirajTestDokument(TipDokumenta.NARUDZBA, "NAR-2026-1001");
        dokument.dodajStavku(new Stavka("Papir A4", 10, new BigDecimal("9.50")));
        dokument.dodajStavku(new Stavka("Toner", 2, new BigDecimal("120.00")));

        String xml = xmlService.generisiIValidirajXml(dokument);

        assertTrue(xml.contains("tip=\"NARUDZBA\""));
        assertTrue(xml.contains("<BrojDokumenta>NAR-2026-1001</BrojDokumenta>"));
        assertTrue(xml.contains("<UkupanIznos>335.00</UkupanIznos>"));
        assertTrue(xmlService.jeValidanXml(xml));
    }

    @Test
    void generisiIValidirajXml_zaValidnuFakturuProlaziXsd() {
        Dokument dokument = kreirajTestDokument(TipDokumenta.FAKTURA, "FAK-2026-1001");
        dokument.dodajStavku(new Stavka("Usluga održavanja", 1, new BigDecimal("850.00")));

        String xml = xmlService.generisiIValidirajXml(dokument);

        assertTrue(xml.contains("tip=\"FAKTURA\""));
        assertTrue(xml.contains("<UkupanIznos>850.00</UkupanIznos>"));
    }

    @Test
    void validirajXml_validanPrimjerIzResursaProlazi() throws IOException {
        String xml = ucitajResurs("/xml-primjeri/validna-narudzba.xml");
        assertDoesNotThrow(() -> xmlService.validirajXml(xml));
    }

    @Test
    void validirajXml_validnaFakturaIzResursaProlazi() throws IOException {
        String xml = ucitajResurs("/xml-primjeri/validna-faktura.xml");
        assertDoesNotThrow(() -> xmlService.validirajXml(xml));
    }

    @Test
    void validirajXml_odbijaNedostajuciBrojDokumenta() throws IOException {
        String xml = ucitajResurs("/xml-primjeri/nevalidan-nedostaje-broj.xml");
        XmlValidacijaException ex = assertThrows(XmlValidacijaException.class,
                () -> xmlService.validirajXml(xml));
        assertFalse(ex.getGreske().isEmpty());
    }

    @Test
    void validirajXml_odbijaPogresanTipDokumenta() throws IOException {
        String xml = ucitajResurs("/xml-primjeri/nevalidan-pogresan-tip.xml");
        assertThrows(XmlValidacijaException.class, () -> xmlService.validirajXml(xml));
    }

    @Test
    void validirajXml_odbijaKolicinuNula() throws IOException {
        String xml = ucitajResurs("/xml-primjeri/nevalidan-kolicina-nula.xml");
        assertThrows(XmlValidacijaException.class, () -> xmlService.validirajXml(xml));
    }

    @Test
    void validirajXml_odbijaMalformiranXml() {
        assertThrows(XmlValidacijaException.class,
                () -> xmlService.validirajXml("<Dokument><Zaglavlje></Dokument>"));
    }

    private Dokument kreirajTestDokument(TipDokumenta tip, String broj) {
        Dokument d = new Dokument();
        d.setTip(tip);
        d.setBrojDokumenta(broj);
        d.setDatumDokumenta(LocalDate.of(2026, 12, 6));
        d.setValuta("BAM");
        d.setPosiljalac(new Partner("Partner A d.o.o.", "PartnerA_OID", "a@test.ba", true));
        d.setPrimalac(new Partner("Partner B d.o.o.", "PartnerB_OID", "b@test.ba", false));
        return d;
    }

    private String ucitajResurs(String putanja) throws IOException {
        try (InputStream is = getClass().getResourceAsStream(putanja)) {
            assertNotNull(is, "Testni fajl nije pronađen: " + putanja);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}