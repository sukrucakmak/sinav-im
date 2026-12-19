package im.sinav.api.curriculum;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    Optional<Question> findByExternalId(String externalId);

    List<Question> findByTopicInAndActiveTrue(Collection<Topic> topics);

    List<Question> findByTopic(Topic topic);

    interface TopicCount {
        Long getTopicId();

        long getCount();
    }

    interface CourseCount {
        int getGrade();

        String getSubject();

        long getTopics();

        long getCount();
    }

    @Query("""
            select th.grade as grade, th.subject as subject, count(distinct t.id) as topics, count(q) as count
            from Question q join q.topic t join t.theme th
            where q.active = true
            group by th.grade, th.subject
            """)
    List<CourseCount> countActiveByCourse();

    @Query("select q.topic.id as topicId, count(q) as count from Question q where q.active = true group by q.topic.id")
    List<TopicCount> countActiveByTopic();
}
