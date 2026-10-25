package com.example.util

import com.example.data.model.Trimester

data class WellnessTip(
    val title: String,
    val description: String,
    val category: String
)

data class TrimesterGuideline(
    val trimester: Trimester,
    val name: String,
    val weeksRange: String,
    val recommendedBonusMl: Int,
    val clinicalRationale: String,
    val primaryFocus: String,
    val tips: List<WellnessTip>
)

object MaternalWellnessGuide {
    fun getGuideline(trimester: Trimester): TrimesterGuideline {
        return when (trimester) {
            Trimester.FIRST -> TrimesterGuideline(
                trimester = Trimester.FIRST,
                name = "1st Trimester",
                weeksRange = "Weeks 1–12",
                recommendedBonusMl = 200,
                clinicalRationale = "Supports early embryonic fluids, expansion of maternal plasma volume (+40%), and placental tissue vascularization.",
                primaryFocus = "Nausea Relief & Small Frequent Sips",
                tips = listOf(
                    WellnessTip(
                        title = "Sip Small & Cold",
                        description = "Gulping large volumes can trigger morning nausea. Take small, chilled sips throughout the day using a straw or insulated tumbler.",
                        category = "Symptom Relief"
                    ),
                    WellnessTip(
                        title = "Natural Citrus & Ginger Infusions",
                        description = "If plain water triggers nausea or metallic taste, infuse lemon, mint, or ginger to settle gastric sensitivity.",
                        category = "Hydration Strategy"
                    ),
                    WellnessTip(
                        title = "Electrolyte Replenishment",
                        description = "If experiencing morning sickness, sip coconut water or light herbal tea to restore essential sodium and potassium.",
                        category = "Clinical Insight"
                    ),
                    WellnessTip(
                        title = "Early Plasma Expansion",
                        description = "Your cardiovascular system expands rapidly. Adequate fluid prevents early pregnancy lightheadedness and headaches.",
                        category = "Maternal Physiology"
                    )
                )
            )
            Trimester.SECOND -> TrimesterGuideline(
                trimester = Trimester.SECOND,
                name = "2nd Trimester",
                weeksRange = "Weeks 13–26",
                recommendedBonusMl = 300,
                clinicalRationale = "Crucial for continuous amniotic fluid turnover (regenerated every few hours) and supporting peak blood circulation.",
                primaryFocus = "Amniotic Fluid & Vascular Volume",
                tips = listOf(
                    WellnessTip(
                        title = "Amniotic Fluid Renewal",
                        description = "Your body completely recycles amniotic fluid several times daily. Consistent water intake guarantees healthy fluid cushion for baby.",
                        category = "Maternal Physiology"
                    ),
                    WellnessTip(
                        title = "Urinary Tract Health",
                        description = "Elevated progesterone relaxes urinary tract muscles. Abundant fluid regularly flushes out bacteria and helps prevent maternal UTIs.",
                        category = "Clinical Insight"
                    ),
                    WellnessTip(
                        title = "Digestive Ease & Fiber Synergy",
                        description = "Hormones slow digestive transit. Combine high fluid intake with dietary fiber to naturally prevent pregnancy constipation.",
                        category = "Symptom Relief"
                    ),
                    WellnessTip(
                        title = "Activity Hydration Buffer",
                        description = "Maintain fluid consistency before, during, and after light prenatal walking, prenatal yoga, or stretching routines.",
                        category = "Hydration Strategy"
                    )
                )
            )
            Trimester.THIRD -> TrimesterGuideline(
                trimester = Trimester.THIRD,
                name = "3rd Trimester",
                weeksRange = "Weeks 27–40+",
                recommendedBonusMl = 400,
                clinicalRationale = "Essential for peak fetal mass, optimal amniotic fluid indices (AFI), and preventing dehydration-induced uterine contractions.",
                primaryFocus = "Braxton Hicks Prevention & Edema Relief",
                tips = listOf(
                    WellnessTip(
                        title = "Prevent False Labor Contractions",
                        description = "Dehydration is the #1 trigger for Braxton Hicks contractions. Drink a large glass of water immediately if you feel tightening.",
                        category = "Clinical Insight"
                    ),
                    WellnessTip(
                        title = "Flush Swelling & Edema",
                        description = "Counter-intuitively, drinking more water assists kidney filtration and flushes sodium, noticeably reducing swollen feet and ankles.",
                        category = "Symptom Relief"
                    ),
                    WellnessTip(
                        title = "Front-Load Intake for Restful Sleep",
                        description = "Drink 70% of your daily fluids before 6:00 PM and taper off before bed to minimize midnight bathroom interruptions.",
                        category = "Hydration Strategy"
                    ),
                    WellnessTip(
                        title = "Prime for Delivery & Lactation",
                        description = "Adequate hydration maintains pelvic tissue elasticity for labor and primes your body for early postpartum lactation.",
                        category = "Maternal Physiology"
                    )
                )
            )
        }
    }
}
