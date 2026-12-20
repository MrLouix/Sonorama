package io.github.mrlouix.sonorama.voice

import java.io.File

/** Écoute en cours ; [close] coupe le micro et libère le reconnaisseur. */
fun interface SpeechSession {
    fun close()
}

/** Mot reconnu, confiance du reconnaisseur (de 0 à 1) et fin du mot sur l'échelle de [HeardTiming.audioSec]. */
data class HeardWord(val text: String, val confidence: Float = 1f, val endSec: Float? = null)

/** Moment d'un résultat, pour mesurer le délai entre un mot prononcé et son déclenchement. */
data class HeardTiming(
    /** Secondes d'audio lues par le reconnaisseur quand il a donné ce résultat, sur l'échelle de ses mots. */
    val audioSec: Float,
    /** Durée réelle d'une seconde de cette échelle : 16/19 pour le signal abaissé, 1 sinon. */
    val timeScale: Float = 1f,
    /** Son déjà capté mais pas encore lu par le reconnaisseur : retard du téléphone sur le temps réel. */
    val backlogMs: Long = 0,
    /** Horloge monotone ([System.nanoTime], en ms) au moment du résultat. */
    val atMs: Long = System.nanoTime() / 1_000_000,
) {
    /** Délai entre la fin d'un mot et ce résultat, en ms de temps réel. */
    fun decodeMs(endSec: Float): Long = ((audioSec - endSec) * timeScale * 1000).toLong().coerceAtLeast(0)
}

/** Suite de mots reconnus ; [timing] est absent quand le moteur ne le donne pas. */
data class Heard(val words: List<HeardWord>, val timing: HeardTiming? = null) {
    val text: String get() = words.joinToString(" ") { it.text }

    companion object {
        fun of(text: String, confidence: Float = 1f) =
            Heard(text.split(' ').filter { it.isNotEmpty() }.map { HeardWord(it, confidence) })
    }
}

/** Reconnaisseur à l'origine d'un résultat. */
enum class SpeechSource {
    MAIN,

    /** Signal abaissé, pour les voix d'enfant. */
    LOWERED,
}

/** Ce que demande une écoute. */
data class SpeechOptions(
    /** Le reconnaisseur ne cherche que ces expressions ; null : toute la phrase. */
    val grammar: List<String>? = null,
    /** Demande en plus le texte complet de chaque phrase. */
    val transcribe: Boolean = false,
    /** Ajoute un second reconnaisseur, sur le signal abaissé. */
    val childVoice: Boolean = false,
)

/** Reçoit le texte reconnu, sur un fil de fond. */
interface SpeechListener {
    /** Phrase en cours, susceptible d'être corrigée ; répétée tant qu'elle dure. */
    fun onPartial(heard: Heard, source: SpeechSource = SpeechSource.MAIN)

    /** Phrase terminée, parfois vide quand le texte en cours a été abandonné. */
    fun onFinal(heard: Heard, source: SpeechSource = SpeechSource.MAIN)

    /** Phrase complète, tous mots compris, et niveau moyen du micro en dBFS, pour la transcription. */
    fun onTranscript(heard: Heard, levelDb: Float)

    fun onError(error: Throwable)
}

/** Reconnaissance vocale ; abstraite pour que l'appli se teste sans micro ni code natif. */
interface SpeechEngine {
    /**
     * Ouvre le micro et commence la reconnaissance avec le modèle de [modelDir].
     */
    fun start(modelDir: File, options: SpeechOptions, listener: SpeechListener): SpeechSession

    /** Mots absents du vocabulaire du modèle : ils ne seront jamais reconnus. */
    fun unknownWords(modelDir: File, words: Collection<String>): Set<String>
}
