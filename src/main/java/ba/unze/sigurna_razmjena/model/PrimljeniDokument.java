package ba.unze.sigurna_razmjena.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "primljeni_dokumenti")
public class PrimljeniDokument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 1000)
    private String fileKey;
    @Column(nullable = false)
    private String nazivFajla;
    @Column(nullable = false)
    private String partnerAs2Id;
    @Column(nullable = false)
    private LocalDateTime vrijemePrijema;
    @Column(nullable = false)
    private boolean xmlDobroFormiran;
    private String greskaValidacije;
    @Lob
    @Column(nullable = false)
    private String xmlSadrzaj;

    protected PrimljeniDokument() {}

    public PrimljeniDokument(String fileKey, String nazivFajla, String partnerAs2Id,
                             LocalDateTime vrijemePrijema, boolean xmlDobroFormiran,
                             String greskaValidacije, String xmlSadrzaj) {
        this.fileKey = fileKey;
        this.nazivFajla = nazivFajla;
        this.partnerAs2Id = partnerAs2Id;
        this.vrijemePrijema = vrijemePrijema;
        this.xmlDobroFormiran = xmlDobroFormiran;
        this.greskaValidacije = greskaValidacije;
        this.xmlSadrzaj = xmlSadrzaj;
    }

    public Long getId() { return id; }
    public String getFileKey() { return fileKey; }
    public String getNazivFajla() { return nazivFajla; }
    public String getPartnerAs2Id() { return partnerAs2Id; }
    public LocalDateTime getVrijemePrijema() { return vrijemePrijema; }
    public boolean isXmlDobroFormiran() { return xmlDobroFormiran; }
    public String getGreskaValidacije() { return greskaValidacije; }
    public String getXmlSadrzaj() { return xmlSadrzaj; }
}
