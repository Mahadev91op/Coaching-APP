package com.example.data

/**
 * Schema-aligned local demo catalog for Jeet Crash Course Class 12 Bihar Board (`jeet_bihar_12_arts`).
 * Used strictly as a fallback when normalized Firestore subcollections haven't been seeded yet.
 * Uses real embeddable sample YouTube IDs and W3C sample PDF URLs so playback + DownloadManager
 * can be tested end-to-end immediately.
 */
object ClassroomDemoData {
    private const val SAMPLE_PDF_URL =
        "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf"

    private const val YT_PLAYER_DEMO = "M7lc1UVf-VE"
    private const val YT_BUNNY_HD = "aqz-KE-bpKQ"
    private const val YT_SHORT_DEMO = "ScMzIvxBSi4"
    private const val YT_CLASSIC = "jNQXAC9IVRw"

    private val baseTimeMs: Long = System.currentTimeMillis() - 3L * 24 * 60 * 60 * 1000L

    fun subjectsForJeet(batchId: String = "jeet_bihar_12_arts"): List<SubjectNode> = listOf(
        SubjectNode(
            id = "sub_history",
            batchId = batchId,
            title = "History",
            iconKey = "history",
            orderIndex = 1,
            chapterCount = 3,
            lectureCount = 7,
            pdfCount = 5,
            latestUpdatedAtMillis = baseTimeMs + 2L * 24 * 3600_000L,
        ),
        SubjectNode(
            id = "sub_geography",
            batchId = batchId,
            title = "Geography",
            iconKey = "geography",
            orderIndex = 2,
            chapterCount = 2,
            lectureCount = 4,
            pdfCount = 4,
            latestUpdatedAtMillis = baseTimeMs + 1L * 24 * 3600_000L,
        ),
        SubjectNode(
            id = "sub_polity",
            batchId = batchId,
            title = "Political Science",
            iconKey = "polity",
            orderIndex = 3,
            chapterCount = 2,
            lectureCount = 4,
            pdfCount = 3,
            latestUpdatedAtMillis = baseTimeMs + 12L * 3600_000L,
        ),
        SubjectNode(
            id = "sub_economics",
            batchId = batchId,
            title = "Economics",
            iconKey = "economics",
            orderIndex = 4,
            chapterCount = 1,
            lectureCount = 2,
            pdfCount = 2,
            latestUpdatedAtMillis = baseTimeMs,
        ),
        SubjectNode(
            id = "sub_hindi",
            batchId = batchId,
            title = "Hindi (100 Marks)",
            iconKey = "hindi",
            orderIndex = 5,
            chapterCount = 2,
            lectureCount = 3,
            pdfCount = 2,
            latestUpdatedAtMillis = baseTimeMs + 20L * 3600_000L,
        ),
        SubjectNode(
            id = "sub_english",
            batchId = batchId,
            title = "English (100 Marks)",
            iconKey = "english",
            orderIndex = 6,
            chapterCount = 1,
            lectureCount = 2,
            pdfCount = 2,
            latestUpdatedAtMillis = baseTimeMs + 8L * 3600_000L,
        ),
    )

