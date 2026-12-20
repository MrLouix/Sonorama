package io.github.mrlouix.sonorama.voice

import io.github.mrlouix.sonorama.data.Card
import io.github.mrlouix.sonorama.data.Keywords

/**
 * Mot-clé entendu, cartes qu'il déclenche, confiance du moins sûr de ses mots et fin de son dernier mot
 * (échelle de [HeardTiming.audioSec]), quand le moteur la donne.
 */
data class KeywordHit(val keyword: String, val cardIds: List<String>, val confidence: Float = 1f, val endSec: Float? = null)

/** Mot-clé entendu dans une phrase mais écarté : meilleure confiance et plus longue série de résultats. */
data class KeywordMiss(val keyword: String, val confidence: Float, val results: Int)

/**
 * Repère les mots-clés dans le texte reconnu. Les résultats partiels d'une même phrase se répètent
 * et se corrigent : un mot-clé ne déclenche que lorsque son nombre d'occurrences dans la phrase augmente.
 * Une occurrence compte si le reconnaisseur en est assez sûr, ou si elle tient sur plusieurs résultats de
 * suite : une hypothèse fugace et peu sûre ne déclenche rien.
 */
class KeywordMatcher(entries: Map<String, List<String>>) {
    /** Forme normalisée → (forme affichée, cartes). */
    private val phrases: Map<List<String>, Pair<String, List<String>>> =
        entries.entries
            .mapNotNull { (keyword, cards) ->
                val tokens = Keywords.normalize(keyword).split(' ').filter { it.isNotEmpty() }
                if (tokens.isEmpty()) null else tokens to (keyword to cards)
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, values) -> values.first().first to values.flatMap { it.second }.distinct() }

    private val seen = HashMap<List<String>, Int>()

    /** Nombre de résultats de suite qui contiennent chaque occurrence d'une expression. */
    private val streaks = HashMap<List<String>, List<Int>>()

    /** Meilleure confiance et plus longue série de chaque occurrence, sur toute la phrase. */
    private val best = HashMap<List<String>, MutableList<Pair<Float, Int>>>()

    private var misses: List<KeywordMiss> = emptyList()

    val isEmpty: Boolean get() = phrases.isEmpty()

    /** Mots-clés à donner au reconnaisseur limité, tels que saisis. */
    val keywords: List<String> get() = phrases.values.map { it.first }

    fun onPartial(heard: Heard): List<KeywordHit> = scan(heard)

    /** Fin de phrase : les compteurs repartent de zéro pour la suivante. */
    fun onFinal(heard: Heard): List<KeywordHit> = scan(heard).also {
        misses = best.flatMap { (tokens, occurrences) ->
            occurrences.drop(seen[tokens] ?: 0).map { (confidence, results) ->
                KeywordMiss(phrases.getValue(tokens).first, confidence, results)
            }
        }
        seen.clear()
        streaks.clear()
        best.clear()
    }

    /** Mots-clés entendus mais écartés dans la dernière phrase terminée, pour le journal de débogage. */
    fun takeMisses(): List<KeywordMiss> = misses.also { misses = emptyList() }

    private fun scan(heard: Heard): List<KeywordHit> {
        val words = heard.words.flatMap { word ->
            Keywords.normalize(word.text).split(' ').filter { it.isNotEmpty() && it != "unk" }.map { HeardWord(it, word.confidence, word.endSec) }
        }
        val texts = words.map { it.text }
        val hits = ArrayList<KeywordHit>()
        for ((tokens, value) in phrases) {
            val found = occurrences(words, texts, tokens)
            val confidences = found.map { it.first }
            if (confidences.isEmpty()) {
                streaks.remove(tokens)
                continue
            }
            val before = streaks[tokens].orEmpty()
            val streak = confidences.indices.map { (before.getOrNull(it) ?: 0) + 1 }
            streaks[tokens] = streak
            val record = best.getOrPut(tokens) { ArrayList() }
            confidences.indices.forEach { i ->
                val previous = record.getOrNull(i)
                val merged = maxOf(previous?.first ?: 0f, confidences[i]) to maxOf(previous?.second ?: 0, streak[i])
                if (previous == null) record += merged else record[i] = merged
            }
            val accepted = confidences.indices.filter { confidences[it] >= MIN_CONFIDENCE || streak[it] >= STABLE_RESULTS }
            if (accepted.size > (seen[tokens] ?: 0)) {
                seen[tokens] = accepted.size
                hits += KeywordHit(value.first, value.second, confidences[accepted.last()], found[accepted.last()].second)
            }
        }
        return hits
    }

    /** Confiance et fin de chaque occurrence de [tokens] dans la phrase. */
    private fun occurrences(words: List<HeardWord>, texts: List<String>, tokens: List<String>): List<Pair<Float, Float?>> {
        val found = ArrayList<Pair<Float, Float?>>()
        var i = 0
        while (i + tokens.size <= words.size) {
            if (texts.subList(i, i + tokens.size) == tokens) {
                found += (i until i + tokens.size).minOf { words[it].confidence } to words[i + tokens.size - 1].endSec
                i += tokens.size
            } else {
                i++
            }
        }
        return found
    }

    companion object {
        /** Confiance qui déclenche aussitôt. */
        const val MIN_CONFIDENCE = 0.6f

        /** Résultats de suite qui déclenchent malgré une confiance faible : 0,4 s au rythme du moteur. */
        const val STABLE_RESULTS = 4

        /** Mots-clés des cartes jouables de [cards], dans [language]. */
        fun forCards(cards: List<Card>, language: String): KeywordMatcher {
            val entries = LinkedHashMap<String, MutableList<String>>()
            for (card in cards) {
                if (!card.available) continue
                for (keyword in card.keywords[language].orEmpty()) {
                    entries.getOrPut(keyword) { ArrayList() } += card.id
                }
            }
            return KeywordMatcher(entries)
        }
    }
}
