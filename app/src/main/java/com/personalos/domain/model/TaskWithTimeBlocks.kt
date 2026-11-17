package com.personalos.domain.model

data class TaskWithTimeBlocks(
    val task: Task,
    val timeBlocks: List<TimeBlock>,
)
