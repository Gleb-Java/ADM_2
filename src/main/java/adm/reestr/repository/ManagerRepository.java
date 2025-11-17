package adm.reestr.repository;

import adm.reestr.model.Manager;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


@Repository
public interface ManagerRepository extends JpaRepository<Manager,Integer> {
    public Manager findById(int id);

    @Modifying
    @Query("UPDATE Manager m SET m.deleted = false where m.id = :id")
    void restoreById(@Param("id") int id);
}
