package com.example.backendLearning.config;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.config.redis.RedisConfig;
import com.example.backendLearning.modules.product.dto.ProductResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RedisConfigTest {

    @Test
    void preservesPageFlagsAndTheTypesOfCachedEntries() {
        var serializer = new RedisConfig().defaultCacheConfiguration().getValueSerializationPair();
        var page = PageResponse.builder()
                .content(List.of(ProductResponse.builder().id(7L).build()))
                .isFirst(true)
                .isLast(true)
                .build();

        var restored = (PageResponse<?>) serializer.read(serializer.write(page));

        assertThat(restored.isFirst()).isTrue();
        assertThat(restored.isLast()).isTrue();
        assertThat(restored.getContent().get(0)).isInstanceOfSatisfying(
                ProductResponse.class, product -> assertThat(product.getId()).isEqualTo(7L));
    }
}
