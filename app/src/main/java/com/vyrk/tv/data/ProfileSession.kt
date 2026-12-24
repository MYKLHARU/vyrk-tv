package com.vyrk.tv.data

import com.vyrk.core.account.ApiError
import com.vyrk.core.account.StremioAccountApi
import com.vyrk.core.addon.AddonClient
import com.vyrk.core.addon.AddonResult
import com.vyrk.core.addon.AddonUrls
import com.vyrk.core.addon.Descriptor
import com.vyrk.core.addon.DescriptorFlags
import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.MetaPreview
import com.vyrk.core.addon.ProtocolJson
import com.vyrk.core.addon.Redact
import com.vyrk.core.addon.Video
import com.vyrk.core.catalog.CatalogRules
import com.vyrk.core.library.EpisodeGuide
import com.vyrk.core.library.LibraryItem
import com.vyrk.core.library.LibraryRules
import com.vyrk.core.library.LibrarySync
import com.vyrk.core.library.NewEpisodes
import com.vyrk.core.library.PendingChanges
import com.vyrk.core.library.UpcomingEpisodes
import com.vyrk.core.stream.RankPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import java.io.File

sealed interface AccountState {
    data object None : AccountState
    data class Connected(val email: String) : AccountState
    /** Session expired (API error 1): local data is kept and Reconnect is offered. */
    data class Expired(val email: String?) : AccountState
}

/**
 * One profile's add-ons, library, settings, navigation memory and sync, exposed as StateFlows.
 * Runs on its own scope so actions started from a screen finish after the screen closes.
 */
