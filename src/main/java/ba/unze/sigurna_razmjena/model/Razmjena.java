package ba.unze.sigurna_razmjena.model;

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
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String messageId;
    private LocalDateTime vrijemeSlanja;
    private LocalDateTime vrijemeMdn;
    private String mdnDisposition;
    private String opisGreske;
    private int brojPokusaja;
    @Enumerated(EnumType.STRING) private StatusRazmjene status;
    @ManyToOne(optional = false) private Dokument dokument;

    protected Razmjena() {}
    public Razmjena(String messageId, Dokument dokument, StatusRazmjene status, int brojPokusaja) {
        this.messageId = messageId;
        this.dokument = dokument;
        this.status = status;
        this.brojPokusaja = brojPokusaja;
    }
    public Long getId() { return id; }
    public String getMessageId() { return messageId; }
    public LocalDateTime getVrijemeSlanja() { return vrijemeSlanja; }
    public LocalDateTime getVrijemeMdn() { return vrijemeMdn; }
    public String getMdnDisposition() { return mdnDisposition; }
    public String getOpisGreske() { return opisGreske; }
    public int getBrojPokusaja() { return brojPokusaja; }
    public StatusRazmjene getStatus() { return status; }
    public Dokument getDokument() { return dokument; }
    public void setDokument(Dokument dokument) { this.dokument = dokument; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public void setVrijemeSlanja(LocalDateTime vrijemeSlanja) { this.vrijemeSlanja = vrijemeSlanja; }
    public void setVrijemeMdn(LocalDateTime vrijemeMdn) { this.vrijemeMdn = vrijemeMdn; }
    public void setMdnDisposition(String mdnDisposition) { this.mdnDisposition = mdnDisposition; }
    public void setOpisGreske(String opisGreske) { this.opisGreske = opisGreske; }
    public void setBrojPokusaja(int brojPokusaja) { this.brojPokusaja = brojPokusaja; }
    public void setStatus(StatusRazmjene status) { this.status = status; }
}
