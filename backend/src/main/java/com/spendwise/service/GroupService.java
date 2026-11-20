package com.spendwise.service;

import com.spendwise.dto.GroupRequest;
import com.spendwise.dto.GroupResponse;
import com.spendwise.dto.MemberResponse;
import com.spendwise.entity.Group;
import com.spendwise.entity.GroupMember;
import com.spendwise.entity.User;
import com.spendwise.exception.BadRequestException;
import com.spendwise.exception.ResourceNotFoundException;
import com.spendwise.repository.GroupMemberRepository;
import com.spendwise.repository.GroupRepository;
import com.spendwise.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class GroupService {

    @Autowired private GroupRepository groupRepository;
    @Autowired private GroupMemberRepository memberRepository;
    @Autowired private UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** Create a group; creator becomes the OWNER and an ACCEPTED member */
    @Transactional
    public GroupResponse createGroup(GroupRequest request) {
        User user = getCurrentUser();

        Group group = Group.builder()
                .name(request.getName())
                .createdBy(user)
                .build();
        group = groupRepository.save(group);

        GroupMember owner = GroupMember.builder()
                .group(group)
                .user(user)
                .role("OWNER")
                .status("ACCEPTED")
                .invitedAt(LocalDateTime.now())
                .joinedAt(LocalDateTime.now())
                .build();
        memberRepository.save(owner);

        return toResponse(group, user);
    }

    /** Groups where the current user is an accepted member */
    public List<GroupResponse> getMyGroups() {
        User user = getCurrentUser();
        return groupRepository.findAcceptedGroupsForUser(user.getId())
                .stream().map(g -> toResponse(g, user)).collect(Collectors.toList());
    }

    /** Single group with members (only visible to accepted members) */
    public GroupResponse getGroup(Long groupId) {
        User user = getCurrentUser();
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
        ensureAcceptedMember(group, user);
        return toResponse(group, user);
    }

    /** Invite a user by email to a group (creates a PENDING member) */
    @Transactional
    public MemberResponse invite(Long groupId, String email) {
        User inviter = getCurrentUser();
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
        ensureAcceptedMember(group, inviter); // any member can invite

        User invitee = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("No user found with email: " + email));

        if (invitee.getId().equals(inviter.getId())) {
            throw new BadRequestException("You cannot invite yourself");
        }

        GroupMember existing = memberRepository.findByGroup_IdAndUser_Id(groupId, invitee.getId()).orElse(null);
        if (existing != null) {
            if ("ACCEPTED".equals(existing.getStatus())) {
                throw new BadRequestException(invitee.getName() + " is already a member");
            }
            if ("PENDING".equals(existing.getStatus())) {
                throw new BadRequestException("Invitation already pending for " + invitee.getEmail());
            }
            // DECLINED → re-invite: reset to PENDING
            existing.setStatus("PENDING");
            existing.setInvitedAt(LocalDateTime.now());
            existing.setJoinedAt(null);
            return toMemberResponse(memberRepository.save(existing));
        }

        GroupMember member = GroupMember.builder()
                .group(group)
                .user(invitee)
                .role("MEMBER")
                .status("PENDING")
                .invitedAt(LocalDateTime.now())
                .build();
        return toMemberResponse(memberRepository.save(member));
    }

    /** Current user accepts their own pending invitation */
    @Transactional
    public GroupResponse acceptInvite(Long groupId) {
        User user = getCurrentUser();
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
        GroupMember member = memberRepository.findByGroup_IdAndUser_Id(groupId, user.getId())
                .orElseThrow(() -> new BadRequestException("You have not been invited to this group"));

        if (!"PENDING".equals(member.getStatus())) {
            throw new BadRequestException("No pending invitation to accept");
        }
        member.setStatus("ACCEPTED");
        member.setJoinedAt(LocalDateTime.now());
        memberRepository.save(member);
        return toResponse(group, user);
    }

    /** Current user declines their own pending invitation */
    @Transactional
    public void declineInvite(Long groupId) {
        User user = getCurrentUser();
        GroupMember member = memberRepository.findByGroup_IdAndUser_Id(groupId, user.getId())
                .orElseThrow(() -> new BadRequestException("You have not been invited to this group"));
        if (!"PENDING".equals(member.getStatus())) {
            throw new BadRequestException("No pending invitation to decline");
        }
        member.setStatus("DECLINED");
        memberRepository.save(member);
    }

    /** Pending invitations for the current user (shown as a badge/notifications) */
    public List<MemberResponse> getMyPendingInvites() {
        User user = getCurrentUser();
        return memberRepository.findByUser_IdAndStatus(user.getId(), "PENDING")
                .stream().map(this::toMemberResponse).collect(Collectors.toList());
    }

    /** Owner removes a member */
    @Transactional
    public void removeMember(Long groupId, Long memberId) {
        User user = getCurrentUser();
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
        ensureOwner(group, user);

        GroupMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        if (!member.getGroup().getId().equals(groupId)) {
            throw new ResourceNotFoundException("Member not found");
        }
        if ("OWNER".equals(member.getRole())) {
            throw new BadRequestException("Cannot remove the group owner");
        }
        memberRepository.delete(member);
    }

    /** Owner deletes the whole group */
    @Transactional
    public void deleteGroup(Long groupId) {
        User user = getCurrentUser();
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
        ensureOwner(group, user);
        groupRepository.delete(group);
    }

    // ---------- helpers ----------

    /** Used by other services to confirm the current user belongs to the group */
    public Group getAccessibleGroup(Long groupId) {
        User user = getCurrentUser();
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found with id: " + groupId));
        ensureAcceptedMember(group, user);
        return group;
    }

    public User getCurrentUserEntity() {
        return getCurrentUser();
    }

    private void ensureAcceptedMember(Group group, User user) {
        GroupMember m = memberRepository.findByGroup_IdAndUser_Id(group.getId(), user.getId()).orElse(null);
        if (m == null || !"ACCEPTED".equals(m.getStatus())) {
            throw new ResourceNotFoundException("Group not found with id: " + group.getId());
        }
    }

    private void ensureOwner(Group group, User user) {
        GroupMember m = memberRepository.findByGroup_IdAndUser_Id(group.getId(), user.getId()).orElse(null);
        if (m == null || !"ACCEPTED".equals(m.getStatus())) {
            throw new ResourceNotFoundException("Group not found with id: " + group.getId());
        }
        if (!"OWNER".equals(m.getRole())) {
            throw new BadRequestException("Only the group owner can do this");
        }
    }

    private GroupResponse toResponse(Group group, User viewer) {
        List<MemberResponse> members = memberRepository.findByGroup_Id(group.getId())
                .stream().map(this::toMemberResponse).collect(Collectors.toList());

        GroupMember mine = memberRepository.findByGroup_IdAndUser_Id(group.getId(), viewer.getId()).orElse(null);

        return GroupResponse.builder()
                .id(group.getId())
                .name(group.getName())
                .createdBy(group.getCreatedBy().getName())
                .createdAt(group.getCreatedAt())
                .memberCount((int) members.stream().filter(m -> "ACCEPTED".equals(m.getStatus())).count())
                .myRole(mine == null ? null : mine.getRole())
                .members(members)
                .build();
    }

    private MemberResponse toMemberResponse(GroupMember m) {
        return MemberResponse.builder()
                .id(m.getId())
                .userId(m.getUser().getId())
                .name(m.getUser().getName())
                .email(m.getUser().getEmail())
                .role(m.getRole())
                .status(m.getStatus())
                .groupId(m.getGroup().getId())
                .groupName(m.getGroup().getName())
                .invitedAt(m.getInvitedAt())
                .joinedAt(m.getJoinedAt())
                .build();
    }
}
