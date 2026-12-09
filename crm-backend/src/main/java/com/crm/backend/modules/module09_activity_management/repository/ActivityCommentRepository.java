package com.crm.backend.modules.module09_activity_management.repository;

import com.crm.backend.modules.module09_activity_management.entity.ActivityComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ActivityCommentRepository extends JpaRepository<ActivityComment, Long> {

    Optional<ActivityComment> findByIdAndActivityId(Long id, Long activityId);
}