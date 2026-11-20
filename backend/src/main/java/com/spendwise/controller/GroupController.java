package com.spendwise.controller;

import com.spendwise.dto.GroupRequest;
import com.spendwise.dto.GroupResponse;
import com.spendwise.dto.InviteRequest;
import com.spendwise.dto.MemberResponse;
import com.spendwise.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    @Autowired
    private GroupService groupService;

    /** GET /api/groups — my groups */
    @GetMapping
    public ResponseEntity<List<GroupResponse>> myGroups() {
        return ResponseEntity.ok(groupService.getMyGroups());
    }

    /** GET /api/groups/invites/pending — my pending invitations */
    @GetMapping("/invites/pending")
    public ResponseEntity<List<MemberResponse>> pendingInvites() {
        return ResponseEntity.ok(groupService.getMyPendingInvites());
    }

    /** POST /api/groups — create a group */
    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@Valid @RequestBody GroupRequest request) {
        return ResponseEntity.ok(groupService.createGroup(request));
    }

    /** GET /api/groups/{id} — group detail with members */
    @GetMapping("/{id}")
    public ResponseEntity<GroupResponse> getGroup(@PathVariable Long id) {
        return ResponseEntity.ok(groupService.getGroup(id));
    }

    /** DELETE /api/groups/{id} — owner deletes the group */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGroup(@PathVariable Long id) {
        groupService.deleteGroup(id);
        return ResponseEntity.noContent().build();
    }

    /** POST /api/groups/{id}/invite — invite a user by email */
    @PostMapping("/{id}/invite")
    public ResponseEntity<MemberResponse> invite(@PathVariable Long id,
                                                 @Valid @RequestBody InviteRequest request) {
        return ResponseEntity.ok(groupService.invite(id, request.getEmail()));
    }

    /** POST /api/groups/{id}/accept — accept my invitation */
    @PostMapping("/{id}/accept")
    public ResponseEntity<GroupResponse> accept(@PathVariable Long id) {
        return ResponseEntity.ok(groupService.acceptInvite(id));
    }

    /** POST /api/groups/{id}/decline — decline my invitation */
    @PostMapping("/{id}/decline")
    public ResponseEntity<Void> decline(@PathVariable Long id) {
        groupService.declineInvite(id);
        return ResponseEntity.noContent().build();
    }

    /** DELETE /api/groups/{id}/members/{memberId} — owner removes a member */
    @DeleteMapping("/{id}/members/{memberId}")
    public ResponseEntity<Void> removeMember(@PathVariable Long id, @PathVariable Long memberId) {
        groupService.removeMember(id, memberId);
        return ResponseEntity.noContent().build();
    }
}
