package com.app.nidai.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.app.nidai.referentiel.InvalidCollectionException;
import com.app.nidai.service.EditionCatalog;

class CollectionConfigurationTest {

    private final ApplicationContextRunner application = new ApplicationContextRunner()
            .withUserConfiguration(CollectionConfiguration.class);

    @TempDir
    private Path folder;

    @Test
    void startup_ShouldUseSample_WhenRequested() {
        application.withPropertyValues("app.collection.sample=true").run(context -> {
            EditionCatalog catalog = context.getBean(EditionCatalog.class);
            assertThat(catalog.names()).containsExactly("sample");
            assertThat(catalog.get("sample").version()).isEqualTo("sample");
        });
    }

    @Test
    void startup_ShouldReadEveryEdition_WhenFilesAreConfigured() throws IOException {
        application.withPropertyValues(
                "app.collection.files.b=" + collectionFile("club-b"),
                "app.collection.files.a=" + collectionFile("club-a")).run(context -> {
            EditionCatalog catalog = context.getBean(EditionCatalog.class);
            assertThat(catalog.names()).containsExactly("a", "b");
            assertThat(catalog.get("a").version()).isEqualTo("club-a");
            assertThat(catalog.get("b").version()).isEqualTo("club-b");
        });
    }

    @Test
    void startup_ShouldFail_WhenFileIsMissing() {
        application.withPropertyValues("app.collection.files.a=" + folder.resolve("absent.json"))
                .run(context -> assertThat(context).getFailure().rootCause().isInstanceOf(IOException.class));
    }

    @Test
    void startup_ShouldFail_WhenFileIsInvalid() throws IOException {
        Path file = Files.writeString(folder.resolve("collection.json"), "{}");

        application.withPropertyValues("app.collection.files.a=" + file)
                .run(context -> assertThat(context).getFailure().rootCause()
                        .isInstanceOf(InvalidCollectionException.class));
    }

    @Test
    void startup_ShouldFail_WhenNothingIsChosen() {
        application.run(context -> assertThat(context).getFailure().rootCause().hasMessageContaining("Recueil à préciser"));
    }

    @Test
    void startup_ShouldFail_WhenBothAreChosen() {
        application.withPropertyValues("app.collection.files.a=x.json", "app.collection.sample=true")
                .run(context -> assertThat(context).getFailure().rootCause().hasMessageContaining("Recueil à préciser"));
    }

    private Path collectionFile(String version) throws IOException {
        return Files.writeString(folder.resolve(version + ".json"), """
                { "formatVersion": 2, "collectionVersion": "%s",
                  "poems": [ { "number": 1, "title": "A", "verseCount": 8 } ],
                  "chapters": [ { "number": 1, "title": "Un",
                    "parts": ["1:1", "1:2", "1:3", "1:4", "1:5", "1:6", "1:7", "1:8"] } ] }
                """.formatted(version));
    }
}
