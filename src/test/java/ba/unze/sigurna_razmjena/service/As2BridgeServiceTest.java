
package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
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
    private Razmjena razmjena;
    private Dokument dokument;
    private Path mdnFolder;
    private Path processedFolder;
    private As2BridgeService service;

    @BeforeEach
    void setUp() {
        razmjenaRepository = mock(RazmjenaRepository.class);
        primljeniDokumentRepository = mock(PrimljeniDokumentRepository.class);

        XmlDokumentService xmlDokumentService = mock(XmlDokumentService.class);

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
        processedFolder = tempDir.resolve("processed").resolve("mdn");

        service = new As2BridgeService(
                razmjenaRepository,
                primljeniDokumentRepository,
                tempDir.resolve("sent").toString(),
                mdnFolder.toString(),
                tempDir.resolve("error").toString(),
                processedFolder.toString(),
                tempDir.resolve("processed").resolve("error").toString(),
                tempDir.resolve("partner-b-inbox").toString(),
                "PartnerA_OID",
                120L,
                xmlDokumentService
        );
    }

    @Test
    void processesPositiveMdnAndArchivesTheOriginalMessage() throws Exception {
        Path mdnFile = writeMdn("PartnerA-PartnerB-42-1.mdn", POSITIVE_MDN);

        when(razmjenaRepository.findFirstByTrackingId("42-1"))
                .thenReturn(Optional.of(razmjena));

        service.pratiOpenAs2();

        assertEquals("<as2-42-1@example.test>", razmjena.getMessageId());
        assertEquals(
                "automatic-action/MDN-sent-automatically; processed",
                razmjena.getMdnDisposition()
        );
        assertEquals("abc123=, SHA-256", razmjena.getMdnMic());
        assertEquals(StatusRazmjene.POTVRDJENO_MDN, razmjena.getStatus());
        assertNotNull(razmjena.getVrijemeMdn());
        assertEquals(64, razmjena.getMdnFingerprint().length());
        assertEquals(StatusRazmjene.POTVRDJENO_MDN, dokument.getStatus());

        verify(razmjenaRepository).save(razmjena);

        Path archived = processedFolder.resolve(mdnFile.getFileName());

        assertTrue(Files.exists(archived));
        assertEquals(POSITIVE_MDN, Files.readString(archived));
    }

    @Test
    void archivesDuplicateMdnWithoutUpdatingExchangeTwice() throws Exception {
        String fileName = "PartnerA-PartnerB-42-1.mdn";

        Path original = writeMdn(fileName, POSITIVE_MDN);

        when(razmjenaRepository.findFirstByTrackingId("42-1"))
                .thenReturn(Optional.of(razmjena));

        when(razmjenaRepository.existsByMdnFingerprint(anyString()))
                .thenReturn(false, true);

        service.pratiOpenAs2();

        Path duplicate = writeMdn(fileName, POSITIVE_MDN);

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

        Path mdnFile = writeMdn("openas2-generated-message-id.mdn", unknownMdn);

        service.pratiOpenAs2();

        assertTrue(Files.exists(mdnFile), "unmatched MDN remains available for a later retry");

        verify(razmjenaRepository, never())
                .findAllByStatus(StatusRazmjene.POSLANO);

        verify(razmjenaRepository, never())
                .save(any(Razmjena.class));
    }

    @Test
    void mapsNegativeDispositionToRejectedStatus() throws Exception {
        String negativeMdn =
                "Original-Message-ID: <as2-42-1@example.test>\r\n" +
                        "Disposition: automatic-action/MDN-sent-automatically; failed\r\n" +
                        "Received-content-MIC: abc123=, SHA-256\r\n";

        writeMdn("PartnerA-PartnerB-42-1.mdn", negativeMdn);

        when(razmjenaRepository.findFirstByTrackingId("42-1"))
                .thenReturn(Optional.of(razmjena));

        service.pratiOpenAs2();

        assertEquals(StatusRazmjene.ODBIJENO, razmjena.getStatus());
        assertEquals(StatusRazmjene.ODBIJENO, dokument.getStatus());

        verify(razmjenaRepository).save(razmjena);
    }

    private Path writeMdn(String fileName, String contents) throws Exception {
        Files.createDirectories(mdnFolder);

        Path file = mdnFolder.resolve(fileName);
        Files.writeString(file, contents);

        return file;
    }
}
