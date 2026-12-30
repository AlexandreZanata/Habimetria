@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package vault.local

import kotlinx.cinterop.*
import platform.CoreFoundation.*
import platform.posix.memcpy

// The caller owns the returned dictionary or data and must CFRelease it.
internal fun cfDictionary(vararg pairs: Pair<Any?, Any?>): CFDictionaryRef = memScoped {
    val keys = allocArrayOf(*Array(pairs.size) { pairs[it].first as CPointer<*> })
    val values = allocArrayOf(*Array(pairs.size) { pairs[it].second as CPointer<*> })
    CFDictionaryCreate(null, keys.reinterpret(), values.reinterpret(), pairs.size.convert(),
        kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        ?: throw LocalStoreException("cannot create Security attributes")
}

internal fun ByteArray.toCFData(): CFDataRef {
    require(isNotEmpty()) { "empty data" }
    return usePinned {
        CFDataCreate(kCFAllocatorDefault, it.addressOf(0).reinterpret(), size.convert())
            ?: throw LocalStoreException("cannot allocate Security data")
    }
}

internal fun CFDataRef.toByteArray(): ByteArray {
    val length = CFDataGetLength(this)
    require(length in 1..Int.MAX_VALUE.toLong()) { "invalid Security data length" }
    val bytes = requireNotNull(CFDataGetBytePtr(this))
    return ByteArray(length.toInt()).apply {
        usePinned { memcpy(it.addressOf(0), bytes, length.convert()) }
    }
}
