package com.app.nidai.config;

import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.app.nidai.entity.Chapter;
import com.app.nidai.entity.Poem;
import com.app.nidai.entity.Verse;
import com.app.nidai.repository.ChapterRepository;
import com.app.nidai.repository.PoemRepository;
import com.app.nidai.repository.VerseRepository;

/**
 * Charge le recueil (chapitres, poème, vers), nécessaire dans tous les environnements.
 */
@Component
@Order(1)
public class CollectionLoader implements CommandLineRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(CollectionLoader.class);
    private static final int TOTAL_CHAPTERS = 60;
    private static final int VERSES_PER_CHAPTER = 10;

    private final ChapterRepository chapterRepository;
    private final PoemRepository poemRepository;
    private final VerseRepository verseRepository;

    public CollectionLoader(ChapterRepository chapterRepository,
                            PoemRepository poemRepository,
                            VerseRepository verseRepository) {
        this.chapterRepository = chapterRepository;
        this.poemRepository = poemRepository;
        this.verseRepository = verseRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // On évite de repeupler la base si elle contient déjà le recueil
        if (verseRepository.count() > 0) {
            return;
        }

        Poem poem = new Poem();
        poem.setTitle("L'Épopée de la Mémoire");
        poemRepository.save(poem);

        // Les chapitres s'apprennent du dernier au premier, les vers dans l'ordre
        List<Verse> verses = IntStream.iterate(TOTAL_CHAPTERS, number -> number >= 1, number -> number - 1)
                .mapToObj(this::saveChapter)
                .flatMap(chapter -> IntStream.rangeClosed(1, VERSES_PER_CHAPTER)
                        .mapToObj(verseNumber -> createVerse(chapter, poem, verseNumber)))
                .toList();
        verseRepository.saveAll(verses);

        LOGGER.info("Recueil chargé : {} vers", verses.size());
    }

    private Chapter saveChapter(int number) {
        Chapter chapter = new Chapter();
        chapter.setNumber(number);
        chapter.setTitle("Chapitre " + number);
        return chapterRepository.save(chapter);
    }

    private Verse createVerse(Chapter chapter, Poem poem, int verseNumber) {
        // Ex : chapitre 60 -> index 1 à 10, chapitre 59 -> index 11 à 20
        int previousChapters = TOTAL_CHAPTERS - chapter.getNumber();
        Verse verse = new Verse();
        verse.setChapter(chapter);
        verse.setPoem(poem);
        verse.setVerseNumber(verseNumber);
        verse.setLearningIndex(previousChapters * VERSES_PER_CHAPTER + verseNumber);
        verse.setIsEndOfChapter(verseNumber == VERSES_PER_CHAPTER);
        return verse;
    }
}
