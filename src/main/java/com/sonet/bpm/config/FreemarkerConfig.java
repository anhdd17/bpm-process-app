package com.sonet.bpm.config;

import freemarker.template.TemplateExceptionHandler;
import java.io.File;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FreemarkerConfig {

  @Value("${TEMPLATE_EMAIL_DIR:classpath:templates}")
  private String templateDir;

  @Bean(name = "emailFreemarkerConfig")
  public freemarker.template.Configuration freemarkerConfiguration() throws IOException {
    freemarker.template.Configuration cfg =
        new freemarker.template.Configuration(freemarker.template.Configuration.VERSION_2_3_31);
    // cfg.setDirectoryForTemplateLoading(new File(templateDir));
    // If the value starts with "classpath:", load templates from the resources directory
    if (templateDir.startsWith("classpath:")) {
      String pathInClasspath = templateDir.replace("classpath:", "");
      cfg.setClassLoaderForTemplateLoading(getClass().getClassLoader(), pathInClasspath);
    } else {
      // Otherwise, assume it is a file system path (e.g., PVC mount path)
      cfg.setDirectoryForTemplateLoading(new File(templateDir));
    }
    cfg.setDefaultEncoding("UTF-8");
    cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
    cfg.setLogTemplateExceptions(false);
    cfg.setWrapUncheckedExceptions(true);
    return cfg;
  }
}
