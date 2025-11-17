package adm.reestr.repository;

import adm.reestr.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CourseRepository extends JpaRepository<Course, Integer> {
    public void deleteById(int id);
    public Course findById(int id);

    @Modifying
    @Query("UPDATE Course c SET c.deleted = false where c.id = :id")
    void restoreById(@Param("id") int id);
}
