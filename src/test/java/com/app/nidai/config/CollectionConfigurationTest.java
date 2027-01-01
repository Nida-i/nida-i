package com.app.nidai.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.app.nidai.referentiel.InvalidCollectionException;
import com.app.nidai.referentiel.PoemCollection;

class CollectionConfigurationTest {

    private final ApplicationContextRunner application = new ApplicationContextRunner()
            .withUserConfiguration(CollectionConfiguration.class);

    @TempDir
    private Path folder;

    @Test
    void startup_ShouldUseSample_WhenRequested() {
        application.withPropertyValues("app.collection.file=", "app.collection.sample=true")
                .run(context -> assertThat(context.getBean(PoemCollection.class).version()).isEqualTo("sample"));
    }

    @Test
    void startup_ShouldReadFile_WhenConfigured() throws IOException {
        Path file = Files.writeString(folder.resolve("collection.json"), """
                { "formatVersion": 1, "collectionVersion": "club-1",
                  "poems": [ { "number": 1, "title": "A", "verseCount": 2 } ],
                  "chapters": [ { "number": 1, "title": "Un", "firstHalf": "1:1", "secondHalf": "1:2" } ] }
                """);

        application.withPropertyValues("app.collection.file=" + file)
                .run(context -> assertThat(context.getBean(PoemCollection.class).version()).isEqualTo("club-1"));
    }

    @Test
    void startup_ShouldFail_WhenFileIsMissing() {
        application.withPropertyValues("app.collection.file=" + folder.resolve("absent.json"))
                .run(context -> assertThat(context).getFailure().rootCause().isInstanceOf(IOException.class));
    }

    @Test
    void startup_ShouldFail_WhenFileIsInvalid() throws IOException {
        Path file = Files.writeString(folder.resolve("collection.json"), "{}");

        application.withPropertyValues("app.collection.file=" + file)
                .run(context -> assertThat(context).getFailure().rootCause()
                        .isInstanceOf(InvalidCollectionException.class));
    }

    @Test
    void startup_ShouldFail_WhenNothingIsChosen() {
        application.withPropertyValues("app.collection.file=")
                .run(context -> assertThat(context).getFailure().rootCause().hasMessageContaining("Recueil à préciser"));
    }

    @Test
    void startup_ShouldFail_WhenBothAreChosen() {
        application.withPropertyValues("app.collection.file=x.json", "app.collection.sample=true")
                .run(context -> assertThat(context).getFailure().rootCause().hasMessageContaining("Recueil à préciser"));
    }
}
