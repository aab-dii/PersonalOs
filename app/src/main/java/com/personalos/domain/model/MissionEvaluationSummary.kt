package com.personalos.domain.model

import com.personalos.domain.model.growth.LifeDomain

data class MissionEvaluationItem(
    val lifeDomainId: String?,
    val domainName: String,
    val missionStatement: String?,
    val isArchived: Boolean,
    val isUnassigned: Boolean,
    val actualMinutes: Long,
    val plannedMinutes: Long,
    val completedActivityCount: Int,
    val shareOfActualPercent: Int,
    val activities: List<ActualActivity>,
)

data class MissionEvaluationSummary(
    val startDate: String,
    val endDate: String,
    val totalActualMinutes: Long,
    val totalPlannedMinutes: Long,
    val totalCompletedActivities: Int,
    val missionBreakdown: List<MissionEvaluationItem>,
) {
    companion object {
        private const val MILLIS_PER_MINUTE = 60_000L

        fun create(
            startDate: String,
            endDate: String,
            domains: List<LifeDomain>,
            timeBlocks: List<TimeBlock>,
            actualActivities: List<ActualActivity>,
        ): MissionEvaluationSummary {
            val domainsById = domains.associateBy { it.id }
            val activitiesInRange = actualActivities.filter { it.date in startDate..endDate }
            val nonCancelledBlocks = timeBlocks.filter {
                it.date in startDate..endDate && it.status != TimeBlockStatus.CANCELLED
            }

            val totalActualMins = activitiesInRange.sumOf { it.durationMillis } / MILLIS_PER_MINUTE
            val totalPlannedMins = nonCancelledBlocks.sumOf { it.durationMillis } / MILLIS_PER_MINUTE

            val actualByDomain = activitiesInRange.groupBy { it.lifeDomainId }
            val plannedByDomain = nonCancelledBlocks.groupBy { it.lifeDomainId }

            val allDomainKeys = LinkedHashSet<String?>().apply {
                domains.filter { !it.isArchived }.forEach { add(it.id) }
                addAll(actualByDomain.keys)
                addAll(plannedByDomain.keys)
            }

            val items = allDomainKeys.mapNotNull { domainId ->
                val domain = domainId?.let { domainsById[it] }
                val domainActivities = actualByDomain[domainId].orEmpty()
                val domainBlocks = plannedByDomain[domainId].orEmpty()

                val actualMins = domainActivities.sumOf { it.durationMillis } / MILLIS_PER_MINUTE
                val plannedMins = domainBlocks.sumOf { it.durationMillis } / MILLIS_PER_MINUTE
                val hasActivityOrPlan = domainActivities.isNotEmpty() || domainBlocks.isNotEmpty()

                if (domainId == null && !hasActivityOrPlan) {
                    return@mapNotNull null
                }
                if (domain != null && domain.isArchived && !hasActivityOrPlan) {
                    return@mapNotNull null
                }

                val sharePct = if (totalActualMins > 0L) {
                    ((actualMins * 100.0) / totalActualMins).toInt().coerceIn(0, 100)
                } else {
                    0
                }

                MissionEvaluationItem(
                    lifeDomainId = domainId,
                    domainName = when {
                        domainId == null -> "Unassigned"
                        domain == null -> "Removed Mission"
                        domain.isArchived -> "${domain.name} (Archived)"
                        else -> domain.name
                    },
                    missionStatement = domain?.mission,
                    isArchived = domain?.isArchived == true,
                    isUnassigned = domainId == null || domain == null,
                    actualMinutes = actualMins,
                    plannedMinutes = plannedMins,
                    completedActivityCount = domainActivities.size,
                    shareOfActualPercent = sharePct,
                    activities = domainActivities.sortedByDescending { it.startAt ?: it.createdAt },
                )
            }.sortedWith(
                compareByDescending<MissionEvaluationItem> { it.actualMinutes }
                    .thenByDescending { it.plannedMinutes }
                    .thenBy { it.isUnassigned }
                    .thenBy { it.domainName },
            )

            return MissionEvaluationSummary(
                startDate = startDate,
                endDate = endDate,
                totalActualMinutes = totalActualMins,
                totalPlannedMinutes = totalPlannedMins,
                totalCompletedActivities = activitiesInRange.size,
                missionBreakdown = items,
            )
        }
    }
}
