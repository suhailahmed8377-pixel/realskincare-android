package realskincare.app.data

/**
 * Curated evidence-based guides mirroring RealSkinCare.in educational topics.
 */
object SkincareGuidesCatalog {
    val guides: List<SkincareGuide> = listOf(
        SkincareGuide(
            title = "Zero White-Cast PA++++ Sunscreen Guide",
            badge = "Sun Defense",
            summary = "Choose lightweight, non-comedogenic organic UV filters suited for Fitzpatrick IV-VI skin and high tropical UV.",
            url = "https://realskincare.in/topics/sunscreen/",
        ),
        SkincareGuide(
            title = "Acne & Breakouts in Humid Weather",
            badge = "Clarity",
            summary = "Use pH 5.5 gentle cleansing, targeted salicylic acid or niacinamide, and avoid harsh stripping scrubs.",
            url = "https://realskincare.in/topics/acne/",
        ),
        SkincareGuide(
            title = "Dark Spots & Post-Acne Marks",
            badge = "Even Tone",
            summary = "Combine daily broad-spectrum sunscreen with gentle brightening actives rather than irritating DIY remedies.",
            url = "https://realskincare.in/topics/dark-spots/",
        ),
        SkincareGuide(
            title = "Hard-Water & Barrier Repair",
            badge = "Barrier Health",
            summary = "Counteract post-rinse tightness from hard water with lukewarm washes and ceramide-rich moisturizers.",
            url = "https://realskincare.in/topics/anti-aging/",
        ),
        SkincareGuide(
            title = "Shaving & Razor Bump Prevention",
            badge = "Grooming",
            summary = "Soften facial hair with warm water, shave with the grain, and calm skin with alcohol-free hydration.",
            url = "https://realskincare.in/topics/shaving/",
        ),
    )
}
