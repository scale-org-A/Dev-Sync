package com.devsync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * DevSync Backend Application
 *
 * Entry point for the DevSync collaborative developer tracking system.
 * MongoDB is our primary datastore — schema-flexible, horizontally scalable.
 *
 * Key capabilities enabled at startup:
 * - @EnableMongoAuditing: auto-populates createdAt/updatedAt fields
 * - @EnableCaching: Redis-backed @Cacheable annotations throughout services
 * - @EnableAsync: non-blocking Git I/O and notification dispatch
 * - @EnableScheduling: periodic merge conflict prediction scans
 */
@SpringBootApplication
@EnableMongoAuditing
@EnableCaching
@EnableAsync
@EnableScheduling
public class DevSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevSyncApplication.class, args);
    }
}
