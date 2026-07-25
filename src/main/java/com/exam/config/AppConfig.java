package com.exam.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.*;

@Configuration
public class AppConfig {

    @Bean
    public ThreadPoolExecutor studentSessionExecutor() {
        // Exposing ThreadPoolExecutor explicitly to allow monitoring
        return new ThreadPoolExecutor(
                20,                 // corePoolSize
                50,                 // maximumPoolSize
                60L,                // keepAliveTime
                TimeUnit.SECONDS,   // unit
                new LinkedBlockingQueue<>(200), // bounded queue
                new ThreadPoolExecutor.AbortPolicy() // throw RejectedExecutionException
        );
    }
}