class ProfileSession(
    val profile: Profile,
    private val dir: File,
    private val vault: SecretVault,
    private val addonClient: AddonClient,
    private val accountApi: StremioAccountApi,
    private val sharedAddons: () -> List<Descriptor>,
    /** A debrid service is connected, so p2p (torrent) add-ons are usable. */
    private val debridConnected: () -> Boolean = { false },
) {
    // Background sync and saves must never take the app down: an uncaught exception in a
    // coroutine without a handler ends the process on Android.
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
        Diagnostics.log("session", "background task failed: ${e.javaClass.simpleName}")
    })
    @Volatile private var closed = false
    private val now get() = System.currentTimeMillis()

    private val _addons = MutableStateFlow<List<Descriptor>>(emptyList())
    val addons: StateFlow<List<Descriptor>> = _addons.asStateFlow()

    private val _library = MutableStateFlow<Map<String, LibraryItem>>(emptyMap())
    val library: StateFlow<Map<String, LibraryItem>> = _library.asStateFlow()

    private val _settings = MutableStateFlow(ProfileSettings())
    val settings: StateFlow<ProfileSettings> = _settings.asStateFlow()

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _account = MutableStateFlow<AccountState>(AccountState.None)
    val account: StateFlow<AccountState> = _account.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val pending = PendingChanges()
    private val pushMutex = Mutex()
    private val addonsMutex = Mutex()
    private val addonsPushMutex = Mutex()
    private var pushJob: Job? = null
    private var addonRetryJob: Job? = null
    @Volatile private var authKey: String? = null

    private val addonsFile = File(dir, "addons.enc")
    private val authFile = File(dir, "auth.enc")
    private val libraryFile = File(dir, "library.json")
    private val settingsFile = File(dir, "settings.json")
    private val stateFile = File(dir, "state.json")

    /** Genres, years, scores and episodes left, for the Library. */
    val facts = LibraryFacts(File(dir, "facts.json"), addonClient, ::effectiveAddons) { closed }

    /** Add-ons this profile uses, plus other profiles' shared stream add-ons when enabled. */
    fun effectiveAddons(): List<Descriptor> {
        val debrid = debridConnected()
        val own = _addons.value.filterNot { CatalogRules.needsStreamingServer(it, debrid) }
        if (!_settings.value.useSharedAddons) return own
        val ids = own.map { it.manifest.id }.toSet()
        return own + sharedAddons().filter { it.manifest.id !in ids && it.manifest.hasResource("stream") }
    }

    suspend fun load() {
        Diagnostics.trace("profile load: flush")
        AtomicFiles.flush()
        Diagnostics.trace("profile load: files")
        _settings.value = (AtomicFiles.readText(settingsFile)?.let { runCatching { AppJson.decodeFromString(ProfileSettings.serializer(), it) }.getOrNull() } ?: ProfileSettings()).upgraded()
        _state.value = AtomicFiles.readText(stateFile)?.let { runCatching { AppJson.decodeFromString(SessionState.serializer(), it) }.getOrNull() } ?: SessionState()
        _library.value = AtomicFiles.readText(libraryFile)?.let { txt ->
            runCatching { (ProtocolJson.parseToJsonElement(txt) as JsonArray).mapNotNull { el -> runCatching { LibraryItem.fromJson(el) }.getOrNull() } }.getOrNull()
        }?.associateBy { it.id } ?: emptyMap()
        pending.restore(_state.value.pendingIds)
        Diagnostics.trace("profile load: vault")
        val storedAddons = vault.readSecret(addonsFile)?.let {
            runCatching { ProtocolJson.decodeFromString(ListSerializer(Descriptor.serializer()), it) }.getOrNull()
        }
        authKey = vault.readSecret(authFile)?.takeIf { it.isNotBlank() && !_state.value.signedOut }
        _account.value = when {
            authKey != null -> AccountState.Connected(profile.accountEmail ?: "")
            profile.accountEmail != null && !_state.value.signedOut -> AccountState.Expired(profile.accountEmail)
            else -> AccountState.None
        }
        Diagnostics.trace("profile load: add-ons")
        if (storedAddons != null) _addons.value = storedAddons
        else if (authKey == null) installDefaults()
        Diagnostics.trace("profile load: done")
        _loaded.value = true
        if (authKey != null) scope.launch { syncNow() }
        scope.launch { refreshNewEpisodes(force = false) }
    }

    @Synchronized
    fun close() { closed = true; scope.cancel() }

    // ---- Settings and session state ----

    @Synchronized
    fun updateSettings(transform: (ProfileSettings) -> ProfileSettings) {
        if (closed) return
        val before = _settings.value
        _settings.update(transform)
        val snapshot = _settings.value
        if (snapshot == before) return
        AtomicFiles.writeTextLater(settingsFile) { AppJson.encodeToString(ProfileSettings.serializer(), snapshot) }
    }

    @Synchronized
    fun updateState(transform: (SessionState) -> SessionState) {
        if (closed) return
        val before = _state.value
        _state.update(transform)
        val snapshot = _state.value
        // Unchanged (the pending ids during playback, once a second): nothing new to write.
        if (snapshot == before) return
        AtomicFiles.writeTextLater(stateFile) { AppJson.encodeToString(SessionState.serializer(), snapshot) }
    }

    fun rememberFocus(tab: String, memory: FocusMemory) = updateState { it.copy(focus = it.focus + (tab to memory)) }

    fun titleMemory(id: String): TitleMemory = _state.value.titleMemory[id] ?: TitleMemory()

    /** How to rank a title's sources: the profile's quality settings plus what was picked for it before. */
    fun rankPrefs(titleId: String, runtimeMinutes: Int?): RankPrefs {
        val mem = titleMemory(titleId)
        val st = settings.value
        return RankPrefs(
            preset = st.preset, maxResolution = st.maxResolution, maxSizeBytes = st.maxSizeGb?.let { it * 1_000_000_000L },
            format = st.format, hdr = st.hdr, audioLanguages = st.audioLanguages,
            rememberedKey = mem.pickedKey, lastBingeGroup = mem.bingeGroup, lastReleaseGroup = mem.releaseGroup,
            runtimeMinutes = runtimeMinutes,
        )
    }
    fun updateTitleMemory(id: String, f: (TitleMemory) -> TitleMemory) =
        updateState { s -> s.copy(titleMemory = s.titleMemory + (id to f(s.titleMemory[id] ?: TitleMemory()))) }

    // ---- Add-ons ----

    /**
     * The add-ons a profile without an account starts with. Both are fetched at once, each with a time
     * limit and one more try: a slow add-on server used to leave "Use without an account" waiting.
     */
    private suspend fun installDefaults() {
        val list = coroutineScope {
            listOf(DEFAULT_CINEMETA, DEFAULT_OPENSUBTITLES).map { url ->
                async {
                    repeat(2) { attempt ->
                        Diagnostics.trace("default add-on ${Redact.url(url)}: try ${attempt + 1}")
                        val manifest = withTimeoutOrNull(DEFAULT_ADDON_TIMEOUT_MS) {
                            try { addonClient.manifest(url) } catch (e: CancellationException) { throw e } catch (e: Exception) {
                                Diagnostics.log("addons", "default add-on failed: ${e.message}"); null
                            }
                        }
                        if (manifest != null) {
                            Diagnostics.trace("default add-on ${Redact.url(url)}: ready")
                            return@async Descriptor(manifest, url, DescriptorFlags(official = true))
                        }
                        if (attempt == 0) Diagnostics.log("addons", "default add-on slow or failed, trying again: ${Redact.url(url)}")
                    }
                    Diagnostics.trace("default add-on ${Redact.url(url)}: gave up")
                    null
                }
            }.map { it.await() }.filterNotNull()
        }
        if (list.isNotEmpty()) setAddons(push = false) { list }
    }

    suspend fun fetchManifest(input: String): Result<Descriptor> = try {
        val url = AddonUrls.normaliseInstallUrl(input) ?: error("not an add-on URL")
        Result.success(Descriptor(addonClient.manifest(url), url))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Diagnostics.log("addons", "manifest fetch failed: ${e.message}")
        Result.failure(e)
    }

    suspend fun install(d: Descriptor) {
        setAddons(push = true) { current -> current.filterNot { it.manifest.id == d.manifest.id } + d }
        Diagnostics.log("addons", "installed ${d.manifest.id} from ${Redact.url(d.transportUrl)}")
    }

    suspend fun remove(id: String) = setAddons(push = true) { current -> current.filterNot { it.manifest.id == id } }

    suspend fun move(id: String, delta: Int) = setAddons(push = true) { current ->
        val list = current.toMutableList()
        val i = list.indexOfFirst { it.manifest.id == id }
        if (i >= 0) {
            val j = (i + delta).coerceIn(0, list.lastIndex)
            if (i != j) list.add(j, list.removeAt(i))
        }
        list
    }

    suspend fun refreshAddon(id: String): Boolean {
        val d = _addons.value.firstOrNull { it.manifest.id == id } ?: return false
        val m = runCatching { addonClient.manifest(d.transportUrl) }.getOrNull() ?: return false
        setAddons(push = true) { current -> current.map { if (it.manifest.id == id) it.copy(manifest = m) else it } }
        return true
    }

    private suspend fun setAddons(push: Boolean, transform: (List<Descriptor>) -> List<Descriptor>) {
        val keyAtEdit = authKey
        addonsMutex.withLock {
            if (authKey != keyAtEdit) return
            val list = transform(_addons.value)
            _addons.value = list
            if (push && _account.value != AccountState.None)
                updateState { it.copy(addonsRevision = it.addonsRevision + 1) }
            vault.writeSecret(addonsFile, ProtocolJson.encodeToString(ListSerializer(Descriptor.serializer()), list))
        }
        if (push && !saveAddonsToAccount(keyAtEdit) && keyAtEdit != null && authKey == keyAtEdit) {
            addonRetryJob?.cancel()
            addonRetryJob = scope.launch {
                for (waitMs in listOf(5_000L, 15_000L, 60_000L)) {
                    delay(waitMs)
                    if (saveAddonsToAccount(keyAtEdit)) break
                }
            }
        }
    }

    /** Saves the add-on list back to the account; returns false without an account or on error. */
    suspend fun saveAddonsToAccount(expectedKey: String? = authKey): Boolean = addonsPushMutex.withLock {
        val key = expectedKey ?: return@withLock false
        if (authKey != key) return@withLock false
        val (list, revision) = addonsMutex.withLock { _addons.value to _state.value.addonsRevision }
        try {
            accountApi.addonCollectionSet(key, list)
            if (authKey == key) updateState { it.copy(addonsSyncedRevision = revision) }
            true
        } catch (e: ApiError) {
            if (e.isSessionExpired && authKey == key) onExpired(); false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Diagnostics.log("account", "addonCollectionSet failed: ${e.message}"); false
        }
    }

    // ---- Account ----

    suspend fun connectAccount(key: String, onProfileEmail: suspend (String) -> Unit) {
        val user = accountApi.getUser(key)
        val owner = _state.value.addonsAccountEmail ?: profile.accountEmail
        val sameAccount = owner.equals(user.email, ignoreCase = true)
        // Fetch a new account's collection before switching. If it fails, keep the old local
        // collection and pending edits rather than treating an unknown collection as empty.
        val remote = if (sameAccount) null else accountApi.addonCollectionGet(key)
        addonRetryJob?.cancel()
        while (_syncing.value) delay(25)
        // Pending edits belong to the account that made them. Signing in to a different
        // account must fetch its collection, never overwrite it with another account's list.
        addonsPushMutex.withLock {
            authKey = key
            updateState { it.copy(
                addonsSyncedRevision = if (sameAccount) it.addonsSyncedRevision else it.addonsRevision,
                addonsAccountEmail = user.email,
                signedOut = false,
            ) }
            if (remote != null) addonsMutex.withLock {
                _addons.value = remote
                vault.writeSecret(addonsFile, ProtocolJson.encodeToString(ListSerializer(Descriptor.serializer()), remote))
            }
            vault.writeSecret(authFile, key)
        }
        onProfileEmail(user.email)
        _account.value = AccountState.Connected(user.email)
        syncNow()
    }

    suspend fun logout() {
        addonRetryJob?.cancel()
        val key = authKey
        authKey = null
        updateState { it.copy(signedOut = true) }
        _account.value = AccountState.None
        vault.writeSecret(authFile, "")
        AtomicFiles.flush()
        key?.let { k -> runCatching { accountApi.logout(k) } }
    }

    private fun onExpired() {
        authKey = null
        scope.launch { runCatching { vault.writeSecret(authFile, "") }.onFailure { Diagnostics.log("account", "clearing the expired key failed: ${it.javaClass.simpleName}") } }
        _account.value = AccountState.Expired(profile.accountEmail)
        Diagnostics.log("account", "session expired")
    }

    /** Two-way library sync using datastoreMeta → pull newer remote, push newer local. */
    suspend fun syncNow() {
        val key = authKey ?: return
        if (!_syncing.compareAndSet(false, true)) return
        try {
            // An unsuccessful cloud write must never be overwritten by an older remote list.
            if (_state.value.addonsRevision != _state.value.addonsSyncedRevision) saveAddonsToAccount(key)
            val revision = _state.value.addonsRevision
            if (revision == _state.value.addonsSyncedRevision) {
                val remote = accountApi.addonCollectionGet(key)
                addonsMutex.withLock {
                    if (_state.value.addonsRevision == revision && authKey == key) {
                        _addons.value = remote // A successful empty collection is meaningful.
                        vault.writeSecret(addonsFile, ProtocolJson.encodeToString(ListSerializer(Descriptor.serializer()), remote))
                    }
                }
            }
            val meta = accountApi.datastoreMeta(key)
            val plan = LibrarySync.plan(_library.value, meta, now)
            if (plan.pull.isNotEmpty()) {
                val items = plan.pull.chunked(200).flatMap { accountApi.datastoreGet(key, it) }
                // Atomic: a local change made while this merges (progress, Add to library) must
                // not be replaced by the copy read before it.
                val known = _library.value.keys
                _library.update { LibraryRules.merge(it, items) }
                saveLibrary()
                updateState { it.copy(newEpisodeReleases = NewEpisodes.stillNew(it.newEpisodeReleases, _library.value, now)) }
                if (items.any { it.shouldPullNotifications && it.id !in known }) scope.launch { refreshNewEpisodes(force = true) }
            }
            plan.push.forEach { pending.mark(it) }
            pushPending()
        } catch (e: ApiError) {
            if (e.isSessionExpired && authKey == key) onExpired()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Diagnostics.log("sync", "sync failed: ${e.message}")
        } finally {
            _syncing.value = false
        }
    }

    private suspend fun pushPending() = pushMutex.withLock {
        val key = authKey ?: return@withLock
        val sent = pending.snapshot()
        if (sent.isEmpty()) return@withLock
        val items = sent.keys.mapNotNull { _library.value[it] }
        try {
            accountApi.datastorePut(key, items)
            pending.confirm(sent)
        } catch (e: ApiError) {
            if (e.isSessionExpired && authKey == key) onExpired()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Diagnostics.log("sync", "push failed: ${e.message}")
        }
        updateState { it.copy(pendingIds = pending.ids()) }
    }

    /** Pushes in the background soon (coalesced). */
    fun schedulePush(delayMs: Long = 1_500) {
        if (authKey == null) return
        pushJob?.cancel()
        pushJob = scope.launch { delay(delayMs); pushPending() }
    }

    fun pushNow() { scope.launch { pushPending() } }

    // ---- Library ----

    @Synchronized
    private fun saveLibrary() {
        if (closed) return
        val snapshot = _library.value
        AtomicFiles.writeTextLater(libraryFile) { JsonArray(snapshot.values.map { it.toJson() }).toString() }
    }

    /** Every local change: stamp mtime, update the flow at once, save, mark pending, push. */
    @Synchronized
    fun putItem(item: LibraryItem, pushSoon: Boolean = true) {
        if (closed) return
        val stamped = LibraryRules.touch(item, now)
        _library.update { it + (stamped.id to stamped) }
        pending.mark(stamped.id)
        saveLibrary()
        updateState { it.copy(pendingIds = pending.ids(), newEpisodeReleases = NewEpisodes.stillNew(it.newEpisodeReleases, _library.value, now)) }
        if (pushSoon) schedulePush()
    }

    fun item(id: String): LibraryItem? = _library.value[id]

    fun itemFor(meta: MetaPreview): LibraryItem = _library.value[meta.id] ?: LibraryItem.fromMeta(meta, now)

    fun addToLibrary(meta: MetaPreview) {
        putItem(LibraryRules.addToLibrary(itemFor(meta), now))
        if (meta.type == "series") scope.launch { refreshNewEpisodes(force = true) }
    }

    fun removeFromLibrary(id: String) { item(id)?.let { putItem(LibraryRules.removeFromLibrary(it)) } }

    /** Remove from Continue Watching (RewindLibraryItem): updates the flow synchronously. */
    fun removeFromContinueWatching(id: String) {
        val it = item(id) ?: return
        putItem(LibraryRules.rewind(it))
        updateState { s -> s.copy(hiddenContinueWatching = s.hiddenContinueWatching - id) }
    }

    fun restoreHidden(id: String) = updateState { s -> s.copy(hiddenContinueWatching = s.hiddenContinueWatching - id) }

    /** The episode marks a series had before it was marked watched as a whole, and what they became. */
    private val marksBefore = java.util.concurrent.ConcurrentHashMap<String, Pair<String?, String?>>()

    /** Marks a title at once. Stremio's flag says nothing about a series' episodes: they follow in the returned job. */
    fun markWatched(meta: MetaPreview, watched: Boolean): Job? {
        putItem(LibraryRules.markWatched(itemFor(meta), watched, now))
        return if (meta.type == "series") scope.launch { markEpisodes(meta, watched) } else null
    }

    /**
     * Marks a series' aired episodes watched. Unmarking puts back the marks this replaced, or else
     * clears those of a series with nothing left; one watched in part keeps its place.
     */
    private suspend fun markEpisodes(meta: MetaPreview, watched: Boolean) {
        if (!watched) marksBefore.remove(meta.id)?.let { (before, all) ->
            val item = item(meta.id)?.takeIf { it.state.watched == all } ?: return@let
            putItem(item.copy(state = item.state.copy(watched = before)))
            return
        }
        val full = addonClient.firstMeta(effectiveAddons(), meta.type, meta.id) ?: return
        val item = item(meta.id)?.takeIf { it.watched == watched } ?: return // pressed again meanwhile
        val marked = when {
            watched -> LibraryRules.markVideosWatched(item, full, EpisodeGuide.aired(full.videos, now), true)
            EpisodeGuide.left(full.videos, item, now) == 0 -> LibraryRules.markVideosWatched(item, full, full.videos, false)
            else -> return
        }
        if (full.videos.isEmpty() || marked.state.watched == item.state.watched) return
        if (watched) marksBefore[item.id] = item.state.watched to marked.state.watched
        facts.learn(marked, full)
        putItem(marked)
    }

    fun markVideos(meta: MetaItem, videos: List<Video>, watched: Boolean) {
        val base = itemFor(meta.toPreview())
        putItem(LibraryRules.markVideosWatched(base, meta, videos, watched))
    }

    // ---- New episodes ----

    private val newEpisodesMutex = Mutex()

    /** Looks for episodes released since each show was last watched, at most every six hours unless [force]d. */
    suspend fun refreshNewEpisodes(force: Boolean) {
        newEpisodesMutex.withLock {
            if (!NewEpisodes.shouldRequest(_state.value.newEpisodesAskedMs, now, force)) return
            val found = HashMap<String, Map<String, Long>>()
            var answered = false
            for (req in NewEpisodes.requests(effectiveAddons(), NewEpisodes.eligible(_library.value.values))) {
                val r = addonClient.catalog(req.addon, req.type, req.catalogId, listOf(NewEpisodes.EXTRA to req.ids))
                if (r !is AddonResult.Ok) continue
                answered = true
                for (meta in r.value.metasDetailed.filterNotNull()) {
                    val item = _library.value[meta.id] ?: continue
                    found[meta.id] = found[meta.id].orEmpty() + NewEpisodes.newVideos(item, meta, now)
                }
            }
            // Nothing asked, or no answer: keep what was found before and ask again next time.
            if (!answered) return
            updateState { it.copy(newEpisodeReleases = NewEpisodes.stillNew(found, _library.value, now), newEpisodesAskedMs = now) }
        }
    }

    // ---- Upcoming episodes ----

    private class Calendar(val ids: Set<String>, val addons: List<Descriptor>, val atMs: Long, val metas: Map<String, MetaItem>)
    @Volatile private var calendar: Calendar? = null

    /**
     * Details of the shows in [series] that have an episode to come, with only those episodes; the
     * first add-on to know a show's next episode wins. Kept for six hours, or until the shows or
     * add-ons change. Null when no add-on could be reached.
     */
    suspend fun calendar(series: List<LibraryItem>): Map<String, MetaItem>? = withContext(Dispatchers.Default) {
        val ids = series.mapTo(HashSet()) { it.id }
        val addons = effectiveAddons()
        val at = now
        calendar?.takeIf { it.ids == ids && it.addons == addons && !NewEpisodes.shouldRequest(it.atMs, at, newSeriesAdded = false) }?.let { return@withContext it.metas }
        val metas = LinkedHashMap<String, MetaItem>()
        var failed = false
        for (req in NewEpisodes.requests(addons, series, UpcomingEpisodes.EXTRA)) {
            when (val r = addonClient.catalog(req.addon, req.type, req.catalogId, listOf(UpcomingEpisodes.EXTRA to req.ids))) {
                is AddonResult.Ok -> r.value.metasDetailed.filterNotNull().filter { it.id in ids && it.id !in metas }.forEach { m ->
                    val coming = UpcomingEpisodes.coming(m.videos, at).map { it.first }
                    if (coming.isNotEmpty()) metas[m.id] = m.copy(videos = coming)
                }
                is AddonResult.Failed -> failed = true
            }
        }
        if (!failed) calendar = Calendar(ids, addons, at, metas)
        if (failed && metas.isEmpty()) null else metas
    }

    companion object {
        const val DEFAULT_CINEMETA = "https://v3-cinemeta.strem.io/manifest.json"
        const val DEFAULT_OPENSUBTITLES = "https://opensubtitles-v3.strem.io/manifest.json"
        /** How long each try at a default add-on's manifest may take. */
        const val DEFAULT_ADDON_TIMEOUT_MS = 12_000L
    }
}
