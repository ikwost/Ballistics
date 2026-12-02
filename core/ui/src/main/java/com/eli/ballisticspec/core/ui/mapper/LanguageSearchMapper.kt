package com.eli.ballisticspec.core.ui.mapper

import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.matchesLanguageSearch as matchesSharedLanguageSearch
import com.eli.ballisticspec.core.model.searchKeywords as sharedSearchKeywords
import com.eli.ballisticspec.core.model.searchRelevance as sharedSearchRelevance
import com.eli.ballisticspec.core.model.stripDiacritics as stripSharedDiacritics

fun String.stripDiacritics(): String = stripSharedDiacritics()

val AppLanguage.searchKeywords: List<String> get() = sharedSearchKeywords

fun AppLanguage.searchRelevance(query: String): Int = sharedSearchRelevance(query)

fun AppLanguage.matchesLanguageSearch(query: String): Boolean = matchesSharedLanguageSearch(query)
