package com.aryanmouli.taskflow.config;

import com.aryanmouli.taskflow.model.Project;
import com.aryanmouli.taskflow.model.Task;
import com.aryanmouli.taskflow.model.TaskPriority;
import com.aryanmouli.taskflow.model.TaskStatus;
import com.aryanmouli.taskflow.repository.ProjectRepository;
import com.aryanmouli.taskflow.repository.TaskRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;

/**
 * Seeds the in-memory database with demo data on startup so the API
 * answers real queries immediately after boot:
 * 2 projects and 6 tasks spread across statuses and priorities.
 */
@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedData(ProjectRepository projectRepository, TaskRepository taskRepository) {
        return args -> {
            if (projectRepository.count() > 0) {
                return;
            }

            Project website = projectRepository.save(new Project(
                    "Website Redesign",
                    "Rebuild the marketing site with the new brand and a faster checkout flow"));

            Project mobileApp = projectRepository.save(new Project(
                    "Mobile App Launch",
                    "Ship the first iOS and Android release of the customer app"));

            taskRepository.save(new Task(website, "Design new landing page",
                    "Hero section, pricing table and signup form in the new brand style",
                    TaskStatus.IN_PROGRESS, TaskPriority.HIGH, LocalDate.now().plusDays(5)));
            taskRepository.save(new Task(website, "Migrate blog content",
                    "Move 120 posts from the old CMS and set up redirects",
                    TaskStatus.TODO, TaskPriority.MEDIUM, LocalDate.now().plusDays(12)));
            taskRepository.save(new Task(website, "Set up analytics",
                    "Page views, signup funnel and checkout conversion events",
                    TaskStatus.DONE, TaskPriority.LOW, LocalDate.now().minusDays(2)));

            taskRepository.save(new Task(mobileApp, "Implement push notifications",
                    "Order updates and delivery alerts through FCM and APNs",
                    TaskStatus.TODO, TaskPriority.HIGH, LocalDate.now().plusDays(7)));
            taskRepository.save(new Task(mobileApp, "App store listing",
                    "Screenshots, description and privacy policy page for both stores",
                    TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, LocalDate.now().plusDays(3)));
            taskRepository.save(new Task(mobileApp, "Crash reporting",
                    "Wire up crash reporting and alert thresholds for the release build",
                    TaskStatus.TODO, TaskPriority.MEDIUM, LocalDate.now().plusDays(9)));
        };
    }
}
