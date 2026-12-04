package com.aryanmouli.taskflow.repository;

import com.aryanmouli.taskflow.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {
}
