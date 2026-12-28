package com.syzygyhub.example.showcase.core

import com.syzygyhub.foundation.primitives.time.SyzygyDuration
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import com.syzygyhub.foundation.primitives.time.TimeProvider

/** A clock that only moves when the showcase moves it. */
internal class HandClock(var millis: Long = 0) : TimeProvider {
    override fun now(): SyzygyTimestamp = SyzygyTimestamp(millis)

    override fun since(timestamp: SyzygyTimestamp): SyzygyDuration =
        SyzygyDuration(millis - timestamp.millisecondsSinceEpoch)
}
