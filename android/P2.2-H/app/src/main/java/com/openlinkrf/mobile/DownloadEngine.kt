package com.openlinkrf.mobile

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** Network boundary is injectable so policy/streaming can be tested without Internet access. */
interface DownloadHttpClient {
    fun open(url: String, headers: Map<String, String>, connectTimeoutMs: Int, readTimeoutMs: Int): DownloadHttpResponse
}

interface DownloadHttpResponse : AutoCloseable {
    val status: Int
    val contentLength: Long?
    val contentRange: String?
    val etag: String?
    val lastModified: String?
    val location: String?
    val body: InputStream?
    override fun close()
}

data class DownloadRequest(
    val url: String,
    val destination: File,
    val maximumBytes: Long,
    val cachedValidators: HttpCacheValidators = HttpCacheValidators(),
    val cachedCopyExists: Boolean = destination.exists(),
    val connectTimeoutMs: Int = 10_000,
    val readTimeoutMs: Int = 20_000,
    val maxRedirects: Int = 3,
    val shouldStop: () -> Boolean = { false },
    /** Bytes received on this attempt (budget accounting). */
    val onProgress: (Long) -> Unit = {},
    /** Absolute file payload progress, including an already validated partial. */
    val onFileProgress: (Long) -> Unit = {}
)

data class DownloadMetadata(val etag: String? = null, val lastModified: String? = null)
sealed class DownloadResult {
    /** bytes = completed file length; networkBytes = payload transferred in this run. */
    data class Downloaded(val bytes: Long, val sha256: String, val metadata: DownloadMetadata, val networkBytes: Long = bytes) : DownloadResult()
    data class NotModified(val metadata: DownloadMetadata) : DownloadResult()
    data class Failed(val message: String, val retryable: Boolean = false, val httpStatus: Int? = null) : DownloadResult()
}

/** Fail-closed URL checks: HTTPS only, no userinfo, localhost/private/reserved destinations. */
fun interface PublicHostResolver { fun resolve(host: String): List<InetAddress> }

