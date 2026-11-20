package com.spendwise.repository;

import com.spendwise.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    List<GroupMember> findByGroup_Id(Long groupId);

    Optional<GroupMember> findByGroup_IdAndUser_Id(Long groupId, Long userId);

    /** Pending invitations for a user (to show a badge / notifications) */
    List<GroupMember> findByUser_IdAndStatus(Long userId, String status);

    boolean existsByGroup_IdAndUser_Id(Long groupId, Long userId);
}
