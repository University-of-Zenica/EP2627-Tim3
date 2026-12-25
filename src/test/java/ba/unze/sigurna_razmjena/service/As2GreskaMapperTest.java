package ba.unze.sigurna_razmjena.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class As2GreskaMapperTest {

    private final As2GreskaMapper mapper = new As2GreskaMapper();

    @Test
    void jePozitivanMdnDisposition_razlikujeUspjehOdGreske() {
        assertTrue(mapper.jePozitivanMdnDisposition(
                "automatic-action/MDN-sent-automatically; processed"));
        assertFalse(mapper.jePozitivanMdnDisposition(
                "automatic-action/MDN-sent-automatically; processed/error: authentication-failed"));
        assertFalse(mapper.jePozitivanMdnDisposition(
                "automatic-action/MDN-sent-automatically; processed/error: decryption-failed"));
        assertFalse(mapper.jePozitivanMdnDisposition(
                "automatic-action/MDN-sent-automatically; failed"));
        assertFalse(mapper.jePozitivanMdnDisposition("   "));
        assertFalse(mapper.jePozitivanMdnDisposition(null));
    }

    @Test
    void mapirajNegativanMdn_prepoznajeKriptografskeIPartnerskeGreske() {
        var potpis = mapper.mapirajNegativanMdn(
                "automatic-action/MDN-sent-automatically; processed/error: authentication-failed", "");
        assertEquals("AS2_POTVRDA_POTPIS", potpis.kod());
        assertTrue(potpis.opis().toLowerCase().contains("potpis"));

        var dekripcija = mapper.mapirajNegativanMdn(
                "automatic-action/MDN-sent-automatically; processed/error: decryption-failed", "");
        assertEquals("AS2_DEKRIPCIJA", dekripcija.kod());

        var integritet = mapper.mapirajNegativanMdn(
                "automatic-action/MDN-sent-automatically; processed/error: integrity-check-failed", "");
        assertEquals("AS2_INTEGRITET", integritet.kod());

        var partner = mapper.mapirajNegativanMdn(
                "automatic-action/MDN-sent-automatically; failed", "Unknown partnership for AS2-From");
        assertEquals("AS2_NEPOZNAT_PARTNER", partner.kod());
    }

    @Test
    void mapirajErrorFolder_prepoznajeNedostupnostCertifikatXmlITehnickuGresku() {
        var nedostupan = mapper.mapirajErrorFolder(
                "java.net.ConnectException: Connection refused: connect", "PartnerA-PartnerB-1-1.xml");
        assertEquals("AS2_PARTNER_NEDOSTUPAN", nedostupan.kod());

        var cert = mapper.mapirajErrorFolder(
                "CMSException: Certificate signature verification failed", "PartnerA-PartnerB-1-1.xml");
        assertEquals("AS2_CERTIFIKAT_GRESKA", cert.kod());

        var xmlPayload = mapper.mapirajErrorFolder(
                "<?xml version=\"1.0\"?><Dokument tip=\"NARUDZBA\"/>", "PartnerA-PartnerB-5-1.xml");
        assertEquals("AS2_SLANJE_NEUSPJESNO", xmlPayload.kod());
        assertTrue(xmlPayload.opis().contains("PartnerA-PartnerB-5-1.xml"));
        assertFalse(xmlPayload.opis().contains("<Dokument"));

        var prazan = mapper.mapirajErrorFolder("   ", "PartnerA-PartnerB-6-1.xml");
        assertEquals("AS2_ERROR_FOLDER", prazan.kod());
    }

    @Test
    void mapirajIstekMdn_ukljucujeRokURazumljivojPoruci() {
        var istek = mapper.mapirajIstekMdn(120);
        assertEquals("AS2_MDN_ISTEKLO", istek.kod());
        assertTrue(istek.opis().contains("120 s"));
    }
}