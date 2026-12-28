package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.PrimljeniDokument;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.repository.PrimljeniDokumentRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class As2BridgeServiceTest {

    private static final String POSITIVE_MDN =
            "Original-Message-ID: <as2-42-1@example.test>\r\n" +
                    "Disposition: automatic-action/MDN-sent-automatically; processed\r\n" +
                    "Received-content-MIC: abc123=, SHA-256\r\n";

    @TempDir
    Path tempDir;

    private RazmjenaRepository razmjenaRepository;
    private PrimljeniDokumentRepository primljeniDokumentRepository;
    private XmlDokumentService xmlDokumentService;
    private Razmjena razmjena;
    private Dokument dokument;
    private Path mdnFolder;
    private Path errorFolder;
    private Path processedFolder;
    private Path errorProcessedFolder;
    private Path partnerBInbox;
    private As2BridgeService service;

    @BeforeEach
    void setUp() {
        razmjenaRepository = mock(RazmjenaRepository.class);
        primljeniDokumentRepository = mock(PrimljeniDokumentRepository.class);
        xmlDokumentService = mock(XmlDokumentService.class);

        dokument = new Dokument();
        razmjena = new Razmjena(
                "42-1",
                dokument,
                StatusRazmjene.POSLANO,
                1,
                LocalDateTime.now()
        );

        when(razmjenaRepository.findByStatusAndVrijemeSlanjaBefore(eq(StatusRazmjene.POSLANO), any()))
                .thenReturn(List.of());
        when(razmjenaRepository.findFirstByMessageId(anyString()))
                .thenReturn(Optional.empty());
        when(razmjenaRepository.existsByMdnFingerprint(anyString()))
                .thenReturn(false);

        mdnFolder = tempDir.resolve("mdn");
        errorFolder = tempDir.resolve("error");
        processedFolder = tempDir.resolve("processed").resolve("mdn");
        errorProcessedFolder = tempDir.resolve("processed").resolve("error");
        partnerBInbox = tempDir.resolve("partner-b-inbox");

        service = new As2BridgeService(
                razmjenaRepository,
                primljeniDokumentRepository,
                tempDir.resolve("sent").toString(),
                mdnFolder.toString(),
                errorFolder.toString(),
                processedFolder.toString(),
                errorProcessedFolder.toString(),
                partnerBInbox.toString(),
                "PartnerA_OID",
                120L,
                xmlDokumentService
        );
    }

    @Test
    void processesPositiveMdnAndArchivesTheOriginalMessage() throws Exception {
        Path mdnFile = writeFile(mdnFolder, "PartnerA-PartnerB-42-1.mdn", POSITIVE_MDN);

        when(razmjenaRepository.findFirstByTrackingId("42-1"))
                .thenReturn(Optional.of(razmjena));

        service.pratiOpenAs2();

        assertEquals("<as2-42-1@example.test>", razmjena.getMessageId());
        assertEquals("automatic-action/MDN-sent-automatically; processed", razmjena.getMdnDisposition());
        assertEquals("abc123=, SHA-256", razmjena.getMdnMic());
        assertEquals(StatusRazmjene.POTVRDJENO_MDN, razmjena.getStatus());
        assertNotNull(razmjena.getVrijemeMdn());
        assertEquals(64, razmjena.getMdnFingerprint().length());
        assertNull(razmjena.getKodGreske());
        assertNull(razmjena.getOpisGreske());
        assertNull(razmjena.getVrijemeGreske());
        assertEquals(StatusRazmjene.POTVRDJENO_MDN, dokument.getStatus());

        verify(razmjenaRepository).save(razmjena);

        Path archived = processedFolder.resolve(mdnFile.getFileName());
        assertTrue(Files.exists(archived));
        assertEquals(POSITIVE_MDN, Files.readString(archived));
    }

    @Test
    void archivesDuplicateMdnWithoutUpdatingExchangeTwice() throws Exception {
        String fileName = "PartnerA-PartnerB-42-1.mdn";
        Path original = writeFile(mdnFolder, fileName, POSITIVE_MDN);

        when(razmjenaRepository.findFirstByTrackingId("42-1"))
                .thenReturn(Optional.of(razmjena));
        when(razmjenaRepository.existsByMdnFingerprint(anyString()))
                .thenReturn(false, true);

        service.pratiOpenAs2();

        Path duplicate = writeFile(mdnFolder, fileName, POSITIVE_MDN);

        service.pratiOpenAs2();

        verify(razmjenaRepository, times(1)).save(razmjena);
        verify(razmjenaRepository, times(2)).existsByMdnFingerprint(anyString());

        assertTrue(Files.exists(processedFolder.resolve(fileName)));
        assertTrue(Files.exists(processedFolder.resolve("duplicates").resolve(fileName)));
        assertFalse(Files.exists(original));
        assertFalse(Files.exists(duplicate));
    }

    @Test
    void doesNotAssociateUnmatchedMdnWithTheOnlyPendingExchange() throws Exception {
        String unknownMdn =
                "Original-Message-ID: <unknown@example.test>\r\n" +
                        "Disposition: automatic-action/MDN-sent-automatically; processed\r\n";

        Path mdnFile = writeFile(mdnFolder, "openas2-generated-message-id.mdn", unknownMdn);

        service.pratiOpenAs2();

        assertTrue(Files.exists(mdnFile), "unmatched MDN remains available for a later retry");
        verify(razmjenaRepository, never()).findAllByStatus(StatusRazmjene.POSLANO);
        verify(razmjenaRepository, never()).save(any(Razmjena.class));
    }

    @Test
    void mapsNegativeDispositionToRejectedStatusWithErrorDetails() throws Exception {
        String negativeMdn =
                "Original-Message-ID: <as2-42-1@example.test>\r\n" +
                        "Disposition: automatic-action/MDN-sent-automatically; processed/error: authentication-failed\r\n" +
                        "Received-content-MIC: abc123=, SHA-256\r\n";

        writeFile(mdnFolder, "PartnerA-PartnerB-42-1.mdn", negativeMdn);

        when(razmjenaRepository.findFirstByTrackingId("42-1"))
                .thenReturn(Optional.of(razmjena));

        service.pratiOpenAs2();

        assertEquals(StatusRazmjene.ODBIJENO, razmjena.getStatus());
        assertEquals(StatusRazmjene.ODBIJENO, dokument.getStatus());
        assertEquals("AS2_POTVRDA_POTPIS", razmjena.getKodGreske());
        assertNotNull(razmjena.getOpisGreske());
        assertNotNull(razmjena.getVrijemeGreske());

        verify(razmjenaRepository).save(razmjena);
    }

    @Test
    void processesErrorFolderFileSetsGreskaStatusAndArchivesFile() throws Exception {
        Path nestedErrorDir = errorFolder.resolve("2026-12-25").resolve("PartnerB_OID");
        String fileName = "PartnerA-PartnerB-42-1.xml";
        Path errorFile = writeFile(nestedErrorDir, fileName, "<Dokument tip=\"NARUDZBA\"/>");

        when(razmjenaRepository.findFirstByTrackingId("42-1"))
                .thenReturn(Optional.of(razmjena));

        service.pratiOpenAs2();

        assertEquals(StatusRazmjene.GRESKA, razmjena.getStatus());
        assertEquals(StatusRazmjene.GRESKA, dokument.getStatus());
        assertEquals("AS2_SLANJE_NEUSPJESNO", razmjena.getKodGreske());
        assertNotNull(razmjena.getOpisGreske());
        assertNotNull(razmjena.getVrijemeGreske());
        assertFalse(Files.exists(errorFile));
        assertTrue(Files.exists(errorProcessedFolder.resolve(fileName)));

        verify(razmjenaRepository).save(razmjena);
    }

    @Test
    void marksExpiredPendingExchangesAsIstekloWithErrorMetadata() {
        when(razmjenaRepository.findByStatusAndVrijemeSlanjaBefore(eq(StatusRazmjene.POSLANO), any()))
                .thenReturn(List.of(razmjena));

        service.pratiOpenAs2();

        assertEquals(StatusRazmjene.ISTEKLO, razmjena.getStatus());
        assertEquals(StatusRazmjene.ISTEKLO, dokument.getStatus());
        assertEquals("AS2_MDN_ISTEKLO", razmjena.getKodGreske());
        assertTrue(razmjena.getOpisGreske().contains("120 s"));
        assertNotNull(razmjena.getVrijemeGreske());
        assertNotNull(razmjena.getVrijemeStatusa());

        verify(razmjenaRepository).save(razmjena);
    }

    @Test
    void importsInvalidXmlInPartnerBInboxWithValidationFailure() throws Exception {
        String invalidXml = "<Dokument tip=\"NEPOZNAT\"/>";
        writeFile(partnerBInbox, "PartnerA-PartnerB-99-1.xml", invalidXml);

        when(primljeniDokumentRepository.existsByFileKey("PartnerA-PartnerB-99-1.xml"))
                .thenReturn(false);
        doThrow(new XmlValidacijaException("XML ne zadovoljava XSD šemu.", List.of("Pogrešan tip")))
                .when(xmlDokumentService).validirajXml(invalidXml);

        service.pratiOpenAs2();

        verify(xmlDokumentService).validirajXml(invalidXml);
        verify(primljeniDokumentRepository).save(any(PrimljeniDokument.class));
    }

    private Path writeFile(Path dir, String fileName, String contents) throws Exception {
        Files.createDirectories(dir);
        Path file = dir.resolve(fileName);
        Files.writeString(file, contents);
        return file;
    }
}