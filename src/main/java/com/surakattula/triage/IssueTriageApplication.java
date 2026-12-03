package com.surakattula.triage;

import com.surakattula.triage.answerkey.AnswerKeyBuilder;
import com.surakattula.triage.evaluation.KeywordBaseline;
import com.surakattula.triage.sync.IssueDownload;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.resilience.annotation.EnableResilientMethods;

@SpringBootApplication
@EnableResilientMethods // switches on @Retryable
public class IssueTriageApplication {

    public static void main(String[] args) {
        SpringApplication.run(IssueTriageApplication.class, args);
    }

    /**
     * Runs the job named by "triage.job" in application.properties.
     */
    @Bean
    CommandLineRunner runJob(@Value("${triage.job}") String job, IssueDownload download,
                             AnswerKeyBuilder answerKey, KeywordBaseline keywordBaseline) {
        return args -> {
            switch (job) {
                case "download" -> download.run();
                case "answer-key" -> answerKey.run();
                case "keyword-baseline" -> keywordBaseline.run();
                default -> throw new IllegalArgumentException("Unknown triage.job: " + job);
            }
        };
    }
}
