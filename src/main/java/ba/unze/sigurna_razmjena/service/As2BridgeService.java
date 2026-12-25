package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.PrimljeniDokument;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.repository.PrimljeniDokumentRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class As2BridgeService {

    private static final Logger log = LoggerFactory.getLogger(As2BridgeService.class);

    private static final Pattern ORIGINAL_MESSAGE_ID = Pattern.compile(
            "(?im)^(?:Original-Message-ID|ORIGINAL_MESSAGE_ID)\\s*:\\s*(.+?)\\s*$");

    private static final Pattern DISPOSITION = Pattern.compile(
            "(?im)^(?:Disposition|DISPOSITION)\\s*:\\s*(.+?)\\s*$");

    private static final Pattern MIC = Pattern.compile(
            "(?im)^(?:Received-content-MIC|MIC)\\s*:\\s*(.+?)\\s*$");

    private static final Pattern TRACKING_ID_IN_FILENAME = Pattern.compile(
            "PartnerA-PartnerB-(\\d+-\\d+)", Pattern.CASE_INSENSITIVE);

    private final RazmjenaRepository razmjenaRepository;
    private final PrimljeniDokumentRepository primljeniDokumentRepository;

    private final Path sent;
    private final Path mdn;
    private final Path error;
    private final Path mdnProcessed;
    private final Path errorProcessed;
    private final Path partnerBInbox;

    private final long mdnTimeoutSeconds;
    private final String partnerAAs2Id;

    private final XmlDokumentService xmlDokumentService;
    private final As2GreskaMapper greskaMapper;

    public As2BridgeService(
            RazmjenaRepository razmjenaRepository,
            PrimljeniDokumentRepository primljeniDokumentRepository,
            String sent,
            String mdn,
            String error,
            String mdnProcessed,
            String errorProcessed,
            String partnerBInbox,
            String partnerAAs2Id,
            long mdnTimeoutSeconds,
            XmlDokumentService xmlDokumentService) {
        this(razmjenaRepository, primljeniDokumentRepository, sent, mdn, error,
                mdnProcessed, errorProcessed, partnerBInbox, partnerAAs2Id,
                mdnTimeoutSeconds, xmlDokumentService, new As2GreskaMapper());
    }

    @Autowired
    public As2BridgeService(
            RazmjenaRepository razmjenaRepository,
            PrimljeniDokumentRepository primljeniDokumentRepository,
            @Value("${as2.folders.sent}") String sent,
            @Value("${as2.folders.mdn}") String mdn,
            @Value("${as2.folders.error}") String error,
            @Value("${as2.folders.mdn-processed}") String mdnProcessed,
            @Value("${as2.folders.error-processed}") String errorProcessed,
            @Value("${as2.folders.partner-b-inbox}") String partnerBInbox,
            @Value("${as2.partner-a-id:PartnerA_OID}") String partnerAAs2Id,
            @Value("${as2.mdn-timeout-seconds:120}") long mdnTimeoutSeconds,
            XmlDokumentService xmlDokumentService,
            As2GreskaMapper greskaMapper) {

        this.razmjenaRepository = razmjenaRepository;
        this.primljeniDokumentRepository = primljeniDokumentRepository;

        this.sent = Path.of(sent);
        this.mdn = Path.of(mdn);
        this.error = Path.of(error);
        this.mdnProcessed = Path.of(mdnProcessed);
        this.errorProcessed = Path.of(errorProcessed);
        this.partnerBInbox = Path.of(partnerBInbox);

        this.mdnTimeoutSeconds = mdnTimeoutSeconds;
        this.partnerAAs2Id = partnerAAs2Id;

        this.xmlDokumentService = xmlDokumentService;
        this.greskaMapper = greskaMapper;
    }

    @Scheduled(fixedDelayString = "${as2.poll-interval-ms:3000}")
    @Transactional
    public void pratiOpenAs2() {
        try {
            Files.createDirectories(sent);

            pratiSentFolder();
            obradiFolder(mdn, true);
            obradiFolder(error, false);
            uveziPrimljeneDokumente();
            oznaciIstekle();

        } catch (IOException ex) {
            log.error("Ne mogu pristupiti OpenAS2 folderima; provjerite as2.folders putanje.", ex);
        }
    }

    private void uveziPrimljeneDokumente() throws IOException {
        if (!Files.isDirectory(partnerBInbox)) return;

        try (var paths = Files.walk(partnerBInbox)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                String fileKey = partnerBInbox.relativize(file)
                        .toString()
                        .replace('\\', '/');

                if (primljeniDokumentRepository.existsByFileKey(fileKey)) {
                    continue;
                }

                byte[] bytes = Files.readAllBytes(file);
                String xml = new String(bytes, StandardCharsets.UTF_8)
                        .replace("\uFEFF", "")
                        .trim();

                if (!xml.startsWith("<")) continue;

                ValidationResult validation = validateXml(xml);

                primljeniDokumentRepository.save(
                        new PrimljeniDokument(
                                fileKey,
                                file.getFileName().toString(),
                                partnerAAs2Id,
                                LocalDateTime.now(),
                                validation.valid(),
                                validation.error(),
                                xml
                        )
                );

                if (validation.valid()) {
                    log.info("Primljeni XML je uspješno validiran prema XSD šemi: {}", file.getFileName());
                } else {
                    log.warn("XML nije prošao XSD validaciju: {} - {}", file.getFileName(), validation.error());
                }
            }
        }
    }

    private ValidationResult validateXml(String xml) {
        try {
            xmlDokumentService.validirajXml(xml);
            return new ValidationResult(true, null);
        } catch (XmlValidacijaException ex) {
            return new ValidationResult(false, ex.getMessage());
        } catch (Exception ex) {
            return new ValidationResult(false, "Greška pri XSD validaciji: " + ex.getMessage());
        }
    }

    private record ValidationResult(boolean valid, String error) {}

    private void pratiSentFolder() throws IOException {
        if (!Files.isDirectory(sent)) return;

        try (var paths = Files.walk(sent)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                String trackingId = trackingId(file.getFileName().toString());
                if (trackingId == null) continue;

                razmjenaRepository.findFirstByTrackingId(trackingId).ifPresent(r -> {
                    if (!r.isPreuzetoOdOpenAs2()) {
                        r.setPreuzetoOdOpenAs2(true);
                        razmjenaRepository.save(r);
                    }
                });
            }
        }
    }

    private void obradiFolder(Path folder, boolean mdnFolder) throws IOException {
        if (!Files.isDirectory(folder)) return;

        try (var paths = Files.walk(folder)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                try {
                    obradiFajl(file, mdnFolder);
                } catch (Exception ex) {
                    log.warn("Ne mogu obraditi OpenAS2 fajl {}: {}", file, ex.getMessage());
                }
            }
        }
    }

    @Transactional
    protected void obradiFajl(Path file, boolean mdnFolder) throws IOException {
        byte[] rawMessage = Files.readAllBytes(file);
        String body = new String(rawMessage, StandardCharsets.UTF_8);

        String mdnFingerprint = mdnFolder ? sha256(rawMessage) : null;

        if (mdnFolder && razmjenaRepository.existsByMdnFingerprint(mdnFingerprint)) {
            premjesti(file, mdnProcessed.resolve("duplicates"));
            log.info("Duplikat MDN poruke je arhiviran bez ponovne obrade: {}", file.getFileName());
            return;
        }

        String originalMessageId = header(ORIGINAL_MESSAGE_ID, body);
        Optional<Razmjena> match = pronadjiRazmjenu(file.getFileName().toString(), originalMessageId);

        if (match.isEmpty()) {
            log.info("OpenAS2 fajl čeka uparivanje s razmjenom: {}", file.getFileName());
            return;
        }

        Razmjena razmjena = match.get();

        if (mdnFolder) {
            String disposition = header(DISPOSITION, body);
            if (disposition == null || disposition.isBlank()) return;

            LocalDateTime statusVrijeme = LocalDateTime.now();

            razmjena.setMessageId(originalMessageId);
            razmjena.setMdnDisposition(disposition);
            razmjena.setMdnMic(header(MIC, body));
            razmjena.setMdnFingerprint(mdnFingerprint);
            razmjena.setVrijemeMdn(statusVrijeme);

            boolean pozitivan = greskaMapper.jePozitivanMdnDisposition(disposition);

            if (pozitivan) {
                razmjena.setStatus(StatusRazmjene.POTVRDJENO_MDN);
                razmjena.ocistiGresku();
            } else {
                As2GreskaMapper.GreskaInfo greska = greskaMapper.mapirajNegativanMdn(disposition, body);
                razmjena.setStatus(StatusRazmjene.ODBIJENO);
                razmjena.evidentirajGresku(greska.kod(), greska.opis(), statusVrijeme);
            }

            razmjena.setVrijemeStatusa(statusVrijeme);
            razmjena.getDokument().setStatus(razmjena.getStatus());

            razmjenaRepository.save(razmjena);
            premjesti(file, mdnProcessed);

        } else {
            LocalDateTime greskaVrijeme = LocalDateTime.now();
            As2GreskaMapper.GreskaInfo greska = greskaMapper.mapirajErrorFolder(body, file.getFileName().toString());

            razmjena.setVrijemeStatusa(greskaVrijeme);
            razmjena.setStatus(StatusRazmjene.GRESKA);
            razmjena.evidentirajGresku(greska.kod(), greska.opis(), greskaVrijeme);
            razmjena.getDokument().setStatus(StatusRazmjene.GRESKA);

            razmjenaRepository.save(razmjena);
            premjesti(file, errorProcessed);
        }
    }

    private Optional<Razmjena> pronadjiRazmjenu(String fileName, String originalMessageId) {
        String trackingId = trackingId(fileName);

        Optional<Razmjena> byTracking = trackingId == null
                ? Optional.empty()
                : razmjenaRepository.findFirstByTrackingId(trackingId);

        if (byTracking.isPresent()) return byTracking;

        if (originalMessageId != null) {
            Optional<Razmjena> byMessageId = razmjenaRepository.findFirstByMessageId(originalMessageId);
            if (byMessageId.isPresent()) return byMessageId;
        }

        return Optional.empty();
    }

    private static String trackingId(String fileName) {
        Matcher matcher = TRACKING_ID_IN_FILENAME.matcher(fileName);
        return matcher.find() ? matcher.group(1) : null;
    }

    @Transactional
    protected void oznaciIstekle() {
        LocalDateTime cutoff = LocalDateTime.now().minusSeconds(mdnTimeoutSeconds);

        for (Razmjena razmjena : razmjenaRepository.findByStatusAndVrijemeSlanjaBefore(
                StatusRazmjene.POSLANO, cutoff)) {

            LocalDateTime sada = LocalDateTime.now();
            As2GreskaMapper.GreskaInfo greska = greskaMapper.mapirajIstekMdn(mdnTimeoutSeconds);

            razmjena.setStatus(StatusRazmjene.ISTEKLO);
            razmjena.setVrijemeStatusa(sada);
            razmjena.evidentirajGresku(greska.kod(), greska.opis(), sada);
            razmjena.getDokument().setStatus(StatusRazmjene.ISTEKLO);
            razmjenaRepository.save(razmjena);
        }
    }

    private static String header(Pattern pattern, String content) {
        Matcher matcher = pattern.matcher(content);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 nije dostupan u Java runtime-u.", ex);
        }
    }

    private static void premjesti(Path source, Path destinationFolder) throws IOException {
        Files.createDirectories(destinationFolder);
        Path destination = destinationFolder.resolve(source.getFileName());
        if (Files.exists(destination)) {
            destination = destinationFolder.resolve(System.currentTimeMillis() + "-" + source.getFileName());
        }
        Files.move(source, destination);
    }
}