package ba.unze.sigurna_razmjena.repository;

import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RazmjenaRepository extends JpaRepository<Razmjena, Long> {
    Optional<Razmjena> findFirstByTrackingId(String trackingId);
    Optional<Razmjena> findFirstByMessageId(String messageId);
    boolean existsByMdnFingerprint(String mdnFingerprint);
    boolean existsByStatus(StatusRazmjene status);
    List<Razmjena> findAllByStatus(StatusRazmjene status);
    List<Razmjena> findAllByDokument_IdOrderByVrijemeSlanjaAsc(Long dokumentId);
    List<Razmjena> findByStatusAndVrijemeSlanjaBefore(StatusRazmjene status, LocalDateTime vrijeme);
    long countByDokument_Id(Long dokumentId);

    @Query("select r from Razmjena r join r.dokument d join d.primalac p join d.posiljalac s where " +
            "(:status is null or r.status = :status) and (:tip is null or d.tip = :tip) and " +
            "(:partner is null or lower(p.naziv) like lower(concat('%', :partner, '%')) or " +
            "lower(s.naziv) like lower(concat('%', :partner, '%')) or " +
            "lower(p.as2Id) like lower(concat('%', :partner, '%')) or " +
            "lower(s.as2Id) like lower(concat('%', :partner, '%'))) and " +
            "(:od is null or r.vrijemeSlanja >= :od) and (:doUkljucujuci is null or r.vrijemeSlanja < :doUkljucujuci) " +
            "order by r.vrijemeSlanja desc, r.id desc")
    List<Razmjena> pretrazi(@Param("status") StatusRazmjene status,
                            @Param("tip") TipDokumenta tip,
                            @Param("partner") String partner,
                            @Param("od") LocalDateTime od,
                            @Param("doUkljucujuci") LocalDateTime doUkljucujuci);

    @Query("select r.status, count(r) from Razmjena r group by r.status")
    List<Object[]> brojPoStatusu();
}
