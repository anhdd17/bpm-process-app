package com.sonet.bpm;

import com.sonet.bpm.config.ChangeConfig;
import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableJpaAuditing
// @SpringBootApplication(scanBasePackages = "com.sonet.bpm")
@EnableConfigurationProperties(ChangeConfig.class)
// @ComponentScan(basePackages = "com.sonet.bpm.config")
public class BPMProcessApplication {

  public static void main(String[] args) {

    String activeProfile = System.getenv("SPRING_PROFILES_ACTIVE");
    if (activeProfile == null || activeProfile.equalsIgnoreCase("dev")) {
      Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
      dotenv
          .entries()
          .forEach(
              entry -> {
                System.setProperty(entry.getKey(), entry.getValue());
              });
    }
    SpringApplication.run(BPMProcessApplication.class, args);
  }
}