    fun chaptersForJeet(batchId: String, subjectId: String): List<ChapterNode> = when (subjectId) {
        "sub_history" -> listOf(
            ChapterNode("ch_h1", subjectId, batchId, "Ch 01 · Bricks, Beads & Bones (Harappan Civilization)", 1, 3, 2, isNew = false, releasedAtMillis = baseTimeMs),
            ChapterNode("ch_h2", subjectId, batchId, "Ch 02 · Kings, Farmers & Towns", 2, 2, 2, isNew = false, releasedAtMillis = baseTimeMs + 18L * 3600_000L),
            ChapterNode("ch_h3", subjectId, batchId, "Ch 03 · Bhakti-Sufi Traditions (New)", 3, 2, 1, isNew = true, releasedAtMillis = baseTimeMs + 48L * 3600_000L),
        )
        "sub_geography" -> listOf(
            ChapterNode("ch_g1", subjectId, batchId, "Ch 01 · Human Geography: Nature & Scope", 1, 2, 2, isNew = false, releasedAtMillis = baseTimeMs),
            ChapterNode("ch_g2", subjectId, batchId, "Ch 02 · World Population Distribution & Density", 2, 2, 2, isNew = true, releasedAtMillis = baseTimeMs + 30L * 3600_000L),
        )
        "sub_polity" -> listOf(
            ChapterNode("ch_p1", subjectId, batchId, "Ch 01 · The End of Bipolarity", 1, 2, 2, isNew = false, releasedAtMillis = baseTimeMs),
            ChapterNode("ch_p2", subjectId, batchId, "Ch 02 · Indian Constitution & Key Amendments", 2, 2, 1, isNew = true, releasedAtMillis = baseTimeMs + 28L * 3600_000L),
        )
        "sub_economics" -> listOf(
            ChapterNode("ch_e1", subjectId, batchId, "Ch 01 · Introduction to Microeconomics", 1, 2, 2, isNew = false, releasedAtMillis = baseTimeMs),
        )
        "sub_hindi" -> listOf(
            ChapterNode("ch_hi1", subjectId, batchId, "Gadya Khand · Baatchit & Usne Kaha Tha", 1, 2, 1, isNew = false, releasedAtMillis = baseTimeMs),
            ChapterNode("ch_hi2", subjectId, batchId, "Vyakaran · Sandhi & Samas One Shot", 2, 1, 1, isNew = true, releasedAtMillis = baseTimeMs + 40L * 3600_000L),
        )
        "sub_english" -> listOf(
            ChapterNode("ch_en1", subjectId, batchId, "Prose 01 · Indian Civilization and Culture", 1, 2, 2, isNew = false, releasedAtMillis = baseTimeMs),
        )
        else -> emptyList()
    }

