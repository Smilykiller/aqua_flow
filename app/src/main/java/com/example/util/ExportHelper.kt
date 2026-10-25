package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import java.util.Locale

object ExportHelper {

    data class DaySummary(
        val dateString: String,
        val totalMl: Int,
        val targetMl: Int,
        val logCount: Int
    )

    fun generateCsv(
        userProfile: UserProfile,
        reportTitle: String,
        summaries: List<DaySummary>,
        allLogs: List<WaterLog>
    ): String {
        val sb = StringBuilder()
        sb.append("=== AquaFlow Hydration Report ===\n")
        sb.append("Report Scope,$reportTitle\n")
        sb.append("Generated Date,${DateUtils.getTodayDateString()}\n")
        sb.append("User Name,${userProfile.name}\n")
        sb.append("Weight (kg),${userProfile.weightKg}\n")
        sb.append("Daily Goal (mL),${userProfile.dailyTargetMl}\n")
        sb.append("Pregnancy Mode,${if (userProfile.isPregnant) "Active (${userProfile.trimester.name})" else "Off"}\n\n")

        sb.append("=== Daily Aggregate Summary ===\n")
        sb.append("Date,Total (mL),Target (mL),Completion (%),Log Count\n")
        summaries.forEach { day ->
            val percent = if (day.targetMl > 0) ((day.totalMl.toFloat() / day.targetMl) * 100).toInt() else 0
            sb.append("${day.dateString},${day.totalMl},${day.targetMl},$percent%,${day.logCount}\n")
        }

        sb.append("\n=== Detailed Intake Logs ===\n")
        sb.append("Timestamp,Date,Time,Amount (mL),Beverage\n")
        allLogs.forEach { log ->
            sb.append("${log.timestamp},${log.dateString},${DateUtils.formatTimestampTime(log.timestamp)},${log.amountMl},${log.beverageType.displayName}\n")
        }

        return sb.toString()
    }

    fun generateTextSummary(
        userProfile: UserProfile,
        reportTitle: String,
        summaries: List<DaySummary>
    ): String {
        val sb = StringBuilder()
        val totalIntake = summaries.sumOf { it.totalMl }
        val avgIntake = if (summaries.isNotEmpty()) totalIntake / summaries.size else 0
        val target = userProfile.dailyTargetMl
        val daysMetGoal = summaries.count { it.totalMl >= it.targetMl }

        sb.append("💧 AQUAFLOW HYDRATION REPORT 💧\n")
        sb.append("====================================\n")
        sb.append("Period: $reportTitle\n")
        sb.append("User: ${userProfile.name} | Goal: $target mL/day\n")
        if (userProfile.isPregnant) {
            sb.append("Maternal Mode: Active (${userProfile.trimester.name.lowercase().replaceFirstChar { it.uppercase() }} Trimester)\n")
        }
        sb.append("====================================\n\n")

        sb.append("📊 KEY HIGHLIGHTS\n")
        sb.append("• Total Consumed: ${String.format(Locale.getDefault(), "%,d", totalIntake)} mL\n")
        sb.append("• Daily Average: ${String.format(Locale.getDefault(), "%,d", avgIntake)} mL\n")
        sb.append("• Goal Success Rate: $daysMetGoal / ${summaries.size} days (${if (summaries.isNotEmpty()) (daysMetGoal * 100 / summaries.size) else 0}%)\n\n")

        sb.append("📅 DAILY BREAKDOWN\n")
        summaries.forEach { day ->
            val percent = if (day.targetMl > 0) (day.totalMl * 100 / day.targetMl) else 0
            val statusIcon = if (percent >= 100) "✅" else if (percent >= 50) "🔹" else "⚠️"
            sb.append("$statusIcon ${DateUtils.formatDisplayDate(day.dateString)}: ${day.totalMl} / ${day.targetMl} mL ($percent%)\n")
        }

        sb.append("\nStay healthy and hydrated with AquaFlow!")
        return sb.toString()
    }

    fun shareReport(
        context: Context,
        title: String,
        content: String,
        mimeType: String = "text/plain"
    ) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TITLE, title)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
            type = mimeType
        }
        val shareIntent = Intent.createChooser(sendIntent, "Export $title via")
        shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(shareIntent)
    }
}
