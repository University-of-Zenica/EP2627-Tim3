
package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.PartnerRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:as2integrationtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "as2.poll-interval-ms=3600000",
        "as2.mdn-timeout-seconds=3600"
})
class As2BridgeServiceIntegrationTest {

    private static final Path TEST_ROOT;

    static {
        try {
            TEST_ROOT = Files.createTempDirectory("as2-integration-test-");
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void as2FolderProperties(DynamicPropertyRegistry registry) {
        registry.add("as2.folders.outbox",
                () -> TEST_ROOT.resolve("outbox").toString());
        registry.add("as2.folders.sent",
                () -> TEST_ROOT.resolve("sent").toString());
        registry.add("as2.folders.mdn",
                () -> TEST_ROOT.resolve("mdn").toString());
        registry.add("as2.folders.error",
                () -> TEST_ROOT.resolve("error").toString());
        registry.add("as2.folders.processed",
                () -> TEST_ROOT.resolve("processed").toString());
        registry.add("as2.folders.mdn-processed",
                () -> TEST_ROOT.resolve("processed/mdn").toString());
        registry.add("as2.folders.error-processed",
                () -> TEST_ROOT.resolve("processed/error").toString());
        registry.add("as2.folders.partner-b-inbox",
                () -> TEST_ROOT.resolve("partner-b-inbox").toString());
    }

    @Autowired
    private As2BridgeService as2BridgeService;

    @Autowired
    private RazmjenaRepository razmjenaRepository;

    @Autowired
    private DokumentRepository dokumentRepository;

    @Autowired
    private PartnerRepository partnerRepository;

    private Partner partnerA;
    private Partner partnerB;

    @BeforeEach
    void pripremiTest() throws IOException {
        razmjenaRepository.deleteAll();
        dokumentRepository.deleteAll();
        partnerRepository.deleteAll();

        try (var paths = Files.walk(TEST_ROOT)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                if (!path.equals(TEST_ROOT)) {
                    Files.deleteIfExists(path);
                }
            }
        }

        Files.createDirectories(TEST_ROOT.resolve("mdn"));
        Files.createDirectories(TEST_ROOT.resolve("sent"));
        Files.createDirectories(TEST_ROOT.resolve("error"));
        Files.createDirectories(TEST_ROOT.resolve("partner-b-inbox"));

        partnerA = partnerRepository.save(
                new Partner("Partner A", "PartnerA_OID", "a@test.ba", true));

        partnerB = partnerRepository.save(
                new Partner("Partner B", "PartnerB_OID", "b@test.ba", false));
    }

    @Test
    void uspjesanMdnPotvrdjujeRazmjenu() throws IOException {
        String trackingId = "123-456";
        String fileName = "PartnerA-PartnerB-" + trackingId + ".mdn";

        Razmjena razmjena = kreirajRazmjenu(trackingId);

        String mdn = """
                Original-Message-ID: <test-123456@partner-a>
                Disposition: automatic-action/MDN-sent-automatically; processed
                Received-content-MIC: abc123=, sha-256
                """;

        Files.writeString(
                TEST_ROOT.resolve("mdn").resolve(fileName),
                mdn,
                StandardCharsets.UTF_8
        );

        as2BridgeService.pratiOpenAs2();

        Razmjena rezultat = razmjenaRepository.findById(razmjena.getId())
                .orElseThrow();

        assertEquals(
                StatusRazmjene.POTVRDJENO_MDN,
                rezultat.getStatus(),
                "Uspješan MDN mora potvrditi razmjenu."
        );

        assertEquals(
                StatusRazmjene.POTVRDJENO_MDN,
                rezultat.getDokument().getStatus()
        );

        assertNotNull(rezultat.getVrijemeMdn());
        assertNotNull(rezultat.getMdnFingerprint());
        assertEquals(
                "automatic-action/MDN-sent-automatically; processed",
                rezultat.getMdnDisposition()
        );

        assertTrue(
                Files.exists(TEST_ROOT.resolve("processed/mdn").resolve(fileName)),
                "Obrađeni MDN mora biti premješten u arhivski folder."
        );

        assertFalse(
                Files.exists(TEST_ROOT.resolve("mdn").resolve(fileName)),
                "MDN više ne smije biti u ulaznom folderu."
        );
    }

    @Test
    void neuspjesanMdnOdbijaRazmjenu() throws IOException {
        String trackingId = "789-101";
        String fileName = "PartnerA-PartnerB-" + trackingId + ".mdn";

        Razmjena razmjena = kreirajRazmjenu(trackingId);

        String mdn = """
                Original-Message-ID: <test-789101@partner-a>
                Disposition: automatic-action/MDN-sent-automatically; failed
                """;

        Files.writeString(
                TEST_ROOT.resolve("mdn").resolve(fileName),
                mdn,
                StandardCharsets.UTF_8
        );

        as2BridgeService.pratiOpenAs2();

        Razmjena rezultat = razmjenaRepository.findById(razmjena.getId())
                .orElseThrow();

        assertEquals(
                StatusRazmjene.ODBIJENO,
                rezultat.getStatus(),
                "Neuspješan MDN mora odbiti razmjenu."
        );

        assertEquals(
                StatusRazmjene.ODBIJENO,
                rezultat.getDokument().getStatus()
        );

        assertNotNull(rezultat.getVrijemeMdn());
        assertNotNull(rezultat.getMdnFingerprint());

        assertTrue(
                Files.exists(TEST_ROOT.resolve("processed/mdn").resolve(fileName)),
                "I neuspješan MDN mora biti arhiviran nakon obrade."
        );

        assertFalse(
                Files.exists(TEST_ROOT.resolve("mdn").resolve(fileName)),
                "Neuspješan MDN ne smije ostati u ulaznom folderu."
        );
    }

    private Razmjena kreirajRazmjenu(String trackingId) {
        Dokument dokument = new Dokument();
        dokument.setTip(TipDokumenta.NARUDZBA);
        dokument.setBrojDokumenta("TEST-" + trackingId);
        dokument.setDatumDokumenta(LocalDate.now());
        dokument.setPosiljalac(partnerA);
        dokument.setPrimalac(partnerB);
        dokument.setStatus(StatusRazmjene.POSLANO);
        dokument.setVrijemeKreiranja(LocalDateTime.now());

        dokument = dokumentRepository.save(dokument);

        Razmjena razmjena = new Razmjena(
                trackingId,
                dokument,
                StatusRazmjene.POSLANO,
                1,
                LocalDateTime.now()
        );

        return razmjenaRepository.save(razmjena);
    }
}
