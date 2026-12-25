package com.rider.docscanpro.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

/**
 * Translation runs on-device after the language model has been downloaded once.
 * The initial model download needs internet; subsequent translations work offline.
 */
class OfflineTranslationEngine : AutoCloseable {
    private var translator: Translator? = null
    private var activePair: Pair<TranslationLanguage, TranslationLanguage>? = null

    fun translate(
        text: String,
        source: TranslationLanguage,
        target: TranslationLanguage,
        onStatus: (String) -> Unit,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        require(source != target) { "Choose two different languages." }
        if (text.isBlank()) {
            onFailure(IllegalArgumentException("There is no OCR text to translate."))
            return
        }
        if (activePair != Pair(source, target)) {
            translator?.close()
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(source.mlKitCode)
                .setTargetLanguage(target.mlKitCode)
                .build()
            translator = Translation.getClient(options)
            activePair = Pair(source, target)
        }
        val current = translator ?: run {
            onFailure(IllegalStateException("Translation engine is unavailable."))
            return
        }
        onStatus("Checking offline language model…")
        current.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                onStatus("Translating on this device…")
                current.translate(text)
                    .addOnSuccessListener(onSuccess)
                    .addOnFailureListener(onFailure)
            }
            .addOnFailureListener { error ->
                onFailure(IllegalStateException("Language model download failed. Connect once, then retry offline.", error))
            }
    }

    override fun close() {
        translator?.close()
        translator = null
        activePair = null
    }
}
