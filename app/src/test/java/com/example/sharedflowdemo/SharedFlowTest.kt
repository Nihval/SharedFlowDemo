package com.example.sharedflowdemo

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SharedFlowTest {
    @Test
    fun valuesAreEmittedEveryTwoSecondsWithoutReplay() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val model = ViewModelProvider.create(store, object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    DemoViewModel() as T
            })[DemoViewModel::class]
            val received = mutableListOf<Int>()
            val first = launch { model.sharedFlow.take(2).toList(received) }
            advanceTimeBy(1999)
            assertEquals(emptyList<Int>(), received)
            advanceTimeBy(1)
            runCurrent()
            assertEquals(listOf(1), received)
            advanceTimeBy(2000)
            runCurrent()
            first.join()
            assertEquals(listOf(1, 2), received)
            // Emissions 3 and 4 occur without a subscriber.
            advanceTimeBy(4000)
            runCurrent()
            val next = async { model.sharedFlow.first() }
            runCurrent()
            advanceTimeBy(2000)
            runCurrent()
            assertEquals(5, next.await())
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }
}