    fun lecturesForJeet(batchId: String, subjectId: String, chapterId: String): List<LectureNode> = when (chapterId) {
        "ch_h1" -> listOf(
            LectureNode(
                id = "lec_h1_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "History", chapterTitle = "Bricks, Beads & Bones",
                batchId = batchId,
                title = "L-01: Harappan Town Planning & Major Sites (Hindi One Shot)",
                description = "Complete Bihar Board 12th History Chapter 1 breakdown with Mohanjodaro, Lothal, Kalibangan map points, and 15 repeated objective PYQs.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 1, durationSeconds = 2530,
                youtubeId = YT_PLAYER_DEMO, isFreePreview = true, releasedAtMillis = baseTimeMs,
                attachments = listOf(
                    LectureAttachment("Harappan Handwritten Notes (Hindi)", "PDF", SAMPLE_PDF_URL, "1.8 MB"),
                    LectureAttachment("DPP #01 · 25 Board MCQs", "DPP", SAMPLE_PDF_URL, "620 KB"),
                ),
            ),
            LectureNode(
                id = "lec_h1_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "History", chapterTitle = "Bricks, Beads & Bones",
                batchId = batchId,
                title = "L-02: Seals, Script, Trade & Decline Theories",
                description = "Covers Pashupati seal, weights & measures, Mesopotamian trade links, and 2-mark/5-mark subjective framing.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 2, durationSeconds = 1985,
                youtubeId = YT_BUNNY_HD, releasedAtMillis = baseTimeMs + 4L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("Seals & Trade Revision Sheet", "PDF", SAMPLE_PDF_URL, "1.1 MB"),
                ),
            ),
            LectureNode(
                id = "lec_h1_03", chapterId = chapterId, subjectId = subjectId,
                subjectName = "History", chapterTitle = "Bricks, Beads & Bones",
                batchId = batchId,
                title = "L-03: 50 VVI Objective Questions Practice Session",
                description = "Rapid-fire Bihar Board 2027 expected MCQs with memory tricks and elimination techniques.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 3, durationSeconds = 1520,
                youtubeId = YT_SHORT_DEMO, releasedAtMillis = baseTimeMs + 9L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("50 VVI Objective Answer Key", "DPP", SAMPLE_PDF_URL, "840 KB"),
                ),
            ),
        )
        "ch_h2" -> listOf(
            LectureNode(
                id = "lec_h2_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "History", chapterTitle = "Kings, Farmers & Towns",
                batchId = batchId,
                title = "L-01: 16 Mahajanapadas & Mauryan Empire Essentials",
                description = "Magadha rise, Ashoka's Dhamma, Arthashastra, and inscription decoding for high board scores.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 1, durationSeconds = 2240,
                youtubeId = YT_BUNNY_HD, releasedAtMillis = baseTimeMs + 18L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("Mauryan Empire Notes (Hindi)", "PDF", SAMPLE_PDF_URL, "2.0 MB"),
                ),
            ),
            LectureNode(
                id = "lec_h2_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "History", chapterTitle = "Kings, Farmers & Towns",
                batchId = batchId,
                title = "L-02: Gupta Period, Coins & Land Grants",
                description = "Numismatics, Prashastis, and important 5-mark board exam answers explained line by line.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 2, durationSeconds = 1790,
                youtubeId = YT_PLAYER_DEMO, releasedAtMillis = baseTimeMs + 22L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("Gupta Period PYQ Sheet", "PDF", SAMPLE_PDF_URL, "910 KB"),
                ),
            ),
        )
        "ch_h3" -> listOf(
            LectureNode(
                id = "lec_h3_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "History", chapterTitle = "Bhakti-Sufi Traditions",
                batchId = batchId,
                title = "L-01: Alvars, Nayanars, Kabir & Guru Nanak Dev",
                description = "Saguna vs Nirguna bhakti traditions and exact timeline chart for quick exam revision.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 1, durationSeconds = 2010,
                youtubeId = YT_SHORT_DEMO, releasedAtMillis = baseTimeMs + 48L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("Bhakti-Sufi Timeline PDF", "PDF", SAMPLE_PDF_URL, "1.3 MB"),
                ),
            ),
            LectureNode(
                id = "lec_h3_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "History", chapterTitle = "Bhakti-Sufi Traditions",
                batchId = batchId,
                title = "L-02: Chishti Silsila & Sufi Philosophy Rapid Revision",
                description = "Short-note preparation for Khwaja Moinuddin Chishti, Nizamuddin Auliya, and qawwali culture.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 2, durationSeconds = 1410,
                youtubeId = YT_CLASSIC, releasedAtMillis = baseTimeMs + 50L * 3600_000L,
            ),
        )
        "ch_g1" -> listOf(
            LectureNode(
                id = "lec_g1_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Geography", chapterTitle = "Human Geography",
                batchId = batchId,
                title = "L-01: Determinism, Possibilism & Neo-Determinism",
                description = "Crystal-clear examples comparing Ratzel, Vidal de la Blache, and Griffith Taylor.",
                teacherName = "Anita Verma Ma'am", orderIndex = 1, durationSeconds = 1860,
                youtubeId = YT_BUNNY_HD, releasedAtMillis = baseTimeMs,
                attachments = listOf(
                    LectureAttachment("Human Geography Summary PDF", "PDF", SAMPLE_PDF_URL, "1.2 MB"),
                    LectureAttachment("Board Map Marking Checklist", "NOTES", SAMPLE_PDF_URL, "540 KB"),
                ),
            ),
            LectureNode(
                id = "lec_g1_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Geography", chapterTitle = "Human Geography",
                batchId = batchId,
                title = "L-02: Fields & Subfields + 20 Board MCQs",
                description = "Full conceptual table and practice MCQs with instant explanations.",
                teacherName = "Anita Verma Ma'am", orderIndex = 2, durationSeconds = 1320,
                youtubeId = YT_PLAYER_DEMO, releasedAtMillis = baseTimeMs + 6L * 3600_000L,
            ),
        )
        "ch_g2" -> listOf(
            LectureNode(
                id = "lec_g2_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Geography", chapterTitle = "World Population",
                batchId = batchId,
                title = "L-01: Density Factors & Demographic Transition Theory",
                description = "Diagram-based explanation of all 3 stages of demographic transition.",
                teacherName = "Anita Verma Ma'am", orderIndex = 1, durationSeconds = 2150,
                youtubeId = YT_SHORT_DEMO, releasedAtMillis = baseTimeMs + 30L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("Population Diagrams PDF", "PDF", SAMPLE_PDF_URL, "1.5 MB"),
                    LectureAttachment("DPP #02 · World Population", "DPP", SAMPLE_PDF_URL, "490 KB"),
                ),
            ),
            LectureNode(
                id = "lec_g2_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Geography", chapterTitle = "World Population",
                batchId = batchId,
                title = "L-02: Migration Push & Pull Factors",
                description = "Key definitions and long-answer format for Bihar Board 2027.",
                teacherName = "Anita Verma Ma'am", orderIndex = 2, durationSeconds = 1580,
                youtubeId = YT_BUNNY_HD, releasedAtMillis = baseTimeMs + 34L * 3600_000L,
            ),
        )
        "ch_p1" -> listOf(
            LectureNode(
                id = "lec_p1_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Political Science", chapterTitle = "End of Bipolarity",
                batchId = batchId,
                title = "L-01: USSR Disintegration & Shock Therapy",
                description = "Causes and consequences of Soviet collapse explained with simple flowcharts.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 1, durationSeconds = 2040,
                youtubeId = YT_PLAYER_DEMO, releasedAtMillis = baseTimeMs,
                attachments = listOf(
                    LectureAttachment("Bipolarity Flowchart Notes", "PDF", SAMPLE_PDF_URL, "1.0 MB"),
                ),
            ),
            LectureNode(
                id = "lec_p1_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Political Science", chapterTitle = "End of Bipolarity",
                batchId = batchId,
                title = "L-02: India-Russia Relations & Key PYQs",
                description = "Most asked 2-mark and 5-mark questions from the last 10 board papers.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 2, durationSeconds = 1490,
                youtubeId = YT_SHORT_DEMO, releasedAtMillis = baseTimeMs + 5L * 3600_000L,
            ),
        )
        "ch_p2" -> listOf(
            LectureNode(
                id = "lec_p2_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Political Science", chapterTitle = "Indian Constitution",
                batchId = batchId,
                title = "L-01: Fundamental Rights & Key Amendments",
                description = "High-yield articles (12-35, 42nd, 44th, 73rd, 86th) memorized fast.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 1, durationSeconds = 1920,
                youtubeId = YT_BUNNY_HD, releasedAtMillis = baseTimeMs + 28L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("Important Articles Sheet", "PDF", SAMPLE_PDF_URL, "780 KB"),
                ),
            ),
            LectureNode(
                id = "lec_p2_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Political Science", chapterTitle = "Indian Constitution",
                batchId = batchId,
                title = "L-02: Top 30 Polity Objective Questions",
                description = "Quick drill session before weekly test.",
                teacherName = "Rajesh Kumar Sir", orderIndex = 2, durationSeconds = 1360,
                youtubeId = YT_PLAYER_DEMO, releasedAtMillis = baseTimeMs + 31L * 3600_000L,
            ),
        )
        "ch_e1" -> listOf(
            LectureNode(
                id = "lec_e1_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Economics", chapterTitle = "Intro to Microeconomics",
                batchId = batchId,
                title = "L-01: Central Problems & PPC Curve",
                description = "What, how, and for whom to produce with clean graph explanations.",
                teacherName = "Anita Verma Ma'am", orderIndex = 1, durationSeconds = 1690,
                youtubeId = YT_PLAYER_DEMO, releasedAtMillis = baseTimeMs,
                attachments = listOf(
                    LectureAttachment("PPC Graph Notes PDF", "PDF", SAMPLE_PDF_URL, "950 KB"),
                ),
            ),
            LectureNode(
                id = "lec_e1_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Economics", chapterTitle = "Intro to Microeconomics",
                batchId = batchId,
                title = "L-02: Opportunity Cost & Marginal Utility",
                description = "Numerical-free intuitive explanation tailored for Arts students.",
                teacherName = "Anita Verma Ma'am", orderIndex = 2, durationSeconds = 1420,
                youtubeId = YT_SHORT_DEMO, releasedAtMillis = baseTimeMs + 3L * 3600_000L,
            ),
        )
        "ch_hi1" -> listOf(
            LectureNode(
                id = "lec_hi1_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Hindi (100 Marks)", chapterTitle = "Baatchit & Usne Kaha Tha",
                batchId = batchId,
                title = "L-01: Baatchit (Balkrishna Bhatt) Line Summary",
                description = "Writer intro, central theme, and 20 board objective questions.",
                teacherName = "Vikash Singh Sir", orderIndex = 1, durationSeconds = 1540,
                youtubeId = YT_BUNNY_HD, releasedAtMillis = baseTimeMs,
                attachments = listOf(
                    LectureAttachment("Hindi Gadya Summary PDF", "PDF", SAMPLE_PDF_URL, "1.1 MB"),
                ),
            ),
            LectureNode(
                id = "lec_hi1_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Hindi (100 Marks)", chapterTitle = "Baatchit & Usne Kaha Tha",
                batchId = batchId,
                title = "L-02: Usne Kaha Tha — Character Sketch & PYQs",
                description = "Lehna Singh character analysis and important subjective lines.",
                teacherName = "Vikash Singh Sir", orderIndex = 2, durationSeconds = 1710,
                youtubeId = YT_PLAYER_DEMO, releasedAtMillis = baseTimeMs + 8L * 3600_000L,
            ),
        )
        "ch_hi2" -> listOf(
            LectureNode(
                id = "lec_hi2_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "Hindi (100 Marks)", chapterTitle = "Sandhi & Samas",
                batchId = batchId,
                title = "L-01: Sandhi & Samas 1-Shot Shortcut Tricks",
                description = "Score full marks in Hindi grammar with simple visual rules.",
                teacherName = "Vikash Singh Sir", orderIndex = 1, durationSeconds = 1880,
                youtubeId = YT_SHORT_DEMO, releasedAtMillis = baseTimeMs + 40L * 3600_000L,
                attachments = listOf(
                    LectureAttachment("Vyakaran Formula Sheet", "PDF", SAMPLE_PDF_URL, "680 KB"),
                ),
            ),
        )
        "ch_en1" -> listOf(
            LectureNode(
                id = "lec_en1_01", chapterId = chapterId, subjectId = subjectId,
                subjectName = "English (100 Marks)", chapterTitle = "Indian Civilization & Culture",
                batchId = batchId,
                title = "L-01: Complete Summary & Explanation (Bilingual)",
                description = "Mahatma Gandhi's prose explained in easy Hindi + English for 5-mark answers.",
                teacherName = "Vikash Singh Sir", orderIndex = 1, durationSeconds = 1620,
                youtubeId = YT_PLAYER_DEMO, releasedAtMillis = baseTimeMs,
                attachments = listOf(
                    LectureAttachment("English Prose Summary PDF", "PDF", SAMPLE_PDF_URL, "890 KB"),
                ),
            ),
            LectureNode(
                id = "lec_en1_02", chapterId = chapterId, subjectId = subjectId,
                subjectName = "English (100 Marks)", chapterTitle = "Indian Civilization & Culture",
                batchId = batchId,
                title = "L-02: Expected Objective & Short Answers",
                description = "Top 25 English objective questions from Bihar Board 2018-2026.",
                teacherName = "Vikash Singh Sir", orderIndex = 2, durationSeconds = 1280,
                youtubeId = YT_BUNNY_HD, releasedAtMillis = baseTimeMs + 4L * 3600_000L,
            ),
        )
        else -> emptyList()
    }

    fun liveSessionsForJeet(batchId: String = "jeet_bihar_12_arts"): List<LiveSessionNode> {
        val now = System.currentTimeMillis()
        return listOf(
            LiveSessionNode(
                id = "live_hist_marathon",
                batchId = batchId,
                title = "LIVE: History Ch 1–3 Rapid Revision & Doubt Desk",
                subjectName = "History",
                teacherName = "Rajesh Kumar Sir",
                youtubeId = YT_PLAYER_DEMO,
                status = "LIVE",
                scheduledStartMillis = now - 15L * 60_000L,
                isChatEnabled = true,
            ),
            LiveSessionNode(
                id = "live_geo_maps",
                batchId = batchId,
                title = "Geography Map Work Special (5 Marks Guaranteed)",
                subjectName = "Geography",
                teacherName = "Anita Verma Ma'am",
                youtubeId = YT_BUNNY_HD,
                status = "UPCOMING",
                scheduledStartMillis = now + 3L * 3600_000L,
                isChatEnabled = true,
            ),
            LiveSessionNode(
                id = "live_hindi_grammar",
                batchId = batchId,
                title = "Hindi Vyakaran Mega Poll & Answer Writing",
                subjectName = "Hindi (100 Marks)",
                teacherName = "Vikash Singh Sir",
                youtubeId = YT_SHORT_DEMO,
                status = "UPCOMING",
                scheduledStartMillis = now + 26L * 3600_000L,
                isChatEnabled = true,
            ),
        )
    }

    /**
     * Converts legacy flat `BatchSubjectFolder` records (e.g., from `batch_chapters`) into
     * normalized Subject/Chapter/Lecture nodes so every existing batch opens the exact same Classroom.
     */
    fun convertLegacyFolders(
        batchId: String,
        folders: List<BatchSubjectFolder>,
    ): Triple<List<SubjectNode>, Map<String, List<ChapterNode>>, Map<String, List<LectureNode>>> {
        val subjects = mutableListOf<SubjectNode>()
        val chaptersBySubject = mutableMapOf<String, List<ChapterNode>>()
        val lecturesByChapter = mutableMapOf<String, List<LectureNode>>()

        folders.forEachIndexed { sIdx, folder ->
            val subId = folder.id.ifBlank { "sub_$sIdx" }
            val chapters = folder.chapters.mapIndexed { cIdx, ch ->
                val chId = ch.id.ifBlank { "${subId}_ch_$cIdx" }
                val attachments = if (ch.pdfUrl.isNotBlank()) {
                    listOf(
                        LectureAttachment(
                            title = "${ch.title} Notes",
                            type = "PDF",
                            url = ch.pdfUrl,
                            sizeLabel = "PDF",
                        )
                    )
                } else emptyList()
                val lecture = LectureNode(
                    id = "${chId}_lec_1",
                    chapterId = chId,
                    subjectId = subId,
                    subjectName = folder.subjectName,
                    chapterTitle = ch.title,
                    batchId = batchId,
                    title = ch.title,
                    description = "Watch lecture and download attached PDF notes inside your unlocked Classroom.",
                    teacherName = "DevSam Faculty",
                    orderIndex = 1,
                    durationSeconds = 0,
                    youtubeUrl = ch.videoUrl,
                    attachments = attachments,
                )
                lecturesByChapter[chId] = listOf(lecture)
                ChapterNode(
                    id = chId,
                    subjectId = subId,
                    batchId = batchId,
                    title = ch.title,
                    orderIndex = cIdx + 1,
                    lectureCount = ch.lectureCount.coerceAtLeast(1),
                    pdfCount = ch.pdfCount.coerceAtLeast(attachments.size),
                )
            }
            chaptersBySubject[subId] = chapters
            subjects.add(
                SubjectNode(
                    id = subId,
                    batchId = batchId,
                    title = folder.subjectName,
                    iconKey = folder.iconKey,
                    orderIndex = sIdx + 1,
                    chapterCount = chapters.size.coerceAtLeast(folder.chapterCount),
                    lectureCount = chapters.sumOf { it.lectureCount },
                    pdfCount = chapters.sumOf { it.pdfCount },
                )
            )
        }
        return Triple(subjects, chaptersBySubject, lecturesByChapter)
    }
}
