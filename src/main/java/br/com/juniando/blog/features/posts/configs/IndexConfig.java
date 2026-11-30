package br.com.juniando.blog.features.posts.configs;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app.index-validation-dislikes-posts")
@Data
public class IndexConfig {

    private Double minDislikes;
    private Double totalDislikesAccepted;

}
