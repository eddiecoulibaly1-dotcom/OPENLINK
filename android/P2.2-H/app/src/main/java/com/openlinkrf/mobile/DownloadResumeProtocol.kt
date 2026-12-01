package com.openlinkrf.mobile

/** Conservative HTTP range-resume protocol helpers. Resume is allowed only with a strong ETag. */
data class ResumeValidator(val strongEtag: String) {
    init { require(isStrongEtag(strongEtag)) { "Resume requires a strong ETag." } }

    companion object {
        fun isStrongEtag(value: String?): Boolean = value != null && value.isNotBlank() &&
            !value.trim().startsWith("W/", ignoreCase = true) &&
            value.trim().startsWith('"') && value.trim().endsWith('"') && value.trim().length >= 2

        fun from(value: String?): ResumeValidator? = if (isStrongEtag(value)) ResumeValidator(value!!.trim()) else null
    }
}

data class ParsedContentRange(val start: Long, val endInclusive: Long, val total: Long) {
    val segmentBytes: Long get() = endInclusive - start + 1
}


/** Accept only the canonical byte-range form used by HTTP 206. */
object DownloadResumeProtocol {
    private val rangePattern = Regex("^bytes ([0-9]+)-([0-9]+)/([0-9]+)$", RegexOption.IGNORE_CASE)


    fun requestHeaders(offset: Long, validator: ResumeValidator): Map<String, String> {
        require(offset > 0) { "Resume offset must be positive." }
        return mapOf("Range" to "bytes=$offset-", "If-Range" to validator.strongEtag)
    }

    fun parseContentRange(value: String?): ParsedContentRange? {
        if (value == null) return null
        val match = rangePattern.matchEntire(value.trim()) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        val total = match.groupValues[3].toLongOrNull() ?: return null
        if (start < 0 || end < start || total <= end) return null
        return ParsedContentRange(start, end, total)
    }

    fun validateResponse(
        requestedOffset: Long,
        validator: ResumeValidator,
        status: Int,
        contentRange: String?,
        responseEtag: String?,
        contentLength: Long?,
        maximumBytes: Long
    ): ResumeResponseDecision {
        if (requestedOffset <= 0 || maximumBytes <= 0) return ResumeResponseDecision.Reject("Invalid resume bounds.")
        if (status == 200) return ResumeResponseDecision.RestartFresh("Server ignored Range; restart from byte zero.")
        if (status == 416) return ResumeResponseDecision.RestartFresh("Range is unsatisfiable; discard partial and restart.")
        if (status != 206) return ResumeResponseDecision.Reject("Expected HTTP 206 for a resume response.")
        val parsed = parseContentRange(contentRange) ?: return ResumeResponseDecision.Reject("Malformed Content-Range.")
        if (parsed.start != requestedOffset) return ResumeResponseDecision.Reject("Content-Range start does not match requested offset.")
        if (parsed.total > maximumBytes) return ResumeResponseDecision.Reject("Remote total exceeds configured byte cap.")
        if (parsed.segmentBytes <= 0 || parsed.segmentBytes > maximumBytes - requestedOffset) return ResumeResponseDecision.Reject("Range segment exceeds byte cap.")
        if (contentLength != null && contentLength != parsed.segmentBytes) return ResumeResponseDecision.Reject("Content-Length disagrees with Content-Range.")
        if (!ResumeValidator.isStrongEtag(responseEtag) || responseEtag!!.trim() != validator.strongEtag) {
            return ResumeResponseDecision.Reject("Strong ETag changed or missing; partial must be discarded.")
        }
        return ResumeResponseDecision.Accept(parsed)
    }
}

sealed class ResumeResponseDecision {
    data class Accept(val range: ParsedContentRange) : ResumeResponseDecision()
    data class RestartFresh(val reason: String) : ResumeResponseDecision()
    data class Reject(val reason: String) : ResumeResponseDecision()
}
