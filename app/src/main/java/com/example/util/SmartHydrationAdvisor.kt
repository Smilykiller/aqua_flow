package com.example.util

import com.example.data.model.Trimester
import java.util.Calendar

data class HydrationAdvice(
    val title: String,
    val message: String,
    val timeSlotTag: String,
    val iconType: String // MORNING, AFTERNOON, EVENING, MATERNAL, GOAL_MET
)

object SmartHydrationAdvisor {

    fun getAdvice(
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        isPregnant: Boolean = false,
        trimester: Trimester = Trimester.FIRST,
        completionPercent: Float = 0f,
        tipIndex: Int = 0
    ): HydrationAdvice {
        val pool = mutableListOf<HydrationAdvice>()

        // 1. Maternal Mode overrides and additions
        if (isPregnant) {
            when (trimester) {
                Trimester.FIRST -> pool.add(
                    HydrationAdvice(
                        title = "1st Trimester Morning Sickness Relief",
                        message = "Small, chilled sips with lemon or ginger help soothe nausea while supporting rapid early plasma expansion (+40%).",
                        timeSlotTag = "Maternal Care",
                        iconType = "MATERNAL"
                    )
                )
                Trimester.SECOND -> pool.add(
                    HydrationAdvice(
                        title = "2nd Trimester Amniotic Renewal",
                        message = "Amniotic fluid completely recycles every few hours. Steady, continuous fluid intake maintains baby's protective cushion.",
                        timeSlotTag = "Maternal Care",
                        iconType = "MATERNAL"
                    )
                )
                Trimester.THIRD -> pool.add(
                    HydrationAdvice(
                        title = "3rd Trimester Contraction Prevention",
                        message = "Dehydration is the primary trigger for false labor (Braxton Hicks). Drinking water also flushes excess sodium to ease swollen ankles.",
                        timeSlotTag = "Maternal Care",
                        iconType = "MATERNAL"
                    )
                )
            }
        }

        // 2. Goal completion state
        if (completionPercent >= 1.0f) {
            pool.add(
                HydrationAdvice(
                    title = "Daily Goal Accomplished!",
                    message = "Your cells are in optimal osmotic balance. Enjoy gentle sips as thirsty, and rest easy tonight.",
                    timeSlotTag = "Achievement",
                    iconType = "GOAL_MET"
                )
            )
        }

        // 3. Time-of-day slots
        when (currentHour) {
            in 6..9 -> {
                pool.add(
                    HydrationAdvice(
                        title = "Morning Metabolic Awakening",
                        message = "Kickstart your metabolism with 500 mL upon waking to rehydrate after hours of overnight respiration.",
                        timeSlotTag = "6 AM - 10 AM",
                        iconType = "MORNING"
                    )
                )
                pool.add(
                    HydrationAdvice(
                        title = "Pre-Breakfast Hydration",
                        message = "Drinking a glass of room-temperature water 20 minutes before breakfast primes your digestive enzymes.",
                        timeSlotTag = "Morning Tip",
                        iconType = "MORNING"
                    )
                )
            }
            in 10..12 -> {
                pool.add(
                    HydrationAdvice(
                        title = "Midday Cognitive Focus",
                        message = "A 1% drop in hydration can reduce working memory and alertness. Keep a bottle in reach while working.",
                        timeSlotTag = "10 AM - 1 PM",
                        iconType = "AFTERNOON"
                    )
                )
            }
            in 13..16 -> {
                pool.add(
                    HydrationAdvice(
                        title = "Afternoon Slump Buster",
                        message = "Combat afternoon sluggishness with a chilled glass. Often, midday fatigue is mild dehydration in disguise.",
                        timeSlotTag = "1 PM - 4 PM",
                        iconType = "AFTERNOON"
                    )
                )
                if (completionPercent < 0.4f) {
                    pool.add(
                        HydrationAdvice(
                            title = "Pacing Reminder",
                            message = "You're slightly behind your daily pace. A steady 300 mL sip now puts you back on schedule.",
                            timeSlotTag = "Pacing Alert",
                            iconType = "AFTERNOON"
                        )
                    )
                }
            }
            in 17..19 -> {
                pool.add(
                    HydrationAdvice(
                        title = "Late Afternoon Buffer",
                        message = "Recharge your hydration buffer after afternoon activities and daily commute before evening dinner.",
                        timeSlotTag = "4 PM - 7 PM",
                        iconType = "AFTERNOON"
                    )
                )
            }
            in 20..22 -> {
                pool.add(
                    HydrationAdvice(
                        title = "Evening Wind-Down",
                        message = "Taper off heavy fluid intake to prevent nighttime sleep disruption while maintaining cellular comfort.",
                        timeSlotTag = "7 PM - Bed",
                        iconType = "EVENING"
                    )
                )
            }
            else -> {
                pool.add(
                    HydrationAdvice(
                        title = "Nighttime Rest & Recovery",
                        message = "Restorative sleep mode. Keep a glass of water on your bedside table for gentle night sips.",
                        timeSlotTag = "Night Hours",
                        iconType = "EVENING"
                    )
                )
            }
        }

        // Return circular indexed advice
        val safeIndex = Math.floorMod(tipIndex, pool.size.coerceAtLeast(1))
        return pool[safeIndex]
    }
}
