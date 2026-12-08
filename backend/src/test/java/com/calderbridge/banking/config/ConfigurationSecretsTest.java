package com.calderbridge.banking.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Nothing secret is committed. Paths are relative to {@code backend/}, where Maven runs the tests. */
class ConfigurationSecretsTest {

    private static final Pattern BCRYPT = Pattern.compile("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}");
    private static final String DEV_USERS_MIGRATION = "V2__seed_data.sql";
    private static final String DEV_PASSWORD = "pass@123";

    @Test
    void applicationYml_hasNoSecrets_andReadsTheSigningSecretFromTheEnvironment() throws IOException {
        String yml = new ClassPathResource("application.yml").getContentAsString(StandardCharsets.UTF_8);

        // The contractor committed a live credit-bureau key (cb_live_...) here. It has been revoked and removed.
        assertThat(yml).doesNotContain("cb_live_").doesNotContain("api-key");
        assertThat(yml).doesNotContainPattern(BCRYPT.pattern());
        assertThat(yml).containsPattern("secret:\\s*\\$\\{CALDERBRIDGE_JWT_SECRET:}");
    }

    /**
     * The only hashes committed on purpose: the four development users in the seed data, all with the published
     * password pass@123. Nothing else may carry one, and every hash in that file must really be pass@123.
     */
    @Test
    void noBcryptHashIsCommitted_exceptTheFourDevelopmentUsers() throws IOException {
        for (Path root : List.of(Path.of("src/main"), Path.of("../db-setup"))) {
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(Files::isRegularFile).toList()) {
                    String text = Files.readString(file, StandardCharsets.UTF_8);
                    if (file.getFileName().toString().equals(DEV_USERS_MIGRATION)) {
                        List<String> hashes = BCRYPT.matcher(text).results().map(match -> match.group()).toList();
                        assertThat(hashes).hasSize(4);
                        assertThat(hashes).allSatisfy(hash ->
                                assertThat(new BCryptPasswordEncoder().matches(DEV_PASSWORD, hash)).isTrue());
                        continue;
                    }
                    assertThat(BCRYPT.matcher(text).find()).as("a BCrypt hash is committed in %s", file).isFalse();
                }
            }
        }
    }
}
