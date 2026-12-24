package vault.local

// Sealing is terminal, so an Inspection too large to be read back or
// exported must be refused before it, while photos can still be removed.

// Same bound manifestSnapshot and PackageVerifier enforce when reading.
internal const val MAX_SEAL_PHOTOS = 1000

// A printed photo is scaled to PREVIEW_MAX_EDGE; this is a high estimate.
private const val PRINTED_PHOTO_BYTES = 1L * 1024 * 1024
private const val PDF_BASE_BYTES = 2L * 1024 * 1024

// Room for package files that only exist after sealing: the Manifest (up to
// 8 MiB is read back) and 32 declarations of 256 KiB.
private const val PACKAGE_METADATA_BYTES = 16L * 1024 * 1024

// The PDF never exceeds the per-file limit; the generator refuses it.
internal fun estimatedPdfBytes(photoSizes: List<Long>): Long =
    minOf(MAX_ORIGINAL_BYTES, PDF_BASE_BYTES + photoSizes.sumOf { minOf(it, PRINTED_PHOTO_BYTES) })

internal fun photoSizeAllowed(size: Long): Boolean = size in 1..MAX_ORIGINAL_BYTES

internal fun fitsPackage(photoSizes: List<Long>, documentBytes: Long): Boolean =
    photoSizes.sum() + documentBytes + estimatedPdfBytes(photoSizes) + PACKAGE_METADATA_BYTES <= MAX_PACKAGE_BYTES
