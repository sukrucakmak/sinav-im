package im.sinav.api.curriculum;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    Optional<Topic> findByCode(String code);

    @Query("""
            select t from Topic t join fetch t.theme th
            where th.grade = :grade and th.subject = :subject
            order by t.sortOrder
            """)
    List<Topic> findAllInCourse(int grade, String subject);
}
