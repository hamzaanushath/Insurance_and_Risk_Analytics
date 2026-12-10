package lk.ousl.shield.discovery.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RepositoryPackageTest {

    @Test
    void packageIsPresent() {
        assertThat(RepositoryPackageTest.class.getPackageName())
                .isEqualTo("lk.ousl.shield.discovery.repository");
    }
}
