package ba.unze.sigurna_razmjena.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "razmjene")
public class Razmjena {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String trackingId;
    private String messageId;
    private LocalDateTime vrijemeSlanja;
    private LocalDateTime vrijemeMdn;
    private LocalDateTime vrijemeStatusa;
    private String mdnDisposition;
    private String mdnMic;
    @Column(unique = true, length = 64)
    private String mdnFingerprint;
    @Column(name = "kod_greske", length = 64)
    private String kodGreske;
    @Column(name = "opis_greske", length = 1000)
    private String opisGreske;
    @Column(name = "vrijeme_greske")
    private LocalDateTime vrijemeGreske;
    private int brojPokusaja;
    private boolean preuzetoOdOpenAs2;
    @Enumerated(EnumType.STRING)
    private StatusRazmjene status;
    @ManyToOne(optional = false)
    private Dokument dokument;

    protected Razmjena() {}

    public Razmjena(String messageId, Dokument dokument, StatusRazmjene status, int brojPokusaja) {
        this.messageId = messageId;
        this.trackingId = messageId;
        this.dokument = dokument;
        this.status = status;
        this.brojPokusaja = brojPokusaja;
    }

    public Razmjena(String trackingId, Dokument dokument, StatusRazmjene status, int brojPokusaja,
                    LocalDateTime vrijemeSlanja) {
        this.trackingId = trackingId;
        this.dokument = dokument;
        this.status = status;
        this.brojPokusaja = brojPokusaja;
        this.vrijemeSlanja = vrijemeSlanja;
        this.vrijemeStatusa = vrijemeSlanja;
    }

    public Long getId() { return id; }
    public String getTrackingId() { return trackingId; }
    public String getMessageId() { return messageId; }
    public LocalDateTime getVrijemeSlanja() { return vrijemeSlanja; }
    public LocalDateTime getVrijemeMdn() { return vrijemeMdn; }
    public LocalDateTime getVrijemeStatusa() { return vrijemeStatusa; }
    public String getMdnDisposition() { return mdnDisposition; }
    public String getMdnMic() { return mdnMic; }
    public String getMdnFingerprint() { return mdnFingerprint; }
    public String getKodGreske() { return kodGreske; }
    public String getOpisGreske() { return opisGreske; }
    public LocalDateTime getVrijemeGreske() { return vrijemeGreske; }
    public int getBrojPokusaja() { return brojPokusaja; }
    public boolean isPreuzetoOdOpenAs2() { return preuzetoOdOpenAs2; }
    public StatusRazmjene getStatus() { return status; }
    public Dokument getDokument() { return dokument; }

    public void setDokument(Dokument dokument) { this.dokument = dokument; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public void setVrijemeSlanja(LocalDateTime vrijemeSlanja) { this.vrijemeSlanja = vrijemeSlanja; }
    public void setVrijemeMdn(LocalDateTime vrijemeMdn) { this.vrijemeMdn = vrijemeMdn; }
    public void setVrijemeStatusa(LocalDateTime vrijemeStatusa) { this.vrijemeStatusa = vrijemeStatusa; }
    public void setMdnDisposition(String mdnDisposition) { this.mdnDisposition = mdnDisposition; }
    public void setMdnMic(String mdnMic) { this.mdnMic = mdnMic; }
    public void setMdnFingerprint(String mdnFingerprint) { this.mdnFingerprint = mdnFingerprint; }
    public void setKodGreske(String kodGreske) { this.kodGreske = kodGreske; }
    public void setOpisGreske(String opisGreske) { this.opisGreske = opisGreske; }
    public void setVrijemeGreske(LocalDateTime vrijemeGreske) { this.vrijemeGreske = vrijemeGreske; }
    public void setBrojPokusaja(int brojPokusaja) { this.brojPokusaja = brojPokusaja; }
    public void setPreuzetoOdOpenAs2(boolean preuzetoOdOpenAs2) { this.preuzetoOdOpenAs2 = preuzetoOdOpenAs2; }
    public void setStatus(StatusRazmjene status) { this.status = status; }

    public void evidentirajGresku(String kod, String opis, LocalDateTime vrijeme) {
        this.kodGreske = kod;
        this.opisGreske = opis;
        this.vrijemeGreske = vrijeme;
    }

    public void ocistiGresku() {
        this.kodGreske = null;
        this.opisGreske = null;
        this.vrijemeGreske = null;
    }
}