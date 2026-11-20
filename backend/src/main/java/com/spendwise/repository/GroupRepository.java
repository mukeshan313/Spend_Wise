package com.spendwise.repository;

import com.spendwise.entity.Group;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {

    /** All groups where the given user is an ACCEPTED member */
    @Query("SELECT g FROM Group g JOIN g.members m " +
           "WHERE m.user.id = :userId AND m.status = 'ACCEPTED' " +
           "ORDER BY g.createdAt DESC")
    List<Group> findAcceptedGroupsForUser(@Param("userId") Long userId);
}
