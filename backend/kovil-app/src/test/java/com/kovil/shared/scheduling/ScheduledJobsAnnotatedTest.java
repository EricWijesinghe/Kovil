package com.kovil.shared.scheduling;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Every {@code @Scheduled} method must carry {@link HeartbeatJob} so the job-lag probe covers it.
 */
class ScheduledJobsAnnotatedTest {

  @Test
  void everyScheduledMethodHasAHeartbeatName() throws Exception {
    var resolver = new PathMatchingResourcePatternResolver();
    var factory = new CachingMetadataReaderFactory();
    List<String> missing = new ArrayList<>();
    int scheduled = 0;
    for (Resource resource : resolver.getResources("classpath*:com/kovil/**/*.class")) {
      if (resource.getURL().getPath().contains("/classes/java/test/")) {
        continue;
      }
      String name = factory.getMetadataReader(resource).getClassMetadata().getClassName();
      Class<?> type = Class.forName(name, false, getClass().getClassLoader());
      for (Method m : type.getDeclaredMethods()) {
        if (m.isAnnotationPresent(Scheduled.class)) {
          scheduled++;
          if (!m.isAnnotationPresent(HeartbeatJob.class)) {
            missing.add(type.getSimpleName() + "." + m.getName());
          }
        }
      }
    }
    assertThat(scheduled).isGreaterThanOrEqualTo(28);
    assertThat(missing).isEmpty();
  }
}
