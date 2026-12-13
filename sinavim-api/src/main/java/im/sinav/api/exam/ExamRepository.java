package im.sinav.api.exam;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    @Query("select e from Exam e join fetch e.fromTopic join fetch e.toTopic where e.user.id = :userId order by e.startedAt desc")
    List<Exam> findAllForUser(Long userId);

    @Query("select e from Exam e where e.id = :id and e.user.id = :userId")
    Optional<Exam> findForUser(Long id, Long userId);
}