class DownloadEngine(
    private val client: DownloadHttpClient,
    private val resolver: PublicHostResolver = StrictPublicHostResolver(),
    private val policyProvider: () -> DownloadPolicyInput
) {
    fun download(request: DownloadRequest): DownloadResult {
        return when (val attempt = DownloadDestinationLock.tryAcquire(request.destination)) {
            is DownloadDestinationLockAttempt.Acquired -> attempt.lease.use { downloadLocked(request) }
            DownloadDestinationLockAttempt.Busy -> DownloadResult.Failed(
                "Une autre tâche OPENLINK utilise déjà cette destination; reprise différée.",
                retryable = true
            )
            is DownloadDestinationLockAttempt.Failed -> DownloadResult.Failed(
                "Verrou de destination indisponible : ${attempt.reason}"
            )
        }
    }

    private fun downloadLocked(request: DownloadRequest): DownloadResult {
        if (request.maximumBytes <= 0) return DownloadResult.Failed("Limite de taille invalide.")
        if (request.maximumBytes > 25L * 1024 * 1024) return DownloadResult.Failed("Limite OPENLINK de 25 MiB dépassée.")
        if (request.connectTimeoutMs !in 1..60_000 || request.readTimeoutMs !in 1..60_000) return DownloadResult.Failed("Délai invalide.")
        if (request.maxRedirects !in 0..5) return DownloadResult.Failed("Limite de redirections invalide.")
        if (request.shouldStop()) {
            preserveIfSafe(request.destination, request.url, request.maximumBytes)
            return DownloadResult.Failed("Worker arrêté avant démarrage; partie sûre conservée si disponible.", retryable = true)
        }
        val initialInput = policyProvider()
        val initialPolicy = DownloadPolicy.evaluate(initialInput)
        if (initialInput.expectedBytes != null && initialInput.expectedBytes > request.maximumBytes) return DownloadResult.Failed("Estimation supérieure à la limite de transfert configurée.")
        if (initialPolicy.decision != TransferDecision.ALLOW_NOW) return DownloadResult.Failed("Transfert différé : ${initialPolicy.reason}", retryable = initialPolicy.decision == TransferDecision.DEFER)
        val firstValidation = validateUrl(request.url)
        if (firstValidation != null) return DownloadResult.Failed(firstValidation, retryable = firstValidation.contains("impossible à résoudre"))
        val destination = request.destination
        val parent = destination.parentFile ?: return DownloadResult.Failed("Destination sans dossier parent.")
        return try {
            if (!parent.exists() && !parent.mkdirs()) return DownloadResult.Failed("Impossible de créer le dossier cache.")
            if (destination.exists() && !destination.isFile) return DownloadResult.Failed("Destination non-fichier.")

            val part = DownloadResumeStore.partialFileFor(destination)
            val resumeMeta = DownloadResumeStore.metadataFileFor(destination)
            var resume = DownloadResumeStore.load(destination, request.url, request.maximumBytes)
            if (resume != null && validateUrl(resume.effectiveUrl) != null) {
                DownloadResumeStore.clear(destination)
                resume = null
            }
            if (resume == null && (part.exists() || resumeMeta.exists())) DownloadResumeStore.clear(destination)

            var currentUrl = resume?.effectiveUrl ?: request.url
            var requestHeaders = if (resume != null) {
                DownloadResumeProtocol.requestHeaders(resume.partialBytes, ResumeValidator(resume.strongEtag))
            } else if (request.cachedCopyExists && destination.isFile) request.cachedValidators.requestHeaders() else emptyMap()
            var redirectCount = 0
            var rangeRestartUsed = false

            while (redirectCount <= request.maxRedirects) {
                if (request.shouldStop()) return failAndClear(destination, "Transfert annulé.")
                val urlError = validateUrl(currentUrl)
                if (urlError != null) return failAndClear(destination, urlError, retryable = urlError.contains("impossible à résoudre"))
                val response = try { client.open(currentUrl, requestHeaders, request.connectTimeoutMs, request.readTimeoutMs) }
                catch (e: Exception) { return failPreservingSafePartial(destination, request.url, request.maximumBytes, "Erreur réseau : ${safeMessage(e)}", retryable = true) }
                val r = response

                if (r.status in 300..399 && r.status != 304) {
                    val location = r.location
                    r.close()
                    if (location == null) return failAndClear(destination, "Redirection sans destination.")
                    if (redirectCount >= request.maxRedirects) return failAndClear(destination, "Nombre maximal de redirections atteint.")
                    val next = try { URI(currentUrl).resolve(location).toString() } catch (_: Exception) { return failAndClear(destination, "Destination de redirection invalide.") }
                    val redirectError = validateUrl(next)
                    if (redirectError != null) return failAndClear(destination, "Redirection refusée : $redirectError", retryable = redirectError.contains("impossible à résoudre"))
                    // Range and validators are never forwarded to another redirect target.
                    DownloadResumeStore.clear(destination)
                    currentUrl = next
                    requestHeaders = emptyMap()
                    resume = null
                    redirectCount++
                    continue
                }

                try {
                    val metadata = DownloadMetadata(r.etag, r.lastModified)
                    if (r.status == 304) {
                        DownloadResumeStore.clear(destination)
                        return if (request.cachedCopyExists && destination.isFile) DownloadResult.NotModified(metadata)
                        else DownloadResult.Failed("HTTP 304 reçu sans cache local exploitable.")
                    }

                    if (r.status == 416 && resume != null && !rangeRestartUsed) {
                        r.close()
                        DownloadResumeStore.clear(destination)
                        resume = null
                        requestHeaders = emptyMap()
                        rangeRestartUsed = true
                        continue
                    }

                    val hardCap = minOf(request.maximumBytes, initialInput.maxItemBytes)
                    val isResumeResponse = resume != null && r.status == 206
                    var startOffset = 0L
                    val declaredSegment = r.contentLength
                    var totalBytes: Long?

                    if (isResumeResponse) {
                        val old = resume!!
                        val decision = DownloadResumeProtocol.validateResponse(
                            requestedOffset = old.partialBytes,
                            validator = ResumeValidator(old.strongEtag),
                            status = r.status,
                            contentRange = r.contentRange,
                            responseEtag = r.etag,
                            contentLength = r.contentLength,
                            maximumBytes = hardCap
                        )
                        if (decision !is ResumeResponseDecision.Accept) {
                            DownloadResumeStore.clear(destination)
                            return DownloadResult.Failed((decision as? ResumeResponseDecision.Reject)?.reason ?: "Reprise refusée; redémarrage requis.")
                        }
                        val range = decision.range
                        if (range.endInclusive != range.total - 1) {
                            DownloadResumeStore.clear(destination)
                            return DownloadResult.Failed("Réponse de reprise incomplète; segment final attendu.")
                        }
                        startOffset = old.partialBytes
                        totalBytes = range.total
                    } else {
                        if (r.status == 206) {
                            DownloadResumeStore.clear(destination)
                            return DownloadResult.Failed("HTTP 206 inattendu sans reprise validée.")
                        }
                        if (r.status != 200) {
                            val retryable = r.status == 408 || r.status == 429 || r.status >= 500
                            if (retryable) preserveIfSafe(destination, request.url, request.maximumBytes) else DownloadResumeStore.clear(destination)
                            return DownloadResult.Failed("Réponse HTTP ${r.status}.", retryable = retryable, httpStatus = r.status)
                        }
                        if (resume != null) {
                            // Server ignored Range or If-Range; response is a new full representation.
                            DownloadResumeStore.clear(destination)
                        }
                        totalBytes = declaredSegment
                        if (declaredSegment != null && declaredSegment > hardCap) {
                            DownloadResumeStore.clear(destination)
                            return DownloadResult.Failed("Taille annoncée supérieure à la limite.")
                        }
                        if (declaredSegment != null && ResumeValidator.isStrongEtag(r.etag)) {
                            DownloadResumeStore.save(destination, request.url, currentUrl, r.etag!!, declaredSegment)
                        } else {
                            resumeMeta.delete()
                        }
                    }

                    val input = r.body ?: return failAndClear(destination, "Corps HTTP absent.")
                    var networkBytes = 0L
                    val append = isResumeResponse && part.isFile && part.length() == startOffset
                    if (isResumeResponse && !append) return failAndClear(destination, "Fichier partiel absent ou incohérent.")
                    if (!append) part.delete()
                    try {
                        input.use { source ->
                            BufferedOutputStream(FileOutputStream(part, append)).use { sink ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    if (request.shouldStop()) throw PolicyStoppedException("Worker arrêté/cancel demandé.", true)
                                    val freshPolicy = DownloadPolicy.evaluate(policyProvider())
                                    if (freshPolicy.decision != TransferDecision.ALLOW_NOW) throw PolicyStoppedException(freshPolicy.reason, freshPolicy.decision == TransferDecision.DEFER)
                                    val currentTotal = startOffset + networkBytes
                                    if (currentTotal >= hardCap) {
                                        if (totalBytes != null && currentTotal == totalBytes) break
                                        throw SizeLimitException()
                                    }
                                    val readLimit = minOf(buffer.size.toLong(), hardCap - currentTotal).toInt()
                                    val read = source.read(buffer, 0, readLimit)
                                    if (read < 0) break
                                    sink.write(buffer, 0, read)
                                    networkBytes += read
                                    request.onProgress(networkBytes)
                                    request.onFileProgress(startOffset + networkBytes)
                                }
                                sink.flush()
                            }
                        }
                        val finalLength = part.length()
                        if (declaredSegment != null && networkBytes != declaredSegment) throw IOExceptionCompat("Taille reçue différente de la taille annoncée de la réponse.")
                        if (totalBytes != null && finalLength != totalBytes) throw IOExceptionCompat("Le fichier partiel n'atteint pas la taille totale annoncée.")
                        if (finalLength > hardCap) throw SizeLimitException()
                        val digest = sha256File(part)
                        try { Files.move(part.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE) }
                        catch (_: Exception) { Files.move(part.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING) }
                        resumeMeta.delete()
                        return DownloadResult.Downloaded(finalLength, digest, metadata, networkBytes)
                    } catch (e: PolicyStoppedException) {
                        if (e.retryable) preserveIfSafe(destination, request.url, request.maximumBytes) else DownloadResumeStore.clear(destination)
                        return DownloadResult.Failed("Transfert interrompu par la politique : ${e.message}", retryable = e.retryable)
                    } catch (e: SizeLimitException) {
                        DownloadResumeStore.clear(destination)
                        return DownloadResult.Failed("Limite réelle de transfert dépassée.")
                    } catch (e: Exception) {
                        preserveIfSafe(destination, request.url, request.maximumBytes)
                        return DownloadResult.Failed("Échec du transfert : ${safeMessage(e)}", retryable = true)
                    }
                } finally { r.close() }
            }
            DownloadResult.Failed("État de transfert inattendu.")
        } catch (e: Exception) { DownloadResult.Failed("Erreur locale : ${safeMessage(e)}") }
    }

    private fun failAndClear(destination: File, message: String, retryable: Boolean = false, httpStatus: Int? = null): DownloadResult.Failed {
        DownloadResumeStore.clear(destination)
        return DownloadResult.Failed(message, retryable, httpStatus)
    }

    private fun failPreservingSafePartial(destination: File, sourceUrl: String, maximumBytes: Long, message: String, retryable: Boolean): DownloadResult.Failed {
        preserveIfSafe(destination, sourceUrl, maximumBytes)
        return DownloadResult.Failed(message, retryable)
    }

    private fun preserveIfSafe(destination: File, sourceUrl: String, maximumBytes: Long) {
        if (!DownloadResumeStore.isSafePartial(destination, sourceUrl, maximumBytes)) DownloadResumeStore.clear(destination)
    }

    private fun validateUrl(value: String): String? {
        val uri = try { URI(value) } catch (_: Exception) { return "URL invalide." }
        if (!uri.scheme.equals("https", true)) return "Seul HTTPS est accepté."
        if (uri.userInfo != null) return "Identifiants intégrés à l'URL refusés."
        if (uri.port != -1 && uri.port != 443) return "Port HTTPS non standard refusé."
        if (uri.fragment != null) return "Fragment URL refusé."
        val host = uri.host ?: return "Hôte absent."
        val canonical = HostNamePolicy.canonicalize(host) ?: return "Hôte local, non canonique ou invalide refusé."
        return try {
            val addresses = resolver.resolve(canonical)
            if (addresses.isEmpty() || addresses.any { !PublicAddressPolicy.isGloballyRoutable(it) }) "Adresse locale, privée ou réservée refusée." else null
        } catch (_: Exception) { "Hôte impossible à résoudre (sécurité fail-closed)." }
    }

    private fun sha256File(file: File): String = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
    private fun safeMessage(e: Throwable): String = (e.message ?: e.javaClass.simpleName).take(160).replace('\n', ' ')
    private class PolicyStoppedException(message: String, val retryable: Boolean) : Exception(message)
    private class SizeLimitException : Exception()
    private class IOExceptionCompat(message: String) : Exception(message)
}
