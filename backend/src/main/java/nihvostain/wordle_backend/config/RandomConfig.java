package nihvostain.wordle_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Random;
import java.util.random.RandomGenerator;

@Configuration(proxyBeanMethods = false)
public class RandomConfig {

    // java.util.Random is thread-safe, so one instance can be shared by all requests
    @Bean
    RandomGenerator randomGenerator() {
        return new Random();
    }
}
