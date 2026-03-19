package com.audio.summary.repository;

import com.audio.summary.entity.AudioTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AudioTaskRepository extends JpaRepository<AudioTask, Integer> {
    Optional<AudioTask> findByXfTaskId(String xfTaskId);
    Optional<AudioTask> findByFilePath(String filePath);
    List<AudioTask> findByStatusOrderByCreateTimeDesc(Integer status);
    List<AudioTask> findAllByOrderByCreateTimeDesc();
}
