package com.example.device

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class ActiveCallCommand {
    MUTE,
    UNMUTE,
    SPEAKER_ON,
    SPEAKER_OFF,
    END
}

object ActiveCallCommandBus {
    private val mutableCommands = MutableSharedFlow<ActiveCallCommand>(extraBufferCapacity = 8)
    val commands = mutableCommands.asSharedFlow()

    fun dispatch(command: ActiveCallCommand): Boolean {
        if (mutableCommands.subscriptionCount.value == 0) return false
        return mutableCommands.tryEmit(command)
    }
}
