package com.muyu.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppResultTest {

    @Test
    fun `getOrNull and map transform success values`() {
        val initial: AppResult<Int> = AppResult.Success(21)
        val mapped = initial.map { value -> value * 2 }

        assertEquals(42, mapped.getOrNull())
    }

    @Test
    fun `failure propagates through map and fold`() {
        val error = AppError.Validation("Invalid input")
        val failed: AppResult<Int> = AppResult.Failure(error)

        val mapped = failed.map { value -> value + 1 }
        val folded = mapped.fold(
            onSuccess = { value -> "ok:$value" },
            onFailure = { failure -> "err:${failure.message}" }
        )

        assertNull(mapped.getOrNull())
        assertEquals("err:Invalid input", folded)
    }
}
