package ba.unze.sigurna_razmjena.repository;

import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RazmjenaRepository extends JpaRepository<Razmjena, Long> {
    @Query("select r from Razmjena r join r.dokument d join d.primalac p where " +
            "(:status is null or r.status = :status) and (:tip is null or d.tip = :tip) and " +
            "(:partner is null or lower(p.naziv) like lower(concat('%', :partner, '%'))) and " +
            "(:od is null or r.vrijemeSlanja >= :od) and (:doUkljucujuci is null or r.vrijemeSlanja < :doUkljucujuci)")
    List<Razmjena> pretrazi(@Param("status") StatusRazmjene status,
                            @Param("tip") TipDokumenta tip,
                            @Param("partner") String partner,
                            @Param("od") LocalDateTime od,
                            @Param("doUkljucujuci") LocalDateTime doUkljucujuci);

    @Query("select r.status, count(r) from Razmjena r group by r.status")
    List<Object[]> brojPoStatusu();
}
