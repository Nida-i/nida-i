package com.app.nidai.dto;

import com.app.nidai.referentiel.Verse;

public record VerseDto(
    Integer chapterNumber,
    Integer poemNumber,
    Integer verseNumber,
    Boolean isEndOfChapter
) {

    public static VerseDto from(Verse verse) {
        return new VerseDto(
                verse.halfChapter().chapter(),
                verse.reference().poem(),
                verse.reference().verse(),
                verse.lastOfChapter());
    }
}
