package io.github.guluevruslan.bybb.data

import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

// A background collector of a repository flow. Stop it before closing the
// database so that Room never queries a connection that is being torn down.
class CollectedFlow<T>(
    val channel: ReceiveChannel<T>,
    private val job: Job,
) {
    suspend fun stop() {
        job.cancelAndJoin()
    }
}

fun <T> TestScope.collectInBackground(flow: Flow<T>): CollectedFlow<T> {
    val channel = Channel<T>(Channel.UNLIMITED)
    val job = backgroundScope.launch { flow.collect { channel.send(it) } }
    return CollectedFlow(channel, job)
}
