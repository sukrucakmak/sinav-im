package im.sinav.api.curriculum;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ThemeRepository extends JpaRepository<Theme, Long> {

    Optional<Theme> findByGradeAndSubjectAndSortOrder(int grade, String subject, int sortOrder);

    List<Theme> findByGradeAndSubjectOrderBySortOrder(int grade, String subject);
}
